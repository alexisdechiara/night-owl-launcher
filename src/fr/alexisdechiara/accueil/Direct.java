package fr.alexisdechiara.accueil;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Qui est en direct sur Twitch, d'après l'image publique du direct : elle n'existe que pendant celui-ci. Ni compte ni clé. */
final class Direct {
    private static final long DELAI = 2 * 60_000L;
    private static final ExecutorService FILS = Executors.newFixedThreadPool(4);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final Map<String, Boolean> ETATS = new ConcurrentHashMap<>();
    private static final Map<String, Bitmap> IMAGES = new ConcurrentHashMap<>();
    /** Sur le fil principal seulement. */
    private static final Map<String, WeakReference<ImageView>> VUES = new HashMap<>();
    private static long dernier;

    static boolean enDirect(String c) { return Boolean.TRUE.equals(ETATS.get(c)); }
    static boolean connue(String c) { return ETATS.containsKey(c); }
    static void oublierDelai() { dernier = 0; }

    /** La dernière image du direct, ou null. Pour l'afficher ailleurs que dans la rangée, qui garde sa vue. */
    static Bitmap vignette(String c) { return IMAGES.get(c); }

    static void montrer(String c, ImageView v) { VUES.put(c, new WeakReference<>(v)); v.setImageBitmap(IMAGES.get(c)); }

    /** suite n'est appelée que si une chaîne a commencé ou fini son direct. */
    static void actualiser(List<String> chaines, Runnable suite) {
        long t = System.currentTimeMillis();
        if (chaines.isEmpty() || t - dernier < DELAI) return;
        dernier = t;
        AtomicInteger reste = new AtomicInteger(chaines.size()), changees = new AtomicInteger();
        for (String c : chaines) FILS.execute(() -> {
            try {
                Bitmap b = image(c, t);
                if (b == null) IMAGES.remove(c); else IMAGES.put(c, b);
                Boolean avant = ETATS.put(c, b != null);
                if (avant == null || avant != (b != null)) changees.incrementAndGet();
                else if (b != null) UI.post(() -> { WeakReference<ImageView> r = VUES.get(c); ImageView v = r == null ? null : r.get(); if (v != null) v.setImageBitmap(b); });
            } catch (IOException e) { Log.w("Accueil", "direct : " + e.getMessage()); }
            if (reste.decrementAndGet() == 0 && changees.get() > 0) UI.post(suite);
        });
    }

    /** L'image du direct, ou null si la chaîne est hors ligne : Twitch renvoie alors vers une image d'attente. */
    private static Bitmap image(String c, long t) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL("https://static-cdn.jtvnw.net/previews-ttv/live_user_" + c + "-496x280.jpg?t=" + t / DELAI).openConnection();
        try {
            h.setConnectTimeout(10000); h.setReadTimeout(15000); h.setInstanceFollowRedirects(false);
            int code = h.getResponseCode();
            if (code / 100 == 3 || code == 404) return null;
            if (code != 200) throw new IOException("code " + code);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            byte[] d;
            try (InputStream i = h.getInputStream()) { d = Catalogue.octets(i); }
            Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length, o);
            if (b == null) throw new IOException("image illisible");
            return b;
        } finally { h.disconnect(); }
    }
}
