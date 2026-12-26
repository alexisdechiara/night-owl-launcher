package fr.alexisdechiara.accueil;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.util.SparseIntArray;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Netflix donne « S3 : E27 - Titre de l'épisode » et une image, mais jamais le nom de la série. On le demande une fois,
 * puis l'image sert à la reconnaître. Le nom choisi et l'image restent chiffrés (voir Prive).
 */
final class Series {
    private static final Pattern EPISODE = Pattern.compile("S\\d+\\s*:?\\s*[EÉ]\\d+\\b.*", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    /** Sur 64 points comparés, l'écart encore accepté : la même image peut être compressée autrement. */
    private static final int ECART = 4;
    private static final ExecutorService FIL = Executors.newSingleThreadExecutor();

    static boolean episode(String s) { return EPISODE.matcher(s).matches(); }

    /** Vrai si seul l'épisode est transmis : son titre est répété après le numéro. Disney+ donne au contraire la série comme titre. */
    static boolean sansNom(String titre, String s) { return episode(s) && Affiches.normal(s).endsWith(Affiches.normal(titre)); }

    /** « S3 : E27 », sans le titre qui suit. */
    static String numero(String s) { return s.replaceFirst("\\s+[-–—]\\s.*$", ""); }

    private static final Pattern NUMERO = Pattern.compile("(S(\\d+)\\s*:?\\s*[EÉ])(\\d+)(.*)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern PARTIES = Pattern.compile("(?:S\\.?\\s*(\\d{1,4})\\s*:?\\s*)?[EÉ]p?\\.?\\s*(\\d{1,6})\\b(?:\\s*[-–—:])?\\s*(.*)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);

    /** Un épisode découpé. saison vaut 0 si elle n'est pas dite, numero vaut 0 si le texte n'est qu'un titre. */
    static final class Episode {
        final int saison, numero; final String titre;
        Episode(int saison, int numero, String titre) { this.saison = saison; this.numero = numero; this.titre = titre.trim(); }
        static Episode de(String s) {
            Matcher m = PARTIES.matcher(s.trim());
            return m.matches() ? new Episode(m.group(1) == null ? 0 : Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), m.group(3)) : new Episode(0, 0, s);
        }
        boolean memeNumero(Episode e) { return saison == e.saison && numero == e.numero; }
        @Override public String toString() {
            String n = numero == 0 ? "" : (saison == 0 ? "" : "S" + saison + " : ") + "E" + numero;
            return n.isEmpty() ? titre : titre.isEmpty() ? n : n + " - " + titre;
        }
    }

    /** Le nombre d'épisodes par saison de chaque série, vide si le catalogue ne le dit pas. Sur le fil principal seulement. */
    private static final LruCache<String, SparseIntArray> SAISONS = new LruCache<>(30);
    private static final Map<String, Long> ESSAIS = new HashMap<>();

    /** Netflix compte parfois depuis le début de la série : « S3 : E27 » est alors le troisième de la saison 3. Corrigé dès que les saisons sont connues, puis suite est appelée. */
    static String corriger(Titre t, String episode, Runnable suite) {
        if (!t.id.matches("tt\\d+") || !episode(episode)) return episode;
        SparseIntArray s = SAISONS.get(t.id);
        if (s != null) return corriger(s, episode);
        long m = System.currentTimeMillis();
        Long essai = ESSAIS.get(t.id);
        if (essai != null && m - essai < 10 * 60_000L) return episode;
        ESSAIS.put(t.id, m);
        FIL.execute(() -> {
            try {
                SparseIntArray n = saisons(t.id);
                new Handler(Looper.getMainLooper()).post(() -> { SAISONS.put(t.id, n); suite.run(); });
            } catch (Exception e) { Log.w("Accueil", "saisons : " + e.getClass().getSimpleName()); }
        });
        return episode;
    }

    private static SparseIntArray saisons(String id) throws Exception {
        JSONArray v = new JSONObject(Catalogue.lire("https://v3-cinemeta.strem.io/meta/series/" + id + ".json", null)).getJSONObject("meta").optJSONArray("videos");
        SparseIntArray n = new SparseIntArray();
        for (int i = 0; v != null && i < v.length(); i++) {
            JSONObject o = v.getJSONObject(i);
            int a = o.optInt("season"), e = o.optInt("episode", o.optInt("number"));
            if (a > 0) n.put(a, Math.max(n.get(a), e));
        }
        return n;
    }

    /** Vrai si cet épisode existe dans ces saisons, compté par saison ou depuis le début. */
    static boolean contient(SparseIntArray saisons, String episode) {
        Matcher m = NUMERO.matcher(episode);
        if (!m.matches() || m.group(2).length() > 4 || m.group(3).length() > 6) return false;
        return Integer.parseInt(m.group(3)) <= saisons.get(Integer.parseInt(m.group(2))) || !corriger(saisons, episode).equals(episode);
    }

    private static final Set<String> EN_COURS = new HashSet<>();

