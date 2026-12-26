package fr.alexisdechiara.accueil;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Tendances par plateforme (catalogue public), titres dans la langue affichée (Wikidata) et liens directs (JustWatch, puis Wikidata). */
final class Catalogue {
    private static final String FRANCE = "https://5cfe2edf73d5-omnicatalogs.baby-beamup.club/";
    private static final String BASE = "https://7a82163c306e-stremio-netflix-catalog-addon.baby-beamup.club/";
    private static final long FRAIS = 12 * 3600_000L, RESSAI = 3 * 60_000L;
    private static Catalogue seul;
    private final ExecutorService fil = Executors.newSingleThreadExecutor();
    /** À part : un titre touché n'attend pas la fin d'un long rafraîchissement. */
    private final ExecutorService filLien = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AtomicFile fichier, fiches;
    private volatile Map<String, List<Titre>> parPlat = new HashMap<>();
    private JSONObject wiki = new JSONObject();
    private final Context contexte;
    /** Celle des noms et des descriptions gardés ici. */
    private final String langue = Mots.langue();
    /** Dernière réception et dernier essai de chaque plateforme. */
    private final Map<String, Long> dates = new java.util.concurrent.ConcurrentHashMap<>(), essais = new HashMap<>(), essaisLiens = new HashMap<>();
    private long dernierWiki;
    /** Les plateformes dont la dernière demande de catalogue a échoué. */
    final Set<String> echecs = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static synchronized Catalogue de(Context c) {
        if (seul == null || !seul.langue.equals(Mots.langue())) seul = new Catalogue(c.getApplicationContext());
        return seul;
    }

    private Catalogue(Context c) {
        contexte = c;
        fichier = new AtomicFile(new File(c.getFilesDir(), "catalogue.json"));
        fiches = new AtomicFile(new File(c.getFilesDir(), "fiches.json"));
        try {
            if (fiches.getBaseFile().exists()) wiki = new JSONObject(new String(fiches.readFully(), StandardCharsets.UTF_8));
            // Une autre langue a été choisie : les noms sont à redemander, les liens et les durées restent bons.
            if (!wiki.optString("langue", "fr").equals(langue)) for (java.util.Iterator<String> i = wiki.keys(); i.hasNext(); ) {
                JSONObject f = wiki.optJSONObject(i.next());
                if (f != null) { f.remove("l"); f.remove("d"); f.remove("v"); }
            }
            wiki.put("langue", langue);
            if (fichier.getBaseFile().exists()) {
                JSONObject o = new JSONObject(new String(fichier.readFully(), StandardCharsets.UTF_8));
                boolean meme = o.optString("langue", "fr").equals(langue);
                Map<String, List<Titre>> m = new HashMap<>();
                for (Plat p : Plat.TOUTES) {
                    JSONArray a = o.optJSONArray(p.cle);
                    if (a == null) continue;
                    List<Titre> l = new ArrayList<>();
                    for (int i = 0; i < a.length(); i++) { Titre t = Titre.de(a.getJSONObject(i)); if (!meme) t.nomFr = t.desc = ""; l.add(t); }
                    m.put(p.cle, l);
                }
                parPlat = m;
                JSONObject d = o.optJSONObject("dates");
                if (meme && o.optInt("version") == 5) for (String k : m.keySet()) dates.put(k, d == null ? o.optLong("date") : d.optLong(k));
            }
        } catch (Exception e) { Log.w("Accueil", "cache illisible", e); }
    }

    List<Titre> de(Plat p) {
        List<Titre> l = parPlat.get(p.cle);
        return l == null ? new ArrayList<>() : l;
    }

    List<Titre> tous() {
        List<Titre> r = new ArrayList<>();
        for (Plat p : Plat.TOUTES) r.addAll(de(p));
        return r;
    }

    void rafraichir(Runnable fini) {
        fil.execute(() -> {
            if (tendances(false)) ui.post(fini);
            long t = System.currentTimeMillis();
            if (t - dernierWiki > RESSAI && fiches()) ui.post(fini);
            if (liens()) ui.post(fini);
        });
    }

    long date() { long m = 0; for (long d : dates.values()) m = Math.max(m, d); return m; }

    /** Demande tout de suite les catalogues, sans attendre les douze heures. */
    void forcer(java.util.function.Consumer<Boolean> fini) {
        fil.execute(() -> {
            boolean bien = tendances(true);
            ui.post(() -> fini.accept(bien));
        });
    }

