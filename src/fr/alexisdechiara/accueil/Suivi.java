package fr.alexisdechiara.accueil;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import java.util.List;
import java.util.Locale;

/**
 * Option éteinte au départ. Lit le titre en cours dans les plateformes dont suivi vaut true (voir Plat), et dans les autres
 * plateformes de l'accueil seulement si la présence Discord est allumée (voir Presence).
 * Aucune notification n'est lue : Android n'offre simplement pas d'autre accès pour connaître la lecture en cours.
 */
public final class Suivi extends NotificationListenerService {
    private final Handler h = new Handler(Looper.getMainLooper());
    private String dernier = "", dernierNote = "";
    /** Vrai si la lecture en cours a été vue en mode privé : elle ne sera pas notée après. */
    private boolean discrete;
    /** Quand la lecture a été vue la dernière fois, pour compter le temps regardé. 0 si rien ne jouait. */
    private long vueA;
    private static volatile Suivi ici;
    /** Le titre ouvert depuis l'accueil, noté dans « Reprendre » seulement si sa lecture commence. */
    private Titre attendu;
    private long attenduA;
    /** La dernière lecture vue avant de l'ouvrir : si elle continue, le titre n'a pas démarré. */
    private String avant = "";
    private static final long ATTENTE = 10 * 60_000;
    private final Runnable tour = new Runnable() {
        @Override public void run() { regarder(); h.postDelayed(this, Presence.active(Prive.de(Suivi.this).reglages()) ? 15_000 : 60_000); }
    };

    static ComponentName nom(Context c) { return new ComponentName(c, Suivi.class); }

    static boolean actif(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(nom(c).flattenToString());
    }

    @Override public void onListenerConnected() { ici = this; h.removeCallbacks(tour); h.post(tour); }
    @Override public void onListenerDisconnected() { arreter(); }
    @Override public void onDestroy() { arreter(); super.onDestroy(); }

    private void arreter() { ici = null; h.removeCallbacks(tour); Presence.arreter(this); }

    /** Regarde tout de suite, sans attendre le prochain tour. */
    static void maintenant() { Suivi s = ici; if (s != null) { s.h.removeCallbacks(s.tour); s.h.post(s.tour); } }

    /** Attend la lecture de ce titre pour le noter. Faux si la lecture ne peut pas être vue : à l'appelant de le noter. */
    static boolean attendre(Plat p, Titre t) {
        Suivi s = ici;
        if (s == null || !p.suivi) return false;
        s.attendu = Prive.de(s).mode() ? null : t;
        s.attenduA = SystemClock.elapsedRealtime();
        s.avant = s.dernier;
        return true;
    }

    /** Vrai si cette lecture est celle du titre attendu. Les plateformes ne donnent souvent que l'épisode, sans le nom de la série. */
    private boolean estAttendu(Plat p, String a, String b, String lecture) {
        if (attendu == null || !attendu.plat.equals(p.cle)) return false;
        if (SystemClock.elapsedRealtime() - attenduA > ATTENTE) { attendu = null; return false; }
        if (correspond(attendu, a, b)) return true;
        return !lecture.equals(avant) && (a.isEmpty() || attendu.serie && (Series.sansNom(a, b) || Series.episode(a)));
    }

    /** Met en pause tout ce qui joue, si l'accès a été donné. */
    static void pause() {
        Suivi s = ici;
        if (s == null) return;
        try {
            for (MediaController m : s.getSystemService(MediaSessionManager.class).getActiveSessions(nom(s)))
                if (m.getPlaybackState() != null && m.getPlaybackState().getState() == PlaybackState.STATE_PLAYING) m.getTransportControls().pause();
        } catch (SecurityException e) { /* accès retiré entre-temps */ }
    }

