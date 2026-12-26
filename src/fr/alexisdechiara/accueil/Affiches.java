package fr.alexisdechiara.accueil;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** L'affiche d'un titre absent des tendances, cherchée par son nom pour l'accueil et pour Discord. Rien n'est écrit sur le disque : ce serait un historique en clair. */
final class Affiches {
    private static final long RESSAI = 10 * 60_000L;
    private static final ExecutorService FIL = Executors.newSingleThreadExecutor();
    /** L'identifiant IMDb de chaque nom, vide si la recherche n'a rien donné. Sur le fil principal seulement. */
    private static final LruCache<String, String> CONNUS = new LruCache<>(60);
    private static final LruCache<String, Long> ESSAIS = new LruCache<>(60);
    /** Ceux qui attendent la recherche en cours : l'accueil et Discord peuvent demander le même titre. */
    private static final Map<String, Set<Runnable>> ATTENTES = new HashMap<>();
    /** Les identifiants trouvés ici : leur image ne doit pas non plus rester sur le disque. */
    private static final Set<String> TROUVES = ConcurrentHashMap.newKeySet();

    static boolean trouve(String id) { return TROUVES.contains(id); }

    /** L'identifiant IMDb s'il est connu, sinon vide : la recherche part et suite est appelée si elle aboutit. */
    static String identifiant(String nom, Runnable suite) {
        String connu = CONNUS.get(nom);
        if (connu != null) return connu;
        Set<Runnable> attente = ATTENTES.get(nom);
        if (attente != null) { attente.add(suite); return ""; }
        Long essai = ESSAIS.get(nom);
        long t = System.currentTimeMillis();
        if (nom.length() < 2 || essai != null && t - essai < RESSAI) return "";
        ESSAIS.put(nom, t);
        ATTENTES.put(nom, new LinkedHashSet<>(Collections.singleton(suite)));
        FIL.execute(() -> {
            String x = null;
            try {
                String id = wikidata(nom);
                if (!existe(id)) id = cinemeta(nom);
                x = existe(id) ? id : "";
            } catch (Exception e) { Log.w("Accueil", "affiche : " + e.getClass().getSimpleName()); /* sans le titre, pour ne pas l'écrire dans le journal */ }
            String r = x;
            if (r != null && !r.isEmpty()) TROUVES.add(r);
            new Handler(Looper.getMainLooper()).post(() -> {
                Set<Runnable> l = ATTENTES.remove(nom);
                if (r != null) CONNUS.put(nom, r);
                if (r != null && !r.isEmpty()) for (Runnable s : l) s.run();
            });
        });
        return "";
    }

    /** La langue affichée, l'anglais, et le français du catalogue. */
    private static java.util.Set<String> langues() {
        java.util.Set<String> l = new java.util.LinkedHashSet<>(Mots.wikidata());
        l.add("en"); l.add("fr");
        return l;
    }

    /** Le nom exact, dans l'une de ces langues. Entre homonymes, le plus connu : celui qui a le plus de pages Wikipédia. */
    private static String wikidata(String nom) throws Exception {
        String s = nom.replace("\\", "\\\\").replace("\"", "\\\"").replaceAll("[\\r\\n]+", " ");
        StringBuilder l = new StringBuilder();
        for (String x : langues()) l.append('"').append(s).append("\"@").append(x).append(' ');
        String q = "SELECT ?imdb ?n WHERE { VALUES ?t { " + l + "} ?i rdfs:label ?t ; wdt:P345 ?imdb ; wikibase:sitelinks ?n ."
            + " FILTER(STRSTARTS(?imdb, \"tt\")) } ORDER BY DESC(?n) LIMIT 1";
        try { JSONArray b = demander(q); return b.length() == 0 ? "" : valeur(b.getJSONObject(0), "imdb"); }
        catch (java.io.IOException e) { return ""; } // Cinemeta peut encore répondre
    }