    /** Seulement les plateformes installées ; une qui a échoué est redemandée au bout de cinq minutes. */
    private boolean tendances(boolean toutes) {
        Map<String, List<Titre>> m = new HashMap<>(parPlat);
        boolean bien = false;
        for (Plat p : Plat.TOUTES) {
            if (p.catalogue == null || p.installe(contexte) == null) continue;
            long t = System.currentTimeMillis();
            if (!toutes && (t - dates.getOrDefault(p.cle, 0L) < FRAIS || t - essais.getOrDefault(p.cle, 0L) < 5 * 60_000L)) continue;
            try {
                boolean fr = langue.equals("fr");
                JSONArray f, s;
                try { f = france(p, "movie"); s = france(p, "series"); if (f.length() + s.length() == 0) throw new IOException("vide"); }
                catch (IOException | org.json.JSONException e) {
                    // Une vieille liste française vaut mieux que le secours, en anglais.
                    if (p.secours == null || !de(p).isEmpty()) throw e;
                    fr = false;
                    f = new JSONObject(lire(BASE + "catalog/movie/" + p.secours + ".json", null)).getJSONArray("metas");
                    s = new JSONObject(lire(BASE + "catalog/series/" + p.secours + ".json", null)).getJSONArray("metas");
                }
                List<Titre> l = new ArrayList<>();
                for (int i = 0; i < 12; i++) {
                    if (i < f.length()) l.add(convertir(f.getJSONObject(i), p, false, fr));
                    if (i < s.length()) l.add(convertir(s.getJSONObject(i), p, true, fr));
                }
                for (Titre x : l) appliquer(x);
                if (l.isEmpty()) throw new IOException("vide");
                m.put(p.cle, l); bien = true; echecs.remove(p.cle); dates.put(p.cle, System.currentTimeMillis());
            } catch (Exception e) { echecs.add(p.cle); essais.put(p.cle, System.currentTimeMillis()); Log.w("Accueil", "tendances " + p.nom, e); }
        }
        if (bien) { parPlat = m; enregistrer(); }
        return bien;
    }

    /** Les tendances sont celles de la France dans toutes les langues : les liens et les plateformes sont prévus pour elle. */
    private static JSONArray france(Plat p, String type) throws IOException, org.json.JSONException {
        return new JSONObject(lire(FRANCE + "FR_fr_" + p.catalogue + "/catalog/" + type + "/FR_fr_jw_tnd_" + p.catalogue + ".json", null)).getJSONArray("metas");
    }

    /** Année et durée, demandées seulement pour le titre affiché en grand. */
    void details(Titre t, Runnable fini) {
        if (t.minutes > 0 || !t.annee.isEmpty() || !t.id.matches("tt\\d+")) return;
        fil.execute(() -> {
            try {
                JSONObject f = wiki.optJSONObject(t.id);
                if (f == null || !f.has("y")) {
                    JSONObject m = new JSONObject(lire("https://v3-cinemeta.strem.io/meta/" + (t.serie ? "series" : "movie") + "/" + t.id + ".json", null)).getJSONObject("meta");
                    String a = m.optString("releaseInfo");
                    if (f == null) f = new JSONObject();
                    f.put("y", a.length() >= 4 ? a.substring(0, 4) : a).put("m", minutes(m.optString("runtime")));
                    if (wiki.has(t.id)) { wiki.put(t.id, f); ecrire(fiches, wiki); }
                }
                t.annee = f.optString("y"); t.minutes = f.optInt("m") < 5 ? 0 : f.optInt("m");
                ui.post(fini);
            } catch (Exception e) { Log.w("Accueil", "détails : " + e.getMessage()); }
        });
    }

    private static Titre convertir(JSONObject o, Plat p, boolean serie, boolean fr) {
        Titre t = new Titre();
        t.id = o.optString("id"); t.nom = o.optString("name"); t.plat = p.cle; t.serie = serie;
        if (fr) { t.nomFr = t.nom; t.desc = o.optString("description"); }
        String a = o.optString("releaseInfo", o.optString("year"));
        t.annee = a.length() >= 4 ? a.substring(0, 4) : a;
        t.minutes = minutes(o.optString("runtime"));
        if (t.minutes < 5) t.minutes = 0; // donnée fausse : mieux vaut ne rien afficher
        t.note = o.optDouble("imdbRating", 0);
        JSONArray g = o.optJSONArray("genres");
        if (g == null) g = o.optJSONArray("genre");
        t.genres = new String[g == null ? 0 : g.length()];
        for (int i = 0; i < t.genres.length; i++) t.genres[i] = Home.genreFr(g.optString(i));
        return t;
    }

    /** « 167 min », « 1h30min », « 2 h » ou « 45 ». */
    static int minutes(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\s*(?:(\\d+)\\s*h)?\\s*(\\d+)?").matcher(s);
        if (!m.find()) return 0;
        return (m.group(1) == null ? 0 : 60 * Integer.parseInt(m.group(1))) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
    }

