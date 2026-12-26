package fr.alexisdechiara.accueil;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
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
    private String dernier = "";
    private static volatile Suivi ici;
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
        for (MediaController m : l) {
            Plat p = Plat.duPaquet(m.getPackageName());
            if (p == null || !p.suivi) continue;
            PlaybackState e = m.getPlaybackState();
            MediaMetadata d = m.getMetadata();
            if (e == null || d == null || e.getState() != PlaybackState.STATE_PLAYING) continue;
            String a = texte(d, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            String b = texte(d, MediaMetadata.METADATA_KEY_ALBUM, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            if (a.isEmpty() || (p.cle + a + b).equals(dernier)) continue;
            dernier = p.cle + a + b;
            // Retenu même en mode privé : sinon le titre serait noté juste après en être sorti.
            if (prive.mode()) continue;
            Titre t = trouver(p, a, b);
            prive.noter(t, parEpisode(t, b) ? a : b);
        }
    }

    /** Vrai si la plateforme donne l'épisode comme titre et la série à côté. */
    static boolean parEpisode(Titre t, String b) { return !b.isEmpty() && normal(t.titre()).equals(normal(b)); }

    Titre trouver(Plat p, String a, String b) {
        for (Titre t : Prive.de(this).vus) if (t.plat.equals(p.cle) && correspond(t, a, b)) return t;
        for (Titre t : Catalogue.de(this).de(p)) if (correspond(t, a, b)) return t;
        Titre t = new Titre();
        t.plat = p.cle; t.nom = b.isEmpty() ? a : b; t.id = "local:" + p.cle + ":" + normal(t.nom);
        return t;
    }

    private static boolean correspond(Titre t, String a, String b) {
        String n = normal(t.nom), f = normal(t.nomFr), x = normal(a), y = normal(b);
        return n.equals(x) || n.equals(y) || !f.isEmpty() && (f.equals(x) || f.equals(y));
    }

    private static String normal(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", ""); }

    static String texte(MediaMetadata d, String... cles) {
        for (String k : cles) { CharSequence s = d.getText(k); if (s != null && s.length() > 0) return s.toString().trim(); }
        return "";
    }
}