    /** Nomme une série dont le nom a été lu à l'écran. Entre homonymes, celle dont les saisons contiennent l'épisode en cours. Sur le fil principal. */
    static void nommer(Prive prive, Titre inconnue, String nom, String episode, Runnable suite) {
        if (!EN_COURS.add(inconnue.id)) return;
        Affiches.chercher(nom, false, l -> {
            // Sans connexion, la série attend la prochaine lecture.
            if (l == null) { EN_COURS.remove(inconnue.id); return; }
            l.removeIf(x -> !Affiches.meme(x.nom, nom));
            FIL.execute(() -> {
                Titre bonne = null;
                if (l.size() == 1) bonne = l.get(0);
                else for (Titre x : l) try { if (contient(saisons(x.id), episode)) { bonne = x; break; } } catch (Exception e) { Log.w("Accueil", "saisons : " + e.getClass().getSimpleName()); }
                Titre t = bonne == null ? new Titre() : bonne;
                if (bonne == null) { t.nom = nom; t.id = "local:" + inconnue.plat + ":" + Affiches.normal(nom); }
                t.plat = inconnue.plat; t.serie = true;
                new Handler(Looper.getMainLooper()).post(() -> {
                    EN_COURS.remove(inconnue.id);
                    if (prive.mode()) return;
                    prive.nommer(inconnue, t);
                    suite.run();
                });
            });
        });
    }

    /** Un numéro qui existe déjà dans la saison est gardé : toutes les séries ne sont pas comptées ainsi. */
    static String corriger(SparseIntArray saisons, String episode) {
        Matcher m = NUMERO.matcher(episode);
        if (!m.matches() || m.group(2).length() > 4 || m.group(3).length() > 6) return episode;
        int s = Integer.parseInt(m.group(2)), e = Integer.parseInt(m.group(3)), dans = saisons.get(s);
        if (dans == 0 || e <= dans) return episode;
        for (int i = 1; i < s; i++) { if (saisons.get(i) == 0) return episode; e -= saisons.get(i); }
        return e >= 1 && e <= dans ? m.group(1) + e + m.group(4) : episode;
    }

    static boolean inconnue(Titre t) { return inconnue(t.id); }
    static boolean inconnue(String id) { return id.startsWith("local:") && id.contains(":img-"); }

    static Titre nouvelle(Plat p, String empreinte) {
        Titre t = new Titre();
        t.plat = p.cle; t.nom = "Série à nommer"; t.serie = true; t.id = "local:" + p.cle + ":img-" + empreinte;
        return t;
    }

    static String empreinteDe(String id) { return id.substring(id.indexOf(":img-") + 5); }

    /** Compare chaque point à son voisin de droite, sur une image réduite à 9 × 8. */
    static String empreinte(Bitmap b) {
        if (b == null || b.getWidth() < 9 || b.getHeight() < 8) return "";
        Bitmap c = b.copy(Bitmap.Config.ARGB_8888, false);
        if (c == null) return "";
        // Moyenne par case, plutôt que quelques points pris au hasard dans une grande image.
        int l = c.getWidth(), h = c.getHeight();
        int[] pixels = new int[l * h];
        c.getPixels(pixels, 0, l, 0, 0, l, h);
        long[] somme = new long[72], nombre = new long[72];
        for (int y = 0; y < h; y++) for (int x = 0; x < l; x++) {
            int v = pixels[y * l + x], k = y * 8 / h * 9 + x * 9 / l;
            somme[k] += 299 * (v >> 16 & 255) + 587 * (v >> 8 & 255) + 114 * (v & 255); nombre[k]++;
        }
        long r = 0;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) r = r << 1 | (somme[y * 9 + x] / nombre[y * 9 + x] > somme[y * 9 + x + 1] / nombre[y * 9 + x + 1] ? 1 : 0);
        return String.format(java.util.Locale.ROOT, "%016x", r);
    }

    static boolean proches(String a, String b) {
        try { return Long.bitCount(Long.parseUnsignedLong(a, 16) ^ Long.parseUnsignedLong(b, 16)) <= ECART; } catch (NumberFormatException e) { return false; }
    }

    // ---- Les images des séries sans nom, une par fichier chiffré

    private static File dossier(File base) { return new File(base, "vignettes"); }

    static void garder(File base, String id, Bitmap b) {
        File f = new File(dossier(base), empreinteDe(id));
        if (b == null || f.exists()) return;
        FIL.execute(() -> {
            try {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                b.copy(Bitmap.Config.ARGB_8888, false).compress(Bitmap.CompressFormat.JPEG, 88, o);
                byte[] d = Prive.chiffrer(o.toByteArray());
                dossier(base).mkdirs();
                File p = File.createTempFile("tmp", null, dossier(base));
                try (FileOutputStream s = new FileOutputStream(p)) { s.write(d); }
                if (!p.renameTo(f)) p.delete();
            } catch (Exception e) { Log.w("Accueil", "vignette non enregistrée : " + e.getClass().getSimpleName()); }
        });
    }

    static byte[] image(File base, String id) throws IOException {
        File f = new File(dossier(base), empreinteDe(id));
        if (!f.exists()) return null;
        try { return Prive.dechiffrer(Files.readAllBytes(f.toPath())); }
        catch (IOException e) { throw e; }
        catch (Exception e) { f.delete(); return null; } // clé perdue : l'image reviendra à la prochaine lecture
    }

    /** Ne garde que les images encore affichées quelque part. */
    static void menage(File base, Collection<String> ids) {
        Set<String> utiles = new HashSet<>();
        for (String id : ids) if (inconnue(id)) utiles.add(empreinteDe(id));
        FIL.execute(() -> {
            File[] l = dossier(base).listFiles();
            if (l != null) for (File f : l) if (!utiles.contains(f.getName())) f.delete();
        });
    }
}
