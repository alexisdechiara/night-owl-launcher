package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;

/** Ce que Discord affiche pour une lecture, selon les réglages. Les trois lignes sont des modèles où {appli}, {appareil}, {titre} et {info} sont remplacés. */
final class Affichage {
    static final String[] CLES = {"discordNom", "discordDetails", "discordEtat"};
    /** Les modèles tout prêts : la plateforme en titre, ou la vidéo en titre. */
    private static final String[] REPERES = {"{appli}", "{appareil}", "{titre}", "{info}"};
    private static final int[] NOMS = {R.string.appli, R.string.appareil, R.string.titre, R.string.episode};

    private static String nomme(int i) { return "{" + Mots.de(NOMS[i]).toLowerCase(Mots.locale()) + "}"; }

    /** A template with its placeholders in the app's language. Settings always keep the original ones, so changing language breaks nothing. */
    static String lisible(String modele) {
        for (int i = 0; i < REPERES.length; i++) modele = modele.replace(REPERES[i], nomme(i));
        return modele;
    }

    /** The template to save, from what was typed. */
    static String brut(String lu) {
        for (int i = 0; i < REPERES.length; i++) lu = lu.replace(nomme(i), REPERES[i]);
        return lu;
    }

    static final String[][] STYLES = {{"{appli} {appareil}", "{titre}", "{info}"}, {"{titre} {appareil}", "{info}", "{appli}"}};
    static final int AFFICHE = 0, LOGO = 1;
    static final int APPAREIL = 0, PLATEFORME = 1, AUCUN = 2;
    static final int BARRE = 0, ECOULE = 1, SANS = 2;

    /** L'adresse vise un commit précis : ces images restent en ligne quand le dépôt change. C'est Discord qui les télécharge, pas la tablette. */
    private static final String IMAGES = "https://raw.githubusercontent.com/alexisdechiara/night-owl-launcher/c9ec361c106dc431407d4d90dcdf20438d6b7bea/presence/";
    private static final String NAVIGATEUR = "https://raw.githubusercontent.com/alexisdechiara/night-owl-launcher/7260b8dbcee07cf17e0a1438d6cb5d3f369f090a/presence/navigateur.png";
    private static final String PREMID = "https://cdn.rcd.gg/PreMiD/websites/";

    /** Ce que l'on sait de la lecture, avant mise en forme. */
    static final class Brute {
        final String paquet, cle, appli, titre, info, affiche;
        Brute(String paquet, String cle, String appli, String titre, String info, String affiche) {
            this.paquet = paquet; this.cle = cle; this.appli = appli; this.titre = titre; this.info = info; this.affiche = affiche;
        }
    }

    static boolean tablette(Context c) { return c.getResources().getConfiguration().smallestScreenWidthDp >= 600; }
    static String appareil(Context c) { return tablette(c) ? Mots.de(R.string.appareil_tablette) : Mots.de(R.string.appareil_smartphone); }

    static String modele(SharedPreferences r, int ligne) { return r.getString(CLES[ligne], STYLES[0][ligne]); }

    static int image(SharedPreferences r) { return r.getInt("discordImage", AFFICHE); }

    /** Le logo en badge n'a de sens qu'à côté de l'affiche. */
    static int badge(SharedPreferences r) {
        int b = r.getInt("discordBadge", APPAREIL);
        return b == PLATEFORME && image(r) == LOGO ? APPAREIL : b;
    }

    static int temps(SharedPreferences r) { return r.getInt("discordTemps", BARRE); }