    /** Un titre récent n'a pas tout de suite son nom traduit ni son lien : on revérifie chaque semaine. */
    private static boolean aChercher(JSONObject f) {
        if (f == null) return true;
        boolean complet = f.has("l") && (f.has("n") || f.has("df") || f.has("ds") || f.has("p") || f.has("c"));
        return !complet && System.currentTimeMillis() - f.optLong("v") > 7 * 86_400_000L;
    }

    /** Une seule requête groupée pour tous les titres inconnus. */
    private boolean fiches() {
        Set<String> ids = new LinkedHashSet<>();
        for (Titre t : tous()) if (t.id.matches("tt\\d+") && aChercher(wiki.optJSONObject(t.id))) ids.add(t.id);
        if (ids.isEmpty()) return false;
        dernierWiki = System.currentTimeMillis();
        StringBuilder v = new StringBuilder();
        for (String i : ids) v.append('"').append(i).append("\" ");
        // La première langue qui a une réponse l'emporte.
        List<String> langues = Mots.wikidata(), noms = new ArrayList<>(), textes = new ArrayList<>();
        StringBuilder choix = new StringBuilder();
        for (int i = 0; i < langues.size(); i++) {
            noms.add("?l" + i); textes.add("?d" + i);
            choix.append(" OPTIONAL { ?i rdfs:label ?l").append(i).append(" FILTER(LANG(?l").append(i).append(")=\"").append(langues.get(i)).append("\") }")
                .append(" OPTIONAL { ?i schema:description ?d").append(i).append(" FILTER(LANG(?d").append(i).append(")=\"").append(langues.get(i)).append("\") }");
        }
        String q = "SELECT ?imdb (COALESCE(" + String.join(", ", noms) + ") AS ?l) (COALESCE(" + String.join(", ", textes) + ") AS ?d) ?n ?df ?ds ?p ?c WHERE { VALUES ?imdb { " + v + "} ?i wdt:P345 ?imdb ."
            + choix
            + " OPTIONAL { ?i wdt:P1874 ?n } OPTIONAL { ?i wdt:P7595 ?df } OPTIONAL { ?i wdt:P7596 ?ds }"
            + " OPTIONAL { ?i wdt:P8055 ?p } OPTIONAL { ?i wdt:P11330 ?c } }";
        try {
            JSONArray b = new JSONObject(lire("https://query.wikidata.org/sparql", "query=" + URLEncoder.encode(q, "UTF-8")))
                .getJSONObject("results").getJSONArray("bindings");
            for (String i : ids) { if (!wiki.has(i)) wiki.put(i, new JSONObject()); wiki.getJSONObject(i).put("v", System.currentTimeMillis()); }
            for (int i = 0; i < b.length(); i++) {
                JSONObject r = b.getJSONObject(i), f = wiki.getJSONObject(r.getJSONObject("imdb").getString("value"));
                for (String k : new String[] {"l", "d", "n", "df", "ds", "p", "c"})
                    if (r.has(k) && !f.has(k)) f.put(k, r.getJSONObject(k).getString("value"));
            }
            for (Titre t : tous()) appliquer(t);
            for (Plat p : Plat.TOUTES) { int n = 0; for (Titre t : de(p)) if (!t.lien.isEmpty()) n++; if (p.suivi) Log.i("Accueil", "liens directs " + p.nom + " : " + n + "/" + de(p).size()); }
            ecrire(fiches, wiki);
            enregistrer();
            return true;
        } catch (Exception e) { Log.w("Accueil", "Wikidata : " + e.getMessage()); return false; }
    }

    /** Deux demandes par plateforme, pour tous ses titres à la fois, et seulement s'il en manque. Les liens trouvés sont gardés dans fiches.json. */
    private boolean liens() {
        boolean bien = false;
        for (Plat p : Plat.TOUTES) {
            if (p.catalogue == null || p.installe(contexte) == null) continue;
            long t = System.currentTimeMillis();
            if (t - essaisLiens.getOrDefault(p.cle, 0L) < FRAIS) continue;
            try {
                for (boolean serie : new boolean[] {false, true}) {
                    boolean manque = false;
                    for (Titre x : de(p)) manque |= x.serie == serie && x.id.matches("tt\\d+") && x.aLier();
                    if (!manque) continue;
                    essaisLiens.put(p.cle, t);
                    Map<String, Liens.Lien> l = Liens.tendances(p, serie);
                    for (Titre x : de(p)) { Liens.Lien y = x.serie == serie ? l.get(x.id) : null; if (y != null) { garder(x, y); bien = true; } }
                }
            } catch (Exception e) { essaisLiens.put(p.cle, t - FRAIS + 5 * 60_000L); Log.w("Accueil", "liens " + p.nom + " : " + e.getMessage()); }
        }
        if (bien) { enregistrer(); try { ecrire(fiches, wiki); } catch (IOException e) { Log.w("Accueil", "liens non écrits", e); } }
        return bien;
    }

