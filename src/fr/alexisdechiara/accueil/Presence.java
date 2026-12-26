package fr.alexisdechiara.accueil;

import android.content.Context;
import java.util.Set;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Option éteinte au départ. Choisit, parmi les plateformes de l'accueil et Firefox, celle que Discord montre à tes amis. */
final class Presence {
    /** Discord refuse un texte plus long, ou d'une seule lettre. */
    private static final int LONGUEUR = 128;
    /** On garde la diffusion un moment après une pause, et un peu moins si l'appli a été fermée. */
    static final long PAUSE = 10 * 60_000L, FERMEE = 2 * 60_000L;

    static final class Lecture {
        final String paquet, nom, details, etat, image, badge, motBadge; final int statut; final long debut, fin;
        /** statut : la ligne reprise sous ton nom dans la liste des membres. debut et fin valent 0 si Discord ne doit pas montrer de temps. */
        Lecture(String paquet, String nom, String details, String etat, String image, String badge, String motBadge, int statut, long debut, long fin) {
            this.paquet = paquet; this.nom = texte(nom); this.details = texte(details); this.etat = texte(etat); this.image = image; this.badge = badge; this.motBadge = motBadge;
            this.statut = statut == 1 && this.details.isEmpty() || statut == 2 && this.etat.isEmpty() ? 0 : statut; this.debut = debut; this.fin = fin;
        }

        private Object[] textes() { return new Object[] {paquet, nom, details, etat, image, badge, motBadge, statut}; }
        private boolean memeTitre(Lecture l) { return l != null && Arrays.equals(textes(), l.textes()); }
        /** Vrai si Discord montrerait la même chose, à quelques secondes près : inutile de lui renvoyer. */
        private boolean proche(Lecture l) {
            if (!memeTitre(l) || (debut == 0) != (l.debut == 0) || (fin == 0) != (l.fin == 0)) return false;
            return fin == 0 || Math.abs(debut - l.debut) < 5000 && Math.abs(fin - l.fin) < 5000;
        }
        @Override public boolean equals(Object o) { return o instanceof Lecture && memeTitre((Lecture) o) && debut == ((Lecture) o).debut && fin == ((Lecture) o).fin; }
        @Override public int hashCode() { return Objects.hash(nom, details, etat, debut, fin); }
    }

    /** Sur le fil principal seulement. */
    private static Lecture courante;
    private static Affichage.Brute brute;
    private static long depuis;
    private static long vueA;

    static boolean active(SharedPreferences r) { return r.getBoolean("discord", false); }

    /** L'appli montrée en ce moment sur Discord, ou null. */
    static Lecture courante() { return Discord.enLigne() ? courante : null; }

    /** La même, avant mise en forme, pour l'aperçu des réglages. */
    static Affichage.Brute brute() { return courante() == null ? null : brute; }

    static boolean permise(SharedPreferences r, String paquet) {
        if (Navigateur.est(paquet) && !Navigateur.permis(r, paquet)) return false;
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
        return s.toLowerCase(Locale.ROOT).contains(p.nom.toLowerCase(Locale.ROOT)) ? s : Mots.de(R.string.via, p.nom, s);
    }

    /** Appelé par Suivi avec les lectures d'Android. */
    static void voir(Suivi s, List<MediaController> l) {
        Prive prive = Prive.de(s);
        SharedPreferences r = prive.reglages();
        if (!active(r) || prive.mode() || !Discord.connecte(s)) { arreter(s); return; }
        long t = System.currentTimeMillis();
        boolean enPause = false, cacher = false;
        for (MediaController m : l) {
            String paquet = m.getPackageName();
            boolean web = Navigateur.est(paquet);
            Plat p = web ? null : plat(paquet);
            PlaybackState e = m.getPlaybackState();
            if (p == null && !web || e == null || !permise(r, paquet)) continue;
            boolean joue = e.getState() == PlaybackState.STATE_PLAYING || e.getState() == PlaybackState.STATE_BUFFERING;
            if (!joue) { enPause |= courante != null && paquet.equals(courante.paquet) && e.getState() == PlaybackState.STATE_PAUSED; continue; }
            Affichage.Brute x = web ? Navigateur.lire(s, prive, paquet, m.getMetadata()) : lire(s, prive, p, paquet, m.getMetadata());
            // Un onglet privé vient de prendre la suite : l'ancien titre ne doit pas rester.
            if (x == null) { cacher |= courante != null && paquet.equals(courante.paquet); continue; }
            // Le même titre garde son heure de début, sinon le temps passé repartirait de zéro.
            if (brute == null || !paquet.equals(brute.paquet) || !x.titre.equals(brute.titre) || !x.info.equals(brute.info)) depuis = t;
            brute = x;
            Lecture n = chronometrer(s, r, e, m.getMetadata(), t);
            if (!n.proche(courante)) courante = n;
            vueA = t;
            Discord.montrer(s, courante);
            return;
        }
        if (courante != null && (cacher || !permise(r, courante.paquet) || t - vueA > (enPause ? PAUSE : FERMEE))) { arreter(s); return; }
        if (courante == null) return;
        // En pause, une barre qui avance mentirait. Les réglages changés entre-temps s'appliquent aussi.
        Lecture n = Affichage.composer(s, r, brute, courante.fin != 0 || Affichage.temps(r) != Affichage.ECOULE ? 0 : courante.debut, 0);
        if (!n.proche(courante)) courante = n;
        Discord.montrer(s, courante);
    }

