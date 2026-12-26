package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Images des titres, gardées en mémoire puis sur le disque. */
final class Img {
    private static final ExecutorService FILS = Executors.newFixedThreadPool(3);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>(40 << 20) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    /** Images qui n'existent pas : inutile de les redemander à chaque affichage. */
    private static final java.util.Set<String> ABSENTS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static void charger(ImageView v, String id, boolean grande) { charger(v, id, grande, false); }

    static void charger(ImageView v, String id, boolean grande, boolean affiche) {
        if (Series.inconnue(id)) { charger(v, id, null, null); return; }
        if (!id.matches("tt\\d+")) { v.setTag(null); v.setImageDrawable(null); return; }
        charger(v, (affiche ? "poster/medium/" : grande ? "medium/" : "small/") + id, grande ? MEM.get("small/" + id) : null, null);
    }

    /** La grande image, puis suite reçoit ce qui est affiché. */
    static void grande(ImageView v, String id, java.util.function.Consumer<Bitmap> suite) {
        if (Series.inconnue(id)) { charger(v, id, null, suite); return; }
        if (!id.matches("tt\\d+")) { v.setTag(null); v.setImageDrawable(null); return; }
        charger(v, "medium/" + id, MEM.get("small/" + id), suite);
    }

    private static final String PHOTOS = "https://cdn.discordapp.com/";

    /** La photo d'un ami Discord, gardée en mémoire seulement. */
    static void photo(ImageView v, String adresse) {
        if (!adresse.startsWith(PHOTOS)) { v.setTag(null); v.setImageDrawable(null); return; }
        charger(v, adresse.contains("?") ? adresse : adresse + "?size=128", null, null);
    }

    private static Bitmap telecharger(String adresse) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(adresse).openConnection();
            try {
                h.setConnectTimeout(12000); h.setReadTimeout(30000);
                if (h.getResponseCode() != 200) { if (h.getResponseCode() == 404) ABSENTS.add(adresse); return null; }
                byte[] o = Catalogue.octets(h.getInputStream());
                return BitmapFactory.decodeByteArray(o, 0, o.length); // en couleurs pleines : une photo peut être transparente
            } finally { h.disconnect(); }
        } catch (IOException e) { Log.w("Accueil", "photo Discord : " + e.getClass().getSimpleName()); return null; }
    }

    private static void charger(ImageView v, String cle, Bitmap attente, java.util.function.Consumer<Bitmap> suite) {
        v.setTag(cle);
        // Un fondu interrompu laissait l'image suivante à moitié transparente.
        v.animate().cancel(); v.setAlpha(1f);
        Bitmap b = MEM.get(cle);
        if (b != null) { v.setImageBitmap(b); if (suite != null) suite.accept(b); return; }
        v.setImageBitmap(attente);
        Context c = v.getContext().getApplicationContext();
        FILS.execute(() -> {
            if (!cle.equals(v.getTag())) return;
            if (ABSENTS.contains(cle)) return;
            Bitmap r = obtenir(c, cle);
            if (r == null) return;
            MEM.put(cle, r);
            UI.post(() -> {
                if (!cle.equals(v.getTag())) return;
                boolean fondu = v.getDrawable() == null;
                v.setImageBitmap(r);
                if (fondu) { v.setAlpha(0f); v.animate().alpha(1f).setDuration(200); }
                if (suite != null) suite.accept(r);
            });
        });
    }

    private static Bitmap obtenir(Context c, String cle) {
        if (cle.startsWith(PHOTOS)) return telecharger(cle);
        if (Series.inconnue(cle)) try {
            byte[] o = Series.image(c.getFilesDir(), cle);
            return o == null ? null : BitmapFactory.decodeByteArray(o, 0, o.length, options());
        } catch (IOException e) { return null; }
        File d = new File(c.getCacheDir(), "img"), f = new File(d, cle.replace('/', '-'));
        boolean discret = Affiches.trouve(cle.substring(cle.lastIndexOf('/') + 1));
        try {
            if (!f.exists()) {
                d.mkdirs();
                HttpURLConnection h = (HttpURLConnection) new URL("https://images.metahub.space/" + (cle.startsWith("poster/") ? "" : "background/") + cle + "/img").openConnection();
                try {
                    h.setConnectTimeout(12000); h.setReadTimeout(30000);
                    if (h.getResponseCode() != 200) { if (h.getResponseCode() == 404) ABSENTS.add(cle); return null; }
                    // Titre regardé hors des tendances : en mémoire seulement, le nom du fichier dirait lequel.
                    if (discret) { byte[] o = Catalogue.octets(h.getInputStream()); return BitmapFactory.decodeByteArray(o, 0, o.length, options()); }
                    File p = File.createTempFile("tmp", null, d);
                    try (InputStream i = h.getInputStream(); FileOutputStream o = new FileOutputStream(p)) { o.write(Catalogue.octets(i)); }
                    if (!p.renameTo(f)) p.delete();
                } finally { h.disconnect(); }
                menage(d);
            } else f.setLastModified(System.currentTimeMillis());
            Bitmap b = BitmapFactory.decodeFile(f.getPath(), options());
            if (b == null) f.delete(); // image abîmée : on la redemandera
            return b;
        } catch (IOException e) { Log.w("Accueil", "image" + (discret ? "" : " " + cle) + " : " + (discret ? e.getClass().getSimpleName() : e.getMessage())); return null; }
    }

    private static BitmapFactory.Options options() {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        return o;
    }

    private static synchronized void menage(File d) {
        File[] l = d.listFiles();
        if (l == null) return;
        long n = 0;
        for (File f : l) n += f.length();
        if (n < 150L << 20) return;
        Arrays.sort(l, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (int i = 0; i < l.length && n > 100L << 20; i++) { n -= l[i].length(); l[i].delete(); }
    }
}
