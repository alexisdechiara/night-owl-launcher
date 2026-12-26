package fr.alexisdechiara.accueil;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Les plateformes de streaming. Seules celles dont suivi vaut true peuvent être notées dans « Reprendre ». */
final class Plat {
    final String cle, nom, catalogue, secours;
    final int fond, encre;
    final boolean suivi;
    final String[] paquets;

    private Plat(String cle, String nom, String catalogue, String secours, int fond, int encre, String... paquets) {
        this.cle = cle; this.nom = nom; this.catalogue = catalogue; this.secours = secours; this.fond = fond; this.encre = encre;
        this.suivi = catalogue != null; this.paquets = paquets;
    }

    static final Plat[] TOUTES = {
        new Plat("netflix", "Netflix", "nfx", "nfx", 0xFF8E1F26, 0xFFFFFFFF, "com.netflix.mediaclient"),
        new Plat("disney", "Disney+", "dnp", "dnp", 0xFF1F3C88, 0xFFFFFFFF, "com.disney.disneyplus"),
        new Plat("prime", "Prime Video", "prv", "amp", 0xFF17607F, 0xFFFFFFFF, "com.amazon.avod.thirdpartyclient"),
        new Plat("crunchyroll", "Crunchyroll", "cru", "cru", 0xFFA8480F, 0xFFFFFFFF, "com.crunchyroll.crunchyroid"),
        new Plat("canal", "Canal+", "cpd", null, 0xFF111111, 0xFFFFFFFF, "com.canal.android.canal"),
        new Plat("hbomax", "HBO Max", "mxx", null, 0xFF1B1464, 0xFFFFFFFF, "com.wbd.stream"),
        new Plat("tf1", "TF1+", "tf1", null, 0xFF1B2A8A, 0xFFFFFFFF, "fr.tf1.mytf1"),
        new Plat("francetv", "France TV", "fra", null, 0xFF2B2F36, 0xFFFFFFFF, "fr.francetv.pluzz"),
        new Plat("molotov", "Molotov", null, null, 0xFF1A1A1A, 0xFFFFFFFF, "tv.molotov.app"),
        new Plat("freetv", "Free TV", null, null, 0xFFB3161E, 0xFFFFFFFF, "net.oqee.androidmobile"),
        new Plat("twitch", "Twitch", null, null, 0xFF5F3CA6, 0xFFFFFFFF, "tv.twitch.android.app", "com.github.andreyasadchy.xtra"),
        new Plat("youtube", "YouTube", null, null, 0xFFF1E9DA, 0xFF7D1418, "app.morphe.android.youtube", "app.revanced.android.youtube", "com.google.android.youtube"),
        new Plat("arte", "ARTE", "art", null, 0xFFB8421A, 0xFFFFFFFF, "tv.arte.plus7"),
        new Plat("m6", "M6+", "sxp", null, 0xFF1C1C3A, 0xFFFFFFFF, "fr.m6.m6replay"),
        new Plat("apple", "Apple TV", "atp", "atp", 0xFF1C1C1E, 0xFFFFFFFF, "com.apple.atve.androidtv.appletv"),
        new Plat("paramount", "Paramount+", "pmp", null, 0xFF0B4FB3, 0xFFFFFFFF, "com.cbs.ca", "com.cbs.app"),
        new Plat("mubi", "MUBI", "mbi", null, 0xFF20304A, 0xFFFFFFFF, "com.mubi"),
        new Plat("pluto", "Pluto TV", "ptv", null, 0xFF2A2140, 0xFFFFFFFF, "tv.pluto.android"),
        new Plat("rakuten", "Rakuten TV", "wki", null, 0xFF8C1420, 0xFFFFFFFF, "tv.wuaki"),
        new Plat("plex", "Plex", "plx", null, 0xFF6B4A08, 0xFFFFFFFF, "com.plexapp.android"),
        new Plat("kick", "Kick", null, null, 0xFF16351A, 0xFFFFFFFF, "com.kick.mobile"),
        new Plat("jellyfin", "Jellyfin", null, null, 0xFF1F2A52, 0xFFFFFFFF, "org.jellyfin.mobile"),
    };

    /** Les applis ajoutées à la main (réglage « plateformes ») : une ouverture simple, sans catalogue. */
    private static volatile List<Plat> ajoutees = new ArrayList<>();