    static long position(PlaybackState e) {
        long p = e.getPosition();
        return e.getState() == PlaybackState.STATE_PLAYING && e.getLastPositionUpdateTime() > 0 ? p + (long) ((SystemClock.elapsedRealtime() - e.getLastPositionUpdateTime()) * e.getPlaybackSpeed()) : p;
    }

    /** Avec la durée, Discord dessine une barre de progression. Sans elle, un direct par exemple, il compte le temps passé. */
    private static Lecture chronometrer(Context c, SharedPreferences r, PlaybackState e, MediaMetadata d, long t) {
        int genre = Affichage.temps(r);
        long duree = d == null ? 0 : d.getLong(MediaMetadata.METADATA_KEY_DURATION), place = position(e);
        if (genre == Affichage.SANS) return Affichage.composer(c, r, brute, 0, 0);
        if (genre == Affichage.BARRE && duree > 0 && place >= 0 && place <= duree) return Affichage.composer(c, r, brute, t - place, t - place + duree);
        return Affichage.composer(c, r, brute, depuis, 0);
    }

    static void arreter(Context c) { courante = null; brute = null; Discord.montrer(c, null); }

    private static Plat plat(String paquet) {
        for (Plat p : Plat.toutes()) for (String s : p.paquets) if (s.equals(paquet)) return p;
        return null;
    }

    private static Affichage.Brute lire(Suivi s, Prive prive, Plat p, String paquet, MediaMetadata d) {
        String a = Suivi.titre(d), b = Suivi.info(d);
        Ecran.Lu lu = p.suivi ? Ecran.pour(p, a) : null;
        if (lu != null) { a = lu.episode; b = lu.serie; }
        if (Suivi.normal(a).equals(Suivi.normal(b))) b = "";
        String nom = nom(s, p, paquet);
        if (a.isEmpty()) return new Affichage.Brute(paquet, p.cle, nom, "", "", "");
        if (!p.suivi) return new Affichage.Brute(paquet, p.cle, nom, a, b, "");
        Titre trouve = s.trouver(p, a, b, Suivi.image(d)), x = prive.corrige(trouve);
        if (prive.exclu(x.id)) return new Affichage.Brute(paquet, p.cle, nom, "", "", "");
        // Série pas encore nommée : l'épisode est tout ce qu'on sait, et le chercher donnerait l'affiche d'autre chose.
        if (Series.sansNom(a, b) && (Suivi.image(d) == null || !x.serie) || Series.inconnue(x)) return new Affichage.Brute(paquet, p.cle, nom, a, Series.numero(b), "");
        String id = x.id, brut = b.isEmpty() || Series.episode(b) || lu == null && !Suivi.parEpisode(trouve, b) ? b : a;
        SharedPreferences r = prive.reglages();
        // Le nom n'est cherché en ligne que si son affiche doit partir sur Discord.
        if (affiche(id).isEmpty() && r.getBoolean("discordTitre", true) && Affichage.image(r) == Affichage.AFFICHE) id = Affiches.identifiant(x.titre(), Suivi::maintenant);
        if (prive.exclu(id)) return new Affichage.Brute(paquet, p.cle, nom, "", "", "");
        return new Affichage.Brute(paquet, p.cle, nom, x.titre(), prive.numero(x, brut, Series.corriger(x, brut, Suivi::maintenant)), affiche(id));
    }

    static String affiche(String id) { return id.matches("tt\\d+") ? "https://images.metahub.space/poster/medium/" + id + "/img" : ""; }
}
