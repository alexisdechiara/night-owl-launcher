package fr.alexisdechiara.accueil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Le temps regardé, soir par soir, sur les sept derniers. Prive le garde chiffré avec l'historique. */
final class Semaine {
    static final int SOIRS = 7;
    /** Une soirée finit à 5 h : avant, c'est encore celle de la veille. */
    private static final int BASCULE = 5;

    static final class Vu {
        String id, nom, plat;
        long ms;
        Vu(String id, String nom, String plat, long ms) { this.id = id; this.nom = nom; this.plat = plat; this.ms = ms; }
    }

    private final TreeMap<Long, List<Vu>> soirs = new TreeMap<>();

    static LocalDate soir(LocalDateTime t) { return t.minusHours(BASCULE).toLocalDate(); }

    void ajouter(LocalDate soir, String id, String nom, String plat, long ms) {
        List<Vu> l = soirs.computeIfAbsent(soir.toEpochDay(), k -> new ArrayList<>());
        soirs.headMap(soir.toEpochDay() - SOIRS + 1).clear();
        for (Vu v : l) if (v.id.equals(id) && v.plat.equals(plat)) { v.ms += ms; v.nom = nom; return; }
        l.add(new Vu(id, nom, plat, ms));
    }

    List<Vu> de(LocalDate soir) { return soirs.getOrDefault(soir.toEpochDay(), new ArrayList<>()); }

    void vider() { soirs.clear(); }

    void retirer(String id, String plat) { for (List<Vu> l : soirs.values()) l.removeIf(v -> v.id.equals(id) && v.plat.equals(plat)); }

    /** Le titre a changé de nom : son temps suit, et s'ajoute à celui déjà compté sous le bon nom. */
    void renommer(String id, String plat, String nouvelId, String nom) {
        for (List<Vu> l : soirs.values()) {
            Vu a = null, b = null;
            for (Vu v : l) if (v.plat.equals(plat)) { if (v.id.equals(id)) a = v; else if (v.id.equals(nouvelId)) b = v; }
            if (b != null) b.nom = nom;
            if (a == null) continue;
            if (b == null) { a.id = nouvelId; a.nom = nom; } else { b.ms += a.ms; l.remove(a); }
        }
    }

    JSONArray json() throws JSONException {
        JSONArray r = new JSONArray();
        for (java.util.Map.Entry<Long, List<Vu>> e : soirs.entrySet()) for (Vu v : e.getValue())
            r.put(new JSONObject().put("soir", e.getKey().longValue()).put("id", v.id).put("nom", v.nom).put("plat", v.plat).put("ms", v.ms));
        return r;
    }

    void lire(JSONArray a) throws JSONException {
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            ajouter(LocalDate.ofEpochDay(o.getLong("soir")), o.getString("id"), o.getString("nom"), o.getString("plat"), o.getLong("ms"));
        }
    }
}
