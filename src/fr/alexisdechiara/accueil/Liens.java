package fr.alexisdechiara.accueil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * L'adresse exacte d'un titre dans l'appli de sa plateforme, donnée par JustWatch.
 * Ce service n'est pas documenté : s'il change ou se ferme, il reste les liens de Wikidata, puis la recherche.
 */
final class Liens {
    private static final String SERVICE = "https://apis.justwatch.com/graphql";
    private static final String CHAMPS = "edges { node { content(country: FR, language: \"fr\") { title originalTitle externalIds { imdbId } }"
        + " offers(country: FR, platform: ANDROID, filter: { packages: $p }) { standardWebURL deeplinkURL(platform: ANDROID) } } } } }";
    /** Un épisode précis : pour une série, sa fiche vaut mieux, car elle propose de reprendre où tu en étais. */
    private static final Pattern EPISODE = Pattern.compile(".*/(watch|play|episode|episodes|video|videos)([/?].*|$)");

    /** lecture démarre le film ou un épisode, page montre la fiche. Vides si inconnues. */
    static final class Lien {
        final String lecture, page;
        Lien(String lecture, String page) { this.lecture = lecture; this.page = page; }
    }

    /** Les liens des titres les plus vus d'une plateforme, par identifiant IMDb. */
    static Map<String, Lien> tendances(Plat p, boolean serie) throws IOException, JSONException {
        JSONArray l = demander("query($p: [String!]!, $t: [ObjectType!]!) { popularTitles(country: FR, first: 40, sortBy: TRENDING, filter: { packages: $p, objectTypes: $t }) { " + CHAMPS,
            variables(p).put("t", new JSONArray().put(serie ? "SHOW" : "MOVIE")));
        Map<String, Lien> r = new HashMap<>();
        for (int i = 0; i < l.length(); i++) {
            JSONObject n = l.getJSONObject(i).getJSONObject("node");
            Lien x = lien(n, serie);
            String id = imdb(n);
            if (x != null && !id.isEmpty()) r.put(id, x);
        }
        return r;
    }

    /** Un seul titre, cherché par son nom. null s'il n'est pas trouvé sur cette plateforme. */
    static Lien chercher(Plat p, Titre t) throws IOException, JSONException {
        List<String> noms = new ArrayList<>();
        for (String s : new String[] {t.titre(), t.nom}) if (!s.isEmpty() && !noms.contains(s)) noms.add(s);
        for (String nom : noms) {
            JSONArray l = demander("query($p: [String!]!, $q: String!) { popularTitles(country: FR, first: 8, filter: { searchQuery: $q }) { " + CHAMPS, variables(p).put("q", nom));
            Lien x = choisir(l, t, nom);
            if (x != null) return x;
        }
        return null;
    }

    /** Le même identifiant IMDb. Un titre qui n'en a pas doit porter exactement ce nom. */
    static Lien choisir(JSONArray l, Titre t, String nom) throws JSONException {
        boolean connu = t.id.matches("tt\\d+");
        for (int i = 0; i < l.length(); i++) {
            JSONObject n = l.getJSONObject(i).getJSONObject("node"), c = n.getJSONObject("content");
            if (connu ? !t.id.equals(imdb(n)) : !Affiches.meme(nom, c.optString("title")) && !Affiches.meme(nom, c.optString("originalTitle"))) continue;
            Lien x = lien(n, t.serie);
            if (x != null) return x;
        }
        return null;
    }

    /** Les adresses à essayer, la meilleure d'abord. wikidata est vide si elle ne connaît pas le titre. */
    static List<String> ordre(Titre t, String wikidata) {
        List<String> l = new ArrayList<>();
        // Un film démarre tout de suite. Une série s'ouvre sur sa fiche, et sur un épisode seulement faute de mieux.
        String[] s = t.serie ? new String[] {episode(t.page) ? "" : t.page, wikidata, t.page, t.lecture} : new String[] {t.lecture, t.page, wikidata};
        for (String x : s) if (!x.isEmpty() && !l.contains(x)) l.add(x);
        return l;
    }

    static boolean episode(String adresse) { return EPISODE.matcher(adresse).matches(); }

    private static JSONObject variables(Plat p) throws JSONException { return new JSONObject().put("p", new JSONArray().put(p.catalogue)); }

    private static JSONArray demander(String requete, JSONObject variables) throws IOException, JSONException {
        String r = Catalogue.lire(SERVICE, new JSONObject().put("query", requete).put("variables", variables).toString(), "application/json", "application/json");
        return new JSONObject(r).getJSONObject("data").getJSONObject("popularTitles").getJSONArray("edges");
    }

    private static String imdb(JSONObject n) {
        JSONObject c = n.optJSONObject("content"), e = c == null ? null : c.optJSONObject("externalIds");
        return e == null || e.isNull("imdbId") ? "" : e.optString("imdbId");
    }

    private static Lien lien(JSONObject n, boolean serie) {
        JSONArray o = n.optJSONArray("offers");
        Lien r = null;
        for (int i = 0; o != null && i < o.length(); i++) {
            Lien x = new Lien(adresse(o.optJSONObject(i), "deeplinkURL"), adresse(o.optJSONObject(i), "standardWebURL"));
            if (x.lecture.isEmpty() && x.page.isEmpty()) continue;
            if (r == null) r = x;
            // Les saisons d'une même série n'ont pas toutes le même genre de lien.
            if (!serie || !x.page.isEmpty() && !episode(x.page)) return x;
        }
        return r;
    }

    private static String adresse(JSONObject o, String cle) {
        String s = o == null || o.isNull(cle) ? "" : o.optString(cle);
        return s.startsWith("https://") ? s : "";
    }
}