    static void charger(Context c, android.content.SharedPreferences r) {
        List<Plat> l = new ArrayList<>();
        PackageManager pm = c.getPackageManager();
        for (String s : r.getString("plateformes", "").split(",")) {
            if (s.isEmpty()) continue;
            String nom = s;
            if (Site.est(s)) nom = Site.nom(r, s);
            else try { nom = pm.getApplicationInfo(s, 0).loadLabel(pm).toString(); } catch (PackageManager.NameNotFoundException e) { /* gardée au cas où elle revienne */ }
            l.add(new Plat("app:" + s, nom, null, null, 0xFF2B2F36, 0xFFFFFFFF, s));
        }
        ajoutees = l;
    }

    /** Connues de l'accueil, mais absentes tant qu'on ne les ajoute pas à la main. */
    private static final Set<String> RETIREES = Set.of("molotov", "freetv");

    /** Les plateformes retirées de l'accueil (réglage « masquees »), dans une copie modifiable. */
    static Set<String> retirees(android.content.SharedPreferences r) { return new HashSet<>(r.getStringSet("masquees", RETIREES)); }

    /** Une seule fois : un choix enregistré avant que RETIREES existe la reçoit aussi. */
    static void migrer(android.content.SharedPreferences r) {
        if (r.getBoolean("retireesDepart", false)) return;
        Set<String> s = retirees(r);
        s.addAll(RETIREES);
        r.edit().putStringSet("masquees", s).putBoolean("retireesDepart", true).apply();
    }

    boolean ajoutee() { return cle.startsWith("app:"); }

    static List<Plat> toutes() { List<Plat> l = new ArrayList<>(Arrays.asList(TOUTES)); l.addAll(ajoutees); return l; }

    static Plat de(String cle) {
        for (Plat p : toutes()) if (p.cle.equals(cle)) return p;
        return null;
    }

    static Plat duPaquet(String paquet) {
        for (Plat p : TOUTES) for (String s : p.paquets) if (s.equals(paquet)) return p;
        return null;
    }

    String installe(Context c) {
        PackageManager pm = c.getPackageManager();
        for (String s : paquets) if (Site.est(s) ? Site.present(c, s) : pm.getLaunchIntentForPackage(s) != null) return s;
        return null;
    }

    /** Les adresses à essayer dans l'ordre : les liens directs vers le titre, puis la recherche de la plateforme si elle en a une. */
    List<String> adresses(Titre t) {
        if (Series.inconnue(t)) return new ArrayList<>();
        List<String> l = Liens.ordre(t, t.lien.isEmpty() ? "" : wikidata(t));
        String q = Uri.encode(t.titre());
        switch (cle) {
            case "netflix": l.add("https://www.netflix.com/search?q=" + q); break;
            case "prime": l.add("https://app.primevideo.com/search?phrase=" + q); break;
            case "francetv": l.add("https://www.france.tv/recherche/?q=" + q); break;
            default: break;
        }
        return l;
    }

    private String wikidata(Titre t) {
        switch (cle) {
            case "netflix": return "https://www.netflix.com/title/" + t.lien;
            case "disney": return "https://www.disneyplus.com/" + (t.serie ? "series" : "movies") + "/wd/" + t.lien;
            case "prime": return "https://app.primevideo.com/detail/" + t.lien;
            case "crunchyroll": return "https://www.crunchyroll.com/series/" + t.lien;
            default: return "";
        }
    }

    /** Renvoie true si le titre lui-même a été demandé, false si seule l'appli s'est ouverte. */
    boolean ouvrir(Context c, Titre t) {
        String p = installe(c);
        if (p == null) return false;
        Ecran.lancer(t);
        if (Site.est(p)) return Site.ouvrir(c, p);
        if (t != null) for (String a : adresses(t)) try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(a)).setPackage(p).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // Déjà ouverte, Disney+ ignore un lien de lecture et reste sur le titre d'avant : elle repart de zéro.
            if (cle.equals("disney") && a.contains("/play/")) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
            c.startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) { /* l'appli ne connaît pas cette adresse : la suivante, puis l'appli seule */ }
        c.startActivity(c.getPackageManager().getLaunchIntentForPackage(p));
        return t == null;
    }
}
