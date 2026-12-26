package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Option éteinte au départ. Choisit, parmi les plateformes de l'accueil, celle que Discord montre à tes amis. */
final class Presence {
    /** Discord refuse un texte plus long, ou d'une seule lettre. */
    private static final int LONGUEUR = 128;
    /** On garde la diffusion un moment après une pause, et un peu moins si l'appli a été fermée. */
    static final long PAUSE = 10 * 60_000L, FERMEE = 2 * 60_000L;

    static final class Lecture {
        final String paquet, nom, details, etat, image; final long debut;
        Lecture(String paquet, String nom, String details, String etat, String image, long debut) {
            this.paquet = paquet; this.nom = texte(nom); this.details = texte(details); this.etat = texte(etat); this.image = image; this.debut = debut;
        }

        private boolean memeTitre(Lecture l) { return l != null && paquet.equals(l.paquet) && nom.equals(l.nom) && details.equals(l.details) && etat.equals(l.etat) && image.equals(l.image); }
        @Override public boolean equals(Object o) { return o instanceof Lecture && memeTitre((Lecture) o) && debut == ((Lecture) o).debut; }
        @Override public int hashCode() { return Objects.hash(paquet, nom, details, etat, image, debut); }
    }

    /** Sur le fil principal seulement. */
    private static Lecture courante;
    private static long vueA;

    static boolean active(SharedPreferences r) { return r.getBoolean("discord", false); }

    /** L'appli montrée en ce moment sur Discord, ou null. */
    static Lecture courante() { return Discord.enLigne() ? courante : null; }

    static boolean permise(SharedPreferences r, String paquet) {
        return !r.getStringSet("discordSans", Collections.emptySet()).contains(paquet) && !r.getStringSet("discretes", Collections.emptySet()).contains(paquet);
    }

    static String texte(String s) { return texte(s, LONGUEUR); }

    private static String texte(String s, int max) {
        s = s.trim();
        if (s.codePointCount(0, s.length()) < 2) return "";
        return s.codePointCount(0, s.length()) <= max ? s : s.substring(0, s.offsetByCodePoints(0, max - 1)) + "…";
    }

    /** L'appli vraiment utilisée : « Twitch via Xtra », « YouTube ReVanced ». Les plateformes à une seule appli gardent leur nom. */
    static String nom(Context c, Plat p, String paquet) {
        if (p.paquets.length < 2) return p.nom;
        String s;
        try { s = c.getPackageManager().getApplicationInfo(paquet, 0).loadLabel(c.getPackageManager()).toString().trim(); }
        catch (PackageManager.NameNotFoundException e) { return p.nom; }
        if (s.isEmpty() || s.equals(paquet)) return p.nom;
        return s.toLowerCase(Locale.ROOT).contains(p.nom.toLowerCase(Locale.ROOT)) ? s : p.nom + " via " + s;
    }

    /** La seconde ligne finit toujours par l'appareil, même si le texte d'avant doit être coupé. */
    static String ligne(Context c, String s) {
        boolean tablette = c.getResources().getConfiguration().smallestScreenWidthDp >= 600;
        String fin = tablette ? "ur tablette" : "ur smartphone";
        s = texte(s, LONGUEUR - fin.length() - 4);
        return s.isEmpty() ? "S" + fin : s + " · s" + fin;
    }

    /** Appelé par Suivi avec les lectures d'Android. */
    static void voir(Suivi s, List<MediaController> l) {
        Prive prive = Prive.de(s);
        SharedPreferences r = prive.reglages();
        if (!active(r) || prive.mode() || !Discord.connecte(s)) { arreter(s); return; }
        long t = System.currentTimeMillis();
        boolean enPause = false;
        for (MediaController m : l) {
            String paquet = m.getPackageName();
            Plat p = plat(paquet);
            PlaybackState e = m.getPlaybackState();
            if (p == null || e == null || !permise(r, paquet)) continue;
            boolean joue = e.getState() == PlaybackState.STATE_PLAYING || e.getState() == PlaybackState.STATE_BUFFERING;
            if (!joue) { enPause |= courante != null && paquet.equals(courante.paquet) && e.getState() == PlaybackState.STATE_PAUSED; continue; }
            Lecture n = lecture(s, prive, p, paquet, m.getMetadata(), t);
            // Le même titre garde son heure de début : Discord affiche le temps passé.
            if (!n.memeTitre(courante)) courante = n;
            vueA = t;
            Discord.montrer(s, courante);
            return;
        }
        if (courante != null && (!permise(r, courante.paquet) || t - vueA > (enPause ? PAUSE : FERMEE))) { arreter(s); return; }
        if (courante != null) Discord.montrer(s, courante);
    }

    static void arreter(Context c) { courante = null; Discord.montrer(c, null); }

    private static Plat plat(String paquet) {
        for (Plat p : Plat.toutes()) for (String s : p.paquets) if (s.equals(paquet)) return p;
        return null;
    }

    private static Lecture lecture(Suivi s, Prive prive, Plat p, String paquet, MediaMetadata d, long t) {
        String a = d == null ? "" : Suivi.texte(d, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        String b = d == null ? "" : Suivi.texte(d, MediaMetadata.METADATA_KEY_ALBUM, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        String nom = nom(s, p, paquet);
        Lecture nue = new Lecture(paquet, nom, "", ligne(s, ""), "", t);
        if (a.isEmpty() || !prive.reglages().getBoolean("discordTitre", true)) return nue;
        if (!p.suivi) return new Lecture(paquet, nom, a, ligne(s, b), "", t);
        Titre x = s.trouver(p, a, b);
        if (prive.exclu(x.id)) return nue;
        boolean parEpisode = Suivi.parEpisode(x, b);
        String image = x.id.matches("tt\\d+") ? "https://images.metahub.space/poster/medium/" + x.id + "/img" : "";
        return new Lecture(paquet, nom, x.titre(), ligne(s, parEpisode ? a : b), image, t);
    }
}
