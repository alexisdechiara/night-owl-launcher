package fr.alexisdechiara.accueil;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Xml;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/**
 * Les packs d'icônes installés, au format commun à ADW, Nova et Lawnchair : un fichier « appfilter » relie chaque appli à un dessin.
 * Lire un pack est long : les icônes du pack choisi (réglage « packIcones ») sont préparées en arrière-plan et gardées en fichiers.
 */
final class Pack {
    /** Un pack déclare en général plusieurs de ces actions ; une seule suffit à le reconnaître. */
    private static final String[] ACTIONS = {"org.adw.launcher.THEMES", "org.adw.ActivityStarter.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme", "com.anddoes.launcher.THEME"};
    private static final ExecutorService FIL = Executors.newSingleThreadExecutor();

    private final String paquet;
    private final Resources res;
    /** Dessin par activité (« paquet/classe »), puis par appli : une mise à jour change parfois le nom de l'activité. */
    private final Map<String, String> activites = new HashMap<>();
    private final Map<String, Set<String>> applis = new HashMap<>();
    private final Set<String> dessins = new LinkedHashSet<>();

    /** À appeler hors du fil principal. */
    Pack(Context c, String paquet) throws PackageManager.NameNotFoundException {
        this.paquet = paquet;
        res = c.getPackageManager().getResourcesForApplication(paquet);
        try { lire(); }
        catch (IOException | XmlPullParserException | RuntimeException e) { Log.w("Accueil", "pack " + paquet + " : " + e.getMessage()); /* ce qui est déjà lu sert */ }
    }

    /** Paquet puis nom de chaque pack installé. */
    static Map<String, String> installes(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, String> m = new LinkedHashMap<>();
        for (String a : ACTIONS) for (ResolveInfo i : pm.queryIntentActivities(new Intent(a), 0))
            if (!m.containsKey(i.activityInfo.packageName)) m.put(i.activityInfo.packageName, i.activityInfo.applicationInfo.loadLabel(pm).toString());
        return m;
    }

    private void lire() throws IOException, XmlPullParserException {
        int i = res.getIdentifier("appfilter", "xml", paquet);
        if (i != 0) { try (android.content.res.XmlResourceParser x = res.getXml(i)) { lire(x); } return; }
        InputStream f;
        try { f = res.getAssets().open("appfilter.xml"); }
        catch (IOException e) {
            i = res.getIdentifier("appfilter", "raw", paquet);
            if (i == 0) throw e;
            f = res.openRawResource(i);
        }
        try (InputStream o = f) { XmlPullParser x = Xml.newPullParser(); x.setInput(o, null); lire(x); }
    }

    private void lire(XmlPullParser x) throws IOException, XmlPullParserException {
        for (int t; (t = x.next()) != XmlPullParser.END_DOCUMENT; ) {
            if (t != XmlPullParser.START_TAG || !"item".equals(x.getName())) continue;
            String c = x.getAttributeValue(null, "component"), d = x.getAttributeValue(null, "drawable");
            if (c == null || d == null || d.isEmpty()) continue;
            dessins.add(d);
            int a = c.indexOf('{'), b = c.indexOf('/'), z = c.lastIndexOf('}');
            if (a < 0 || b < a || z < b) continue;
            String s = c.substring(a + 1, b).trim(), k = c.substring(b + 1, z).trim();
            activites.putIfAbsent(s + "/" + (k.startsWith(".") ? s + k : k), d);
            applis.computeIfAbsent(s, y -> new LinkedHashSet<>()).add(d);
        }
    }

