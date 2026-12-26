package fr.alexisdechiara.accueil;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Cherche l'icône qu'un site annonce lui-même. Certains navigateurs prennent une photo de la page à la place. */
final class IconeSite {
    private static final Pattern LIEN = Pattern.compile("<link\\b[^>]*>", Pattern.CASE_INSENSITIVE);

    private IconeSite() { }

    /** À appeler hors du fil principal. Renvoie null si rien de lisible n'est trouvé. */
    static Bitmap chercher(String adresse) {
        Bitmap mieux = null;
        int essais = 0;
        for (String u : liens(adresse)) {
            if (essais++ == 8) break;
            Bitmap b = image(u);
            if (b == null) continue;
            if (mieux == null || b.getWidth() > mieux.getWidth()) mieux = b;
            if (mieux.getWidth() >= 144) break;
        }
        return mieux;
    }

    /** Toutes les icônes assez grandes du site, la plus grande d'abord ; à défaut, la meilleure des petites. Hors du fil principal. */
    static List<Bitmap> toutes(String adresse) {
        List<Bitmap> l = new ArrayList<>();
        int essais = 0;
        for (String u : liens(adresse)) {
            if (essais++ == 8) break;
            Bitmap b = image(u);
            if (b != null) l.add(b);
        }
        l.sort((a, b) -> b.getWidth() - a.getWidth());
        if (l.size() > 1) l.subList(1, l.size()).removeIf(b -> b.getWidth() < 72);
        return l;
    }

    /** L'adresse d'une plateforme connue, ou une chaîne vide. */
    static String adresse(Plat p) {
        switch (p == null ? "" : p.cle) {
            case "netflix": return "https://www.netflix.com";
            case "disney": return "https://www.disneyplus.com";
            case "prime": return "https://www.primevideo.com";
            case "crunchyroll": return "https://www.crunchyroll.com";
            case "canal": return "https://www.canalplus.com";
            case "hbomax": return "https://www.hbomax.com";
            case "tf1": return "https://www.tf1.fr";
            case "francetv": return "https://www.france.tv";
            case "molotov": return "https://www.molotov.tv";
            case "twitch": return "https://www.twitch.tv";
            case "youtube": return "https://www.youtube.com";
            case "arte": return "https://www.arte.tv";
            case "m6": return "https://www.m6.fr";
            case "apple": return "https://tv.apple.com";
            case "paramount": return "https://www.paramountplus.com";
            case "mubi": return "https://mubi.com";
            case "pluto": return "https://pluto.tv";
            case "rakuten": return "https://www.rakuten.tv";
            case "plex": return "https://www.plex.tv";
            case "kick": return "https://kick.com";
            case "jellyfin": return "https://jellyfin.org";
            default: return "";
        }
    }

    private static List<String> liens(String adresse) {
        List<String> l = new ArrayList<>();
        try {
            URL[] arrivee = new URL[1];
            String page = new String(lire(new URL(adresse), arrivee), StandardCharsets.UTF_8);
            URL base = arrivee[0];
            List<String> petites = new ArrayList<>();
            Matcher m = LIEN.matcher(page);
            while (m.find()) {
                String rel = attribut(m.group(), "rel").toLowerCase(java.util.Locale.ROOT), h = attribut(m.group(), "href");
                if (h.isEmpty() || h.startsWith("data:")) continue;
                String u = new URL(base, h).toString();
                if (rel.contains("apple-touch-icon")) l.add(0, u);
                else if (rel.equals("manifest")) manifeste(u, l);
                else if (rel.equals("icon") || rel.equals("shortcut icon")) petites.add(u);
            }
            l.addAll(petites);
            l.add(new URL(base, "/apple-touch-icon.png").toString());
            l.add(new URL(base, "/favicon.ico").toString());
        } catch (IOException | RuntimeException e) { return new ArrayList<>(); }
        l.removeIf(u -> u.matches("(?i).*\\.svg(\\?.*)?"));
        return new ArrayList<>(new LinkedHashSet<>(l));
    }

    /** Null si l'image est illisible, trop petite ou loin d'être carrée. */
    private static Bitmap image(String u) {
        try {
            byte[] o = lire(new URL(u), null);
            BitmapFactory.Options t = new BitmapFactory.Options();
            t.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(o, 0, o.length, t);
            if (t.outWidth < 16 || t.outWidth > 2048 || t.outHeight > 2048) return null;
            Bitmap b = BitmapFactory.decodeByteArray(o, 0, o.length);
            return b == null || Math.max(b.getWidth(), b.getHeight()) > 1.5 * Math.min(b.getWidth(), b.getHeight()) ? null : b;
        } catch (IOException | RuntimeException e) { return null; }
    }

    private static void manifeste(String u, List<String> l) {
        try {
            JSONArray a = new JSONObject(new String(lire(new URL(u), null), StandardCharsets.UTF_8)).getJSONArray("icons");
            String mieux = null; int taille = 0;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Matcher m = Pattern.compile("(\\d+)x").matcher(o.optString("sizes"));
                int t = m.find() ? Integer.parseInt(m.group(1)) : 1;
                if (o.optString("purpose").contains("monochrome") || t <= taille || t > 1024) continue;
                taille = t; mieux = o.optString("src");
            }
            if (mieux != null) l.add(new URL(new URL(u), mieux).toString());
        } catch (IOException | JSONException | RuntimeException e) { /* les autres liens suffiront */ }
    }

    private static String attribut(String balise, String nom) {
        Matcher m = Pattern.compile("\\b" + nom + "\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", Pattern.CASE_INSENSITIVE).matcher(balise);
        if (!m.find()) return "";
        return (m.group(2) != null ? m.group(2) : m.group(3) != null ? m.group(3) : m.group(4)).replace("&amp;", "&").trim();
    }

    private static byte[] lire(URL u, URL[] arrivee) throws IOException {
        if (!u.getProtocol().equals("https")) throw new IOException("adresse non sécurisée");
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        try {
            h.setConnectTimeout(6000); h.setReadTimeout(8000);
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) NightOwlLauncher/2.0");
            if (h.getResponseCode() != 200) throw new IOException("code " + h.getResponseCode());
            if (arrivee != null) arrivee[0] = h.getURL();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] t = new byte[16384];
            try (InputStream i = h.getInputStream()) { for (int n; o.size() < 2_000_000 && (n = i.read(t)) > 0; ) o.write(t, 0, n); }
            return o.toByteArray();
        } finally { h.disconnect(); }
    }
}