    /** Sur le fil du catalogue seulement. */
    private void garder(Titre t, Liens.Lien l) throws org.json.JSONException {
        long m = System.currentTimeMillis();
        if (!wiki.has(t.id)) wiki.put(t.id, new JSONObject());
        wiki.getJSONObject(t.id).put("j." + t.plat, new JSONObject().put("lecture", l.lecture).put("page", l.page).put("lie", m));
        t.lier(l.lecture, l.page, m);
    }

    /**
     * Cherche le lien d'un titre touché qui n'en a pas, ou plus de récent. fini est appelé une fois, au plus tard après le délai.
     * Celui d'un titre hors des tendances n'est pas écrit ici, ce serait un historique en clair : il est gardé, chiffré, avec le titre (voir Prive).
     */
    void lier(Titre t, long delai, Runnable fini) {
        Plat p = Plat.de(t.plat);
        if (p == null || p.catalogue == null || Series.inconnue(t) || !t.aLier()) { fini.run(); return; }
        boolean[] dit = new boolean[1];
        Runnable une = () -> { if (!dit[0]) { dit[0] = true; fini.run(); } };
        ui.postDelayed(une, delai);
        filLien.execute(() -> {
            Liens.Lien l = null;
            try { l = Liens.chercher(p, t); } catch (Exception e) { Log.w("Accueil", "lien : " + e.getClass().getSimpleName()); /* sans le titre, pour ne pas l'écrire dans le journal */ }
            Liens.Lien r = l;
            ui.post(() -> {
                if (r != null) {
                    t.lier(r.lecture, r.page, System.currentTimeMillis());
                    Prive.de(contexte).lier(t);
                    fil.execute(() -> {
                        try { for (Titre x : de(p)) if (x.id.equals(t.id)) { garder(x, r); ecrire(fiches, wiki); } }
                        catch (Exception e) { Log.w("Accueil", "lien non écrit : " + e.getClass().getSimpleName()); }
                    });
                }
                une.run();
            });
        });
    }

    private void appliquer(Titre t) {
        JSONObject f = wiki.optJSONObject(t.id);
        if (f == null) return;
        if (t.nomFr.isEmpty()) t.nomFr = f.optString("l");
        if (t.desc.isEmpty()) t.desc = f.optString("d");
        if (t.annee.isEmpty()) t.annee = f.optString("y");
        if (t.minutes == 0 && f.optInt("m") >= 5) t.minutes = f.optInt("m");
        JSONObject j = f.optJSONObject("j." + t.plat);
        if (j != null) t.lier(j.optString("lecture"), j.optString("page"), j.optLong("lie"));
        switch (t.plat) {
            case "netflix": t.lien = f.optString("n"); break;
            case "disney": t.lien = f.optString(t.serie ? "ds" : "df"); break;
            case "prime": t.lien = f.optString("p"); break;
            case "crunchyroll": t.lien = f.optString("c"); break;
            default: break;
        }
    }

    private void enregistrer() {
        try {
            JSONObject o = new JSONObject().put("version", 5).put("langue", langue).put("dates", new JSONObject(dates));
            for (Map.Entry<String, List<Titre>> e : parPlat.entrySet()) {
                JSONArray a = new JSONArray();
                for (Titre t : e.getValue()) a.put(t.json());
                o.put(e.getKey(), a);
            }
            ecrire(fichier, o);
        } catch (Exception e) { Log.w("Accueil", "cache non écrit", e); }
    }

    private static void ecrire(AtomicFile f, JSONObject o) throws IOException {
        FileOutputStream s = f.startWrite();
        try { s.write(o.toString().getBytes(StandardCharsets.UTF_8)); f.finishWrite(s); }
        catch (IOException e) { f.failWrite(s); throw e; }
    }

    static String lire(String url, String corps) throws IOException { return lire(url, corps, "application/x-www-form-urlencoded", "application/sparql-results+json"); }

    static String lire(String url, String corps, String type, String attendu) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(12000); h.setReadTimeout(40000);
            h.setRequestProperty("User-Agent", "NightOwlLauncher/1.0 (+https://github.com/alexisdechiara/night-owl-launcher)");
            if (corps != null) {
                h.setRequestProperty("Accept", attendu);
                h.setRequestProperty("Content-Type", type);
                h.setDoOutput(true);
                try (OutputStream o = h.getOutputStream()) { o.write(corps.getBytes(StandardCharsets.UTF_8)); }
            }
            if (h.getResponseCode() != 200) throw new IOException("code " + h.getResponseCode());
            try (InputStream i = h.getInputStream()) { return new String(octets(i), StandardCharsets.UTF_8); }
        } finally { h.disconnect(); }
    }

    static byte[] octets(InputStream i) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] t = new byte[16384];
        for (int n; (n = i.read(t)) > 0; ) b.write(t, 0, n);
        return b.toByteArray();
    }
}