    private static JSONArray demander(String q) throws Exception { return new JSONObject(Catalogue.lire("https://query.wikidata.org/sparql", "query=" + URLEncoder.encode(q, "UTF-8"))).getJSONObject("results").getJSONArray("bindings"); }
    private static String valeur(JSONObject o, String cle) throws Exception { return o.getJSONObject(cle).getString("value"); }

    /** Cinemeta trouve « La Casa de papel » mais répond « Money Heist » : Wikidata confirme alors que c'est bien un de ses noms, aux majuscules près. */
    private static String cinemeta(String nom) throws Exception {
        List<String> ids = new ArrayList<>();
        for (String type : new String[] {"series", "movie"}) {
            JSONArray l = catalogue(type, nom);
            for (int i = 0; l != null && i < Math.min(5, l.length()); i++) {
                String id = l.getJSONObject(i).optString("id");
                if (!id.matches("tt\\d+")) continue;
                if (meme(nom, l.getJSONObject(i).optString("name"))) return id;
                ids.add(id);
            }
        }
        if (ids.isEmpty()) return "";
        JSONArray b = demander("SELECT ?imdb ?l WHERE { VALUES ?imdb { \"" + String.join("\" \"", ids) + "\" } ?i wdt:P345 ?imdb ; rdfs:label|skos:altLabel ?l . FILTER(LANG(?l) IN (\"" + String.join("\", \"", langues()) + "\")) }");
        for (String id : ids) for (int i = 0; i < b.length(); i++) if (id.equals(valeur(b.getJSONObject(i), "imdb")) && meme(nom, valeur(b.getJSONObject(i), "l"))) return id;
        return "";
    }

    /** Les séries qui portent à peu près ce nom, et aussi les films si demandé, pour que tu choisisses. suite reçoit null sans connexion. */
    static void chercher(String nom, boolean films, java.util.function.Consumer<List<Titre>> suite) {
        FIL.execute(() -> {
            List<Titre> r = new ArrayList<>();
            try {
                for (String type : films ? new String[] {"series", "movie"} : new String[] {"series"}) {
                    JSONArray l = catalogue(type, nom);
                    for (int i = 0, n = 0; l != null && i < l.length() && n < (films ? 5 : 8); i++) {
                        JSONObject o = l.getJSONObject(i);
                        if (!o.optString("id").matches("tt\\d+") || o.optString("name").isEmpty()) continue;
                        Titre t = new Titre();
                        t.id = o.getString("id"); t.nom = o.getString("name"); t.annee = o.optString("releaseInfo").replaceFirst("\\D.*$", ""); t.serie = type.equals("series");
                        r.add(t); n++;
                    }
                }
            } catch (Exception e) { Log.w("Accueil", "recherche : " + e.getClass().getSimpleName()); r = null; }
            List<Titre> f = r;
            new Handler(Looper.getMainLooper()).post(() -> suite.accept(f));
        });
    }

    private static JSONArray catalogue(String type, String nom) throws Exception {
        return new JSONObject(Catalogue.lire("https://v3-cinemeta.strem.io/catalog/" + type + "/top/search=" + URLEncoder.encode(nom, "UTF-8").replace("+", "%20") + ".json", null)).optJSONArray("metas");
    }

    static boolean meme(String a, String b) { return normal(a).equals(normal(b)) && !normal(a).isEmpty(); }
    /** Sans espaces ni ponctuation. « ½ » vaut « 1/2 ». */
    static String normal(String s) { return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", ""); }

    /** Discord montre une image cassée si l'adresse ne mène à rien : mieux vaut alors le logo. */
    private static boolean existe(String id) throws Exception {
        String a = Presence.affiche(id);
        if (a.isEmpty()) return false;
        HttpURLConnection h = (HttpURLConnection) new URL(a).openConnection();
        try { h.setRequestMethod("HEAD"); h.setConnectTimeout(12000); h.setReadTimeout(12000); return h.getResponseCode() == 200; }
        finally { h.disconnect(); }
    }
}
