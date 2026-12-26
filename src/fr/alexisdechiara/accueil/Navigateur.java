package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.media.MediaMetadata;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Les vidéos regardées dans Firefox, pour Discord seulement : elles ne sont jamais notées dans « Reprendre ».
 * Éteint au départ, navigateur par navigateur. Firefox donne à Android le titre de la vidéo ou de la page, rarement le site.
 */
final class Navigateur {
    static final List<String> PAQUETS = Arrays.asList("org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.fenix", "org.mozilla.fennec_fdroid");
    /** Ce que Firefox écrit à la place du titre d'un onglet privé. */
    private static final String PRIVE = "mozac_feature_media_notification_private_mode";
    private static final List<String> PRIVES = Arrays.asList("Un site lit un élément multimédia", "A site is playing media");

    private Navigateur() { }

    static boolean est(String paquet) { return PAQUETS.contains(paquet); }

    static boolean permis(SharedPreferences r, String paquet) { return r.getStringSet("discordNavigateurs", Collections.emptySet()).contains(paquet); }

    static List<String> installes(Context c) {
        List<String> l = new ArrayList<>();
        for (String s : PAQUETS) if (c.getPackageManager().getLaunchIntentForPackage(s) != null) l.add(s);
        return l;
    }

    static String nom(Context c, String paquet) {
        try { return c.getPackageManager().getApplicationInfo(paquet, 0).loadLabel(c.getPackageManager()).toString().trim(); }
        catch (PackageManager.NameNotFoundException e) { return "Firefox"; }
    }

    /** Un titre de page, séparé du site quand on le reconnaît. site est vide sinon. */
    static final class Page {
        final String titre, info, site; final Plat plat;
        Page(String titre, String info, String site, Plat plat) { this.titre = titre; this.info = info; this.site = site; this.plat = plat; }
    }

    /** Ce que Discord peut montrer, ou null : onglet privé, plateforme refusée, ou rien à dire. */
    static Affichage.Brute lire(Suivi s, Prive prive, String paquet, MediaMetadata d) {
        String a = Suivi.titre(d), b = Suivi.info(d);
        if (a.isEmpty() || prive(s, paquet, a)) return null;
        Page p = page(a, b);
        String nom = nom(s, paquet);
        // Une appli cachée de Discord l'est aussi quand on la regarde sur son site.
        if (p.plat != null) for (String x : p.plat.paquets) if (!Presence.permise(prive.reglages(), x)) return null;
        String cle = p.plat == null ? "navigateur" : p.plat.cle, appli = p.site.isEmpty() ? nom : Mots.de(R.string.via, p.site, nom);
        boolean exclu = false;
        if (!p.titre.isEmpty()) for (Plat x : Plat.TOUTES) if (x.suivi && prive.exclu(s.trouver(x, p.titre, "", null).id)) { exclu = true; break; }
        return exclu ? new Affichage.Brute(paquet, cle, appli, "", "", "") : new Affichage.Brute(paquet, cle, appli, p.titre, p.info, "");
    }

    /** Firefox écrit une phrase toute faite, dans sa langue. S'il la change, c'est elle qui serait montrée, jamais le vrai titre. */
    private static boolean prive(Context c, String paquet, String titre) {
        if (PRIVES.contains(titre)) return true;
        try {
            Context f = c.createPackageContext(paquet, 0);
            int id = f.getResources().getIdentifier(PRIVE, "string", paquet);
            if (id == 0) return false;
            if (titre.equals(f.getString(id))) return true;
            for (Locale l : new Locale[] {Locale.FRENCH, Locale.ENGLISH}) {
                Configuration g = new Configuration(f.getResources().getConfiguration());
                g.setLocale(l);
                if (titre.equals(f.createConfigurationContext(g).getString(id))) return true;
            }
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException | SecurityException e) { /* les phrases connues suffisent */ }
        return false;
    }

    /** « (3) Dark | Netflix » donne Dark et Netflix. Une adresse n'est jamais montrée entière : seul le nom du site en est gardé. */
    static Page page(String a, String b) {
        String site = "";
        if (adresse(b)) { site = hote(b); b = ""; }
        if (adresse(a)) { if (site.isEmpty()) site = hote(a); a = ""; }
        a = a.replaceFirst("^\\(\\d+\\+?\\)\\s+", "").trim();
        Plat p = duSite(site);
        String[] m = a.split("\\s+[-–—|•·]\\s+");
        Plat fin = m.length == 0 ? null : duNom(m[m.length - 1]);
        if (fin != null && (p == null || p == fin)) {
            p = fin;
            a = m.length == 1 ? "" : a.replaceFirst("\\s+[-–—|•·]\\s+[^-–—|•·]*$", "").trim();
        }
        return new Page(a, b, p == null ? site : p.nom, p);
    }

    private static boolean adresse(String s) { return s.matches("(?i)[a-z][a-z0-9+.-]*://.*|(?i)(about|data|blob|file):.*"); }

    /** Le nom du site seul, sans chemin ni compte. Vide pour une adresse locale ou en chiffres. */
    private static String hote(String s) {
        String h;
        try { h = new java.net.URI(s.replaceFirst("[?#].*$", "")).getHost(); } catch (java.net.URISyntaxException e) { return ""; }
        if (h == null || !h.contains(".") || h.contains(":") || h.matches("[\\d.]+") || h.matches("(?i).*\\.(local|lan|home|internal|arpa)")) return "";
        return h.toLowerCase(Locale.ROOT).replaceFirst("^(www|m)\\.", "");
    }

    private static Plat duSite(String hote) {
        for (String x : hote.split("\\.")) { Plat p = duNom(x); if (p != null) return p; }
        return hote.equals("france.tv") || hote.endsWith(".france.tv") ? Plat.de("francetv") : null;
    }

    private static Plat duNom(String s) {
        String n = Suivi.normal(s);
        if (n.isEmpty()) return null;
        for (Plat p : Plat.TOUTES) if (n.equals(Suivi.normal(p.nom))) return p;
        return n.equals("mycanal") || n.equals("canalplus") ? Plat.de("canal") : n.equals("disneyplus") ? Plat.de("disney") : null;
    }
}