    private void regarder() {
        Prive prive = Prive.de(this);
        List<MediaController> l;
        try { l = getSystemService(MediaSessionManager.class).getActiveSessions(nom(this)); } catch (SecurityException e) { Presence.arreter(this); return; }
        Presence.voir(this, l);
        Titre regarde = null; // la première lecture suffit : deux à la fois ne comptent pas double
        for (MediaController m : l) {
            Plat p = Plat.duPaquet(m.getPackageName());
            if (p == null || !p.suivi) continue;
            PlaybackState e = m.getPlaybackState();
            MediaMetadata d = m.getMetadata();
            if (e == null || e.getState() != PlaybackState.STATE_PLAYING) continue;
            String transmis = titre(d), a = transmis, b = info(d);
            Ecran.Lu lu = Ecran.pour(p, a);
            if (lu != null) { a = lu.episode; b = lu.serie; }
            // Le nom lu à l'écran arrive après le titre transmis : ce n'est pas une nouvelle lecture pour autant.
            String lecture = p.cle + (transmis.isEmpty() ? a + b : transmis + info(d));
            if (estAttendu(p, a, b, lecture)) { prive.noter(attendu, null); attendu = null; }
            Bitmap image = image(d);
            // Un film Crunchyroll porte deux fois le même nom, comme série et comme épisode.
            if (normal(a).equals(normal(b))) b = "";
            // Netflix envoie parfois son image un peu après le titre : sans elle, la série resterait inconnue.
            if (a.isEmpty() || Series.sansNom(a, b) && image == null) continue;
            Titre trouve = trouver(p, a, b, image), t = prive.corrige(trouve);
            long position = Presence.position(e), duree = d == null ? 0 : d.getLong(MediaMetadata.METADATA_KEY_DURATION);
            if (!lecture.equals(dernier)) { dernier = lecture; dernierNote = ""; discrete = prive.mode(); }
            if (discrete || prive.mode()) continue;
            if (regarde == null) regarde = t;
            if (Series.inconnue(t) && !prive.exclu(t.id)) {
                String nom = Ecran.serie(t.id);
                if (!nom.isEmpty()) Series.nommer(prive, t, nom, b, Suivi::maintenant);
            }
            String brut = b.isEmpty() || Series.episode(b) || lu == null && !parEpisode(trouve, b) ? b : a;
            String numero = prive.numero(t, brut, Series.corriger(t, brut, Suivi::maintenant));
            // Noté une deuxième fois si la série vient d'être nommée, ou son numéro corrigé.
            if ((t.id + numero).equals(dernierNote)) { prive.avancer(t, position, duree); continue; }
            dernierNote = t.id + numero;
            prive.noter(t, numero, brut, position, duree);
            // Avant que la série soit lue, l'épisode a pu être noté comme un titre à part.
            if (lu != null && !transmis.isEmpty() && !prive.exclu(t.id)) prive.oublier(local(p, transmis), t.id);
            if (Series.inconnue(t) && !prive.exclu(t.id)) Series.garder(prive.dossier(), t.id, image);
        }
        long maintenant = android.os.SystemClock.elapsedRealtime(), ecart = maintenant - vueA;
        // Plus long que deux tours, on ne sait pas ce qui s'est passé entre-temps.
        if (regarde != null && vueA > 0 && ecart <= 125_000) prive.regarde(regarde, ecart);
        vueA = regarde == null ? 0 : maintenant;
    }

    /** Vrai si la plateforme donne l'épisode comme titre et la série à côté. */
    static boolean parEpisode(Titre t, String b) { return !b.isEmpty() && normal(t.titre()).equals(normal(b)); }

    static Bitmap image(MediaMetadata d) {
        if (d == null) return null;
        for (String k : new String[] {MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON}) { Bitmap b = d.getBitmap(k); if (b != null) return b; }
        return null;
    }

    Titre trouver(Plat p, String a, String b, Bitmap image) {
        boolean serie = Series.episode(b);
        if (serie) {
            String e = Series.sansNom(a, b) ? Series.empreinte(image) : "";
            if (!e.isEmpty()) return Prive.de(this).serie(p, e);
            b = "";
        }
        for (Titre t : Prive.de(this).vus) if (t.plat.equals(p.cle) && correspond(t, a, b)) return t;
        for (Titre t : Catalogue.de(this).de(p)) if (correspond(t, a, b)) return t;
        Titre t = new Titre();
        t.plat = p.cle; t.nom = b.isEmpty() ? a : b; t.serie = serie; t.id = local(p, t.nom);
        return t;
    }

    private static String local(Plat p, String nom) { return "local:" + p.cle + ":" + normal(nom); }

    static String titre(MediaMetadata d) { return d == null ? "" : texte(d, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE); }
    static String info(MediaMetadata d) { return d == null ? "" : texte(d, MediaMetadata.METADATA_KEY_ALBUM, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE); }

    private static boolean correspond(Titre t, String a, String b) {
        String n = normal(t.nom), f = normal(t.nomFr), x = normal(a), y = normal(b);
        return n.equals(x) || n.equals(y) || !f.isEmpty() && (f.equals(x) || f.equals(y));
    }

    static String normal(String s) { return Affiches.normal(s); }

    static String texte(MediaMetadata d, String... cles) {
        for (String k : cles) { CharSequence s = d.getText(k); if (s != null && s.length() > 0) return s.toString().trim(); }
        return "";
    }
}