    static Presence.Lecture composer(Context c, SharedPreferences r, Brute b, long debut, long fin) {
        boolean montrer = r.getBoolean("discordTitre", true);
        String titre = montrer ? b.titre : "", info = montrer ? b.info : "", appareil = appareil(c);
        String[] l = new String[3];
        for (int i = 0; i < 3; i++) l[i] = remplir(modele(r, i), b.appli, appareil, titre, info);
        // Sans titre connu, un nom bâti sur lui ne dirait plus rien : on revient à la plateforme, sans la répéter dessous.
        boolean perdu = titre.isEmpty() && modele(r, 0).contains("{titre}") || info.isEmpty() && modele(r, 0).contains("{info}");
        if (perdu || Presence.texte(l[0]).isEmpty()) {
            l[0] = remplir(STYLES[0][0], b.appli, appareil, titre, info);
            for (int i = 1; i < 3; i++) if (l[i].equals(b.appli)) l[i] = "";
        }
        // Une ligne vide au milieu ferait un trou.
        if (l[1].isEmpty()) { l[1] = l[2]; l[2] = ""; }
        boolean affiche = montrer && image(r) == AFFICHE && !b.affiche.isEmpty();
        int badge = badge(r);
        if (badge == PLATEFORME && !affiche) badge = APPAREIL;
        String petit = badge == AUCUN ? "" : badge == PLATEFORME ? logo(b.cle) : IMAGES + (tablette(c) ? "tablette" : "smartphone") + ".png";
        String mot = badge == AUCUN ? "" : badge == PLATEFORME ? b.appli : Mots.majuscule(appareil);
        return new Presence.Lecture(b.paquet, l[0], l[1], l[2], affiche ? b.affiche : logo(b.cle), petit, mot, r.getInt("discordStatut", 0), debut, fin);
    }

    /** Remplace les mots entre accolades. Un mot vide emporte la ponctuation qui l'entourait. */
    static String remplir(String modele, String appli, String appareil, String titre, String info) {
        String[] mots = {"{appli}", appli, "{appareil}", appareil, "{titre}", court(titre), "{info}", court(info)};
        String s = modele;
        // Un repère d'abord : un titre qui contiendrait lui-même « {info} » n'est pas remplacé deux fois.
        for (int i = 0; i < mots.length; i += 2) s = s.replace(mots[i], mots[i + 1].isEmpty() ? "\uE000" : "" + (char) (0xE001 + i / 2));
        s = s.replaceAll("[\\s·|,:–—-]*\uE000", "").replaceAll("^[\\s·|,:–—-]+", "");
        for (int i = 0; i < mots.length; i += 2) s = s.replace("" + (char) (0xE001 + i / 2), mots[i + 1]);
        return s.trim();
    }

    /** Laisse la place au reste de la ligne, que Discord limite à 128 signes. */
    private static String court(String s) { return s.codePointCount(0, s.length()) <= 90 ? s : s.substring(0, s.offsetByCodePoints(0, 89)) + "…"; }

    static String logo(String cle) {
        switch (cle) {
            case "netflix": return PREMID + "N/Netflix/assets/logo.png";
            case "disney": return PREMID + "D/Disney%2B/assets/logo.png";
            case "prime": return PREMID + "P/Prime%20Video/assets/logo.png";
            case "crunchyroll": return PREMID + "C/Crunchyroll/assets/logo.png";
            case "canal": return PREMID + "M/myCANAL/assets/logo.png";
            case "hbomax": return PREMID + "H/HBO%20Max/assets/logo.jpeg";
            case "twitch": return PREMID + "T/Twitch/assets/logo.png";
            case "youtube": return PREMID + "Y/YouTube/assets/logo.png";
            case "apple": return PREMID + "A/Apple%20TV%2B/assets/logo.png";
            case "paramount": return PREMID + "P/Paramount%2B/assets/logo.jpg";
            case "mubi": return PREMID + "M/MUBI/assets/logo.png";
            case "pluto": return PREMID + "P/PlutoTV/assets/logo.png";
            case "plex": return PREMID + "P/Plex/assets/logo.png";
            case "kick": return PREMID + "K/Kick/assets/logo.png";
            case "jellyfin": return PREMID + "J/Jellyfin/assets/logo.png";
            case "tf1": case "m6": case "arte": case "francetv": case "molotov": case "freetv": case "rakuten": return IMAGES + cle + ".png";
            case "navigateur": return NAVIGATEUR;
            default: return IMAGES + "nightowl.png";
        }
    }
}