    /** Le dessin prévu pour cette appli, ou null. */
    private String prevu(Context c, String s) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(s);
        ComponentName n = i == null ? null : i.getComponent();
        String d = n == null ? null : activites.get(s + "/" + n.getClassName());
        if (d != null) return d;
        Set<String> l = applis.get(s);
        return l == null ? null : l.iterator().next();
    }

    private Bitmap dessiner(String d) {
        try {
            int i = res.getIdentifier(d, "drawable", paquet);
            if (i == 0) i = res.getIdentifier(d, "mipmap", paquet);
            Drawable x = i == 0 ? null : res.getDrawableForDensity(i, DisplayMetrics.DENSITY_XXXHIGH, null);
            return x == null ? null : Site.dessiner(x);
        } catch (RuntimeException e) { return null; }
    }

    /** Les icônes à montrer pour une appli : celles que le pack lui destine, puis celles dont le nom ressemble au sien. */
    List<Bitmap> propositions(Context c, String s, String nom) {
        Set<String> l = new LinkedHashSet<>();
        String d = prevu(c, s);
        if (d != null) l.add(d);
        l.addAll(applis.getOrDefault(s, new LinkedHashSet<>()));
        Plat p = Plat.duPaquet(s);
        if (p != null) for (String x : p.paquets) l.addAll(applis.getOrDefault(x, new LinkedHashSet<>()));
        l.addAll(semblables(dessins, nom));
        List<Bitmap> r = new ArrayList<>();
        for (String x : l) {
            if (r.size() == 8) break;
            Bitmap b = dessiner(x);
            if (b != null && r.stream().noneMatch(b::sameAs)) r.add(b);
        }
        return r;
    }

    /** « Prime Video » retrouve prime_video, puis amazon_prime_video. Un nom court doit être un mot entier : « M6 » ne ramène pas m60. */
    static List<String> semblables(Collection<String> dessins, String nom) {
        String n = simple(nom);
        List<String> egaux = new ArrayList<>(), mots = new ArrayList<>(), dedans = new ArrayList<>();
        if (n.length() < 2) return egaux;
        for (String d : dessins) {
            String s = simple(d);
            if (s.equals(n)) egaux.add(d);
            else if (("_" + d.toLowerCase(Locale.ROOT) + "_").contains("_" + n + "_")) mots.add(d);
            else if (n.length() >= 5 && s.contains(n)) dedans.add(d);
        }
        egaux.addAll(mots); egaux.addAll(dedans);
        return egaux;
    }

    private static String simple(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    // ---- Le pack choisi

    static String choisi(SharedPreferences r) { return r.getString("packIcones", ""); }

    private static File racine(Context c) { return new File(c.getFilesDir(), "packs"); }

    /** L'icône déjà préparée pour cette appli, ou null si aucun pack n'est choisi ou s'il ne la connaît pas. */
    static Bitmap icone(Context c, String s) {
        SharedPreferences r = Prive.de(c).reglages();
        String d = r.getString("packPret", "");
        if (choisi(r).isEmpty() || d.isEmpty()) return null;
        File f = new File(new File(racine(c), d), s + ".png");
        return f.length() == 0 ? null : BitmapFactory.decodeFile(f.getPath());
    }

    /** Prépare ce qui manque : nouveau pack, pack mis à jour ou appli installée depuis. « dabord » passe en premier. */
    static void preparer(Context x, List<String> dabord, Runnable change) {
        Context c = x.getApplicationContext();
        FIL.execute(() -> {
            try { preparerIci(c, dabord, change); } catch (RuntimeException e) { Log.w("Accueil", "pack : " + e.getMessage()); }
        });
    }

    private static void preparerIci(Context c, List<String> dabord, Runnable change) {
        SharedPreferences r = Prive.de(c).reglages();
        String pack = choisi(r);
        if (pack.isEmpty()) { if (r.contains("packPret")) { r.edit().remove("packPret").apply(); menage(c, ""); } return; }
        PackageManager pm = c.getPackageManager();
        String nom;
        try { nom = pack + "@" + pm.getPackageInfo(pack, 0).lastUpdateTime; }
        catch (PackageManager.NameNotFoundException e) { // pack désinstallé
            r.edit().remove("packIcones").remove("packPret").apply();
            menage(c, ""); change.run();
            return;
        }
        File ici = new File(racine(c), nom);
        ici.mkdirs();
        Set<String> tous = new LinkedHashSet<>(dabord);
        for (ResolveInfo i : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) tous.add(i.activityInfo.packageName);
        // Un fichier vide note une appli que le pack ne connaît pas.
        tous.removeIf(s -> Site.est(s) || new File(ici, s + ".png").exists());
        Pack p = null;
        boolean pret = nom.equals(r.getString("packPret", "")), nouveau = false;
        for (String s : tous) {
            if (!choisi(r).equals(pack)) return; // un autre choix attend son tour
            if (!pret && !dabord.contains(s)) { pret(c, r, nom); pret = true; nouveau = false; change.run(); }
            try {
                if (p == null) p = new Pack(c, pack);
                String d = p.prevu(c, s);
                nouveau |= garder(new File(ici, s + ".png"), d == null ? null : p.dessiner(d));
            } catch (PackageManager.NameNotFoundException | IOException e) { Log.w("Accueil", "pack : " + e.getMessage()); return; }
        }
        if (!pret) { pret(c, r, nom); nouveau = true; }
        if (nouveau) change.run();
    }

    private static void pret(Context c, SharedPreferences r, String nom) { r.edit().putString("packPret", nom).apply(); menage(c, nom); }

    private static boolean garder(File f, Bitmap b) throws IOException {
        File t = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(t)) { if (b != null) b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        if (!t.renameTo(f)) throw new IOException("icône non enregistrée");
        return b != null;
    }

    private static void menage(Context c, String garde) {
        File[] l = racine(c).listFiles();
        if (l == null) return;
        for (File d : l) if (!d.getName().equals(garde)) {
            File[] m = d.listFiles();
            if (m != null) for (File f : m) f.delete();
            d.delete();
        }
    }
}
