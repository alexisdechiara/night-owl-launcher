package fr.alexisdechiara.accueil;

import org.json.JSONArray;
import org.json.JSONObject;

/** Un film ou une série affiché dans l'accueil. */
final class Titre {
    /** nomFr : le nom dans la langue affichée, quelle qu'elle soit. Il garde ce nom dans les fichiers déjà enregistrés. */
    String id = "", nom = "", nomFr = "", plat = "", annee = "", desc = "", lien = "", episode = "";
    /** L'épisode tel que la plateforme l'a donné, avant toute correction. */
    String brut = "";
    /** Les adresses de la lecture et de la fiche dans la plateforme (voir Liens), et quand elles ont été trouvées. Vides si inconnues. */
    String lecture = "", page = "";
    long lie;
    boolean serie;
    int minutes;
    double note;
    String[] genres = new String[0];
    /** Dernière lecture, puis où elle en était et la durée, en millisecondes. 0 si la plateforme ne le dit pas. */
    long vu, position, duree;

    String titre() { return Series.inconnue(this) ? Mots.de(R.string.serie_a_nommer) : nomFr.isEmpty() ? nom : nomFr; }

    boolean direct() { return !lien.isEmpty() || !lecture.isEmpty() || !page.isEmpty(); }

    /** Une adresse peut changer : elle est redemandée au bout d'un mois. */
    boolean aLier() { return lecture.isEmpty() && page.isEmpty() || System.currentTimeMillis() - lie > 30 * 86_400_000L; }

    void lier(String lecture, String page, long quand) { this.lecture = lecture; this.page = page; lie = quand; }

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            JSONArray g = new JSONArray();
            for (String s : genres) g.put(s);
            o.put("id", id).put("nom", nom).put("nomFr", nomFr).put("plat", plat).put("annee", annee)
                .put("desc", desc).put("lien", lien).put("episode", episode).put("serie", serie)
                .put("minutes", minutes).put("note", note).put("genres", g).put("vu", vu);
            if (!brut.isEmpty()) o.put("brut", brut);
            if (lie > 0) o.put("lecture", lecture).put("page", page).put("lie", lie);
            if (position > 0) o.put("position", position).put("duree", duree);
        } catch (org.json.JSONException e) { throw new IllegalStateException(e); }
        return o;
    }

    static Titre de(JSONObject o) {
        Titre t = new Titre();
        t.id = o.optString("id"); t.nom = o.optString("nom"); t.nomFr = o.optString("nomFr");
        t.plat = o.optString("plat"); t.annee = o.optString("annee"); t.desc = o.optString("desc");
        t.lien = o.optString("lien"); t.episode = o.optString("episode"); t.serie = o.optBoolean("serie");
        t.minutes = o.optInt("minutes"); t.note = o.optDouble("note", 0); t.vu = o.optLong("vu");
        t.brut = o.optString("brut"); t.position = o.optLong("position"); t.duree = o.optLong("duree");
        t.lier(o.optString("lecture"), o.optString("page"), o.optLong("lie"));
        JSONArray g = o.optJSONArray("genres");
        t.genres = new String[g == null ? 0 : g.length()];
        for (int i = 0; i < t.genres.length; i++) t.genres[i] = g.optString(i);
        return t;
    }
}
