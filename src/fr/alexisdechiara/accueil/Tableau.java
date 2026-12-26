package fr.alexisdechiara.accueil;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Log;
import android.view.View;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Une illustration vivante. Le fond et ses calques existent de jour, parfois au couchant, et de nuit : la hauteur du soleil
 * choisit la version et fond l'une dans l'autre. Chaque calque suit le mouvement écrit dans assets/scenes (voir illustrations/scenes.py).
 */
final class Tableau extends View {
    private static final float L = 2560, H = 880, TOUR = (float) (2 * Math.PI);
    private static final ExecutorService FIL = Executors.newSingleThreadExecutor();
    private static final int[] CONFETTIS = {0xFFFF5C7C, 0xFF4FC3FF, 0xFFFFD23F, 0xFF7CF29A, 0xFFB58BFF, 0xFFFFFFFF};

    /** Un calque découpé, ou un effet calculé quand image est nulle. */
    private static final class Piece { Bitmap image; float x, y, px, py; String genre; float[] n; int couleur; boolean confetti; }
    private static final class Version { Bitmap fond; final List<Piece> pieces = new ArrayList<>(); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect vu = new Rect();
    private final SharedPreferences r;
    /** Du jour à la nuit. Une scène n'a pas forcément les trois. */
    private final Version[] versions = new Version[3];
    private final boolean[] demandees = new boolean[3];
    private final int[] fonds = new int[3];
    private String nom = "";
    private float nuit;
    private long nuitLe, apparu;
    /** Prévenu quand une version est prête, avec son décor. */
    java.util.function.Consumer<Bitmap> pret;

    Tableau(Context c, SharedPreferences reglages) { super(c); r = reglages; }

    static int fond(Context c, String nom, char moment) { return c.getResources().getIdentifier(nom + "_" + moment, "drawable", c.getPackageName()); }

    /** L'image fixe qui convient au moment, pour les vignettes. */
    static int vignette(Context c, SharedPreferences r, String nom) {
        float n = nuit(r);
        int s = n > .25f && n < .75f ? fond(c, nom, 's') : 0, f = s != 0 ? s : fond(c, nom, n < .5f ? 'j' : 'n');
        return f != 0 ? f : fond(c, nom, 'n');
    }

    void montrer(String n) {
        setVisibility(VISIBLE);
        nuitLe = 0;
        if (!n.equals(nom)) {
            vider();
            nom = n;
            for (int i = 0; i < 3; i++) fonds[i] = fond(getContext(), n, "jsn".charAt(i));
        }
        invalidate();
    }

    void cacher() { setVisibility(GONE); vider(); }

    private void vider() { nom = ""; apparu = 0; for (int i = 0; i < 3; i++) { versions[i] = null; demandees[i] = false; } }

    /** 0 en plein jour, 1 en pleine nuit, d'après la hauteur du soleil dans la ville choisie. */
    static float nuit(SharedPreferences r) {
        String m = r.getString("fondMoment", "");
        if (!m.isEmpty()) return m.equals("nuit") ? 1 : 0;
        double lat = 48.86, lon = 2.35;
        try { lat = Double.parseDouble(r.getString("ville.lat", "48.86")); lon = Double.parseDouble(r.getString("ville.lon", "2.35")); } catch (NumberFormatException e) { /* on garde Paris */ }
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        double j = c.get(java.util.Calendar.DAY_OF_YEAR), h = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60.0;
        double b = Math.toRadians(360 / 365.0 * (j - 81)), temps = (9.87 * Math.sin(2 * b) - 7.53 * Math.cos(b) - 1.5 * Math.sin(b)) / 60;
        double d = Math.toRadians(23.44) * Math.sin(b), a = Math.toRadians(15 * (h + lon / 15 + temps - 12)), f = Math.toRadians(lat);
        double haut = Math.toDegrees(Math.asin(Math.sin(f) * Math.sin(d) + Math.cos(f) * Math.cos(d) * Math.cos(a)));
        return (float) Math.max(0, Math.min(1, (5 - haut) / 12));
    }

    // ---- Chargement

    private Version version(int i) {
        if (versions[i] == null && !demandees[i]) {
            demandees[i] = true;
            String n = nom;
            int f = fonds[i];
            FIL.execute(() -> {
                Version v = lire(n + "_" + "jsn".charAt(i), f);
                post(() -> { if (n.equals(nom)) { versions[i] = v; if (apparu == 0) { apparu = System.currentTimeMillis(); if (pret != null) pret.accept(v.fond); } invalidate(); } });
            });
        }
        return versions[i];
    }

    private Version lire(String f, int fond) {
        Version v = new Version();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        v.fond = BitmapFactory.decodeResource(getResources(), fond, o);
        try (BufferedReader b = new BufferedReader(new InputStreamReader(getContext().getAssets().open(f + ".txt")))) {
            for (String l; (l = b.readLine()) != null; ) {
                String[] s = l.split(";", -1);
                Piece q = new Piece();
                int d;
                if (s[0].equals("S")) {
                    try (InputStream i = getContext().getAssets().open(f + "_" + s[1] + ".png")) { q.image = BitmapFactory.decodeStream(i); }
                    if (q.image == null) continue;
                    q.x = Float.parseFloat(s[2]); q.y = Float.parseFloat(s[3]);
                    q.px = s[4].isEmpty() ? q.x + q.image.getWidth() / 2f : Float.parseFloat(s[4]);
                    q.py = s[5].isEmpty() ? q.y + q.image.getHeight() / 2f : Float.parseFloat(s[5]);
                    q.genre = s[6]; d = 7;
                } else if (s[0].equals("E")) { q.genre = s[1]; d = 2; } else continue;
                float[] n = new float[8];
                int k = 0;
                for (int i = d; i < s.length; i++) {
                    if (s[i].startsWith("#")) q.couleur = Color.parseColor(s[i]);
                    else if (s[i].equals("confetti")) q.confetti = true;
                    else if (k < 8) n[k++] = Float.parseFloat(s[i]);
                }
                q.n = n;
                v.pieces.add(q);
            }
        } catch (IOException | RuntimeException e) { Log.w("Accueil", "scène " + f, e); }
        return v;
    }

    // ---- Dessin

    @Override protected void onDraw(Canvas k) {
        if (nom.isEmpty()) return;
        long la = System.currentTimeMillis();
        if (la - nuitLe > 20_000) { nuitLe = la; nuit = nuit(r); }
        int a, b; float mix;
        if (fonds[0] == 0) { a = b = 2; mix = 0; }
        else if (fonds[1] == 0) { a = 0; b = 2; mix = nuit; }
        else if (nuit < .5f) { a = 0; b = 1; mix = nuit * 2; }
        else { a = 1; b = 2; mix = nuit * 2 - 1; }
        if (mix > .99f) { a = b; mix = 0; }
        Version va = version(a), vb = mix > .01f ? version(b) : null;
        for (int i = 0; i < 3; i++) if (i != a && i != b) { versions[i] = null; demandees[i] = false; }
        if (va == null) return;
        boolean anime = r.getBoolean("fondAnime", true) && ValueAnimator.areAnimatorsEnabled();
        double t = anime ? (la % 86_400_000L) / 1000.0 : 40;
        float e = Math.max(getWidth() / L, getHeight() / H);
        k.save();
        // Le sujet est à droite : c'est ce côté qui reste visible quand la place manque.
        k.translate(getWidth() - L * e, (getHeight() - H * e) * .8f);
        k.scale(e, e);
        dessiner(k, va, t);
        if (vb != null) {
            k.saveLayerAlpha(0, 0, L, H, (int) (255 * mix));
            dessiner(k, vb, t);
            k.restore();
            // La lumière rasante de l'aube et du soir.
            if (fonds[1] == 0) k.drawColor(Color.argb((int) (150 * mix * (1 - mix)), 255, 138, 74));
        }
        k.restore();
        long age = la - apparu;
        if (age < 350 && anime) { k.drawColor(Ui.FOND & 0xFFFFFF | (int) (255 * (1 - age / 350f)) << 24); postInvalidateOnAnimation(); return; }
        if (anime && isShown() && hasWindowFocus() && getLocalVisibleRect(vu)) postInvalidateDelayed(33);
    }

    private void dessiner(Canvas k, Version v, double t) {
        p.setAlpha(255);
        if (v.fond != null) k.drawBitmap(v.fond, 0, 0, p);
        int i = 0;
        for (Piece q : v.pieces) { i++; if (q.image != null) calque(k, q, t, i * 1.7); else effet(k, q, t, i); }
    }

    private static float onde(double t, double periode, double phase) { return (float) Math.sin(2 * Math.PI * t / periode + phase); }

    private void calque(Canvas k, Piece q, double t, double f) {
        float[] n = q.n;
        float dx = 0, dy = 0, tour = 0, ex = 1, ey = 1, clair = 1;
        switch (q.genre) {
            case "flotte": dy = n[0] * onde(t, n[1], f); tour = n[2] * onde(t, n[1] * 1.3, f + 1); dx = n[3] * onde(t, n[1] * 2.3, f); break;
            case "balance": tour = n[0] * onde(t, n[1], f); break;
            case "derive": { float w = q.image.getWidth(); dx = (float) ((q.x + w + t * n[0]) % (L + w)) - w - q.x; break; }
            case "va": { double u = t / n[1] + f; dx = n[0] * (float) Math.sin(2 * Math.PI * u); if (Math.cos(2 * Math.PI * u) < 0) ex = -1; break; }
            case "scintille": clair = n[0] + (1 - n[0]) * (.5f + .5f * onde(t, n[1], f)); break;
            case "saute": {
                float s = Math.abs(onde(t, n[1] * 2, f));
                dy = -n[0] * s; q.py = q.y + q.image.getHeight();
                ey = .94f + .06f * Math.min(1, s * 3); ex = 2 - ey; break;
            }
            case "tourne": tour = (float) (t / n[0] % 1 * 360); break;
            case "piece": ex = Math.max(.12f, Math.abs(onde(t, n[0] * 2, f * .3))); break;
            case "pulse": ex = ey = 1 + n[0] * onde(t, n[1], f); break;
            default: break;
        }
        p.setAlpha((int) (255 * clair));
        if (dx == 0 && dy == 0 && tour == 0 && ex == 1 && ey == 1) { k.drawBitmap(q.image, q.x, q.y, p); return; }
        k.save();
        k.translate(q.px + dx, q.py + dy);
        if (tour != 0) k.rotate(tour);
        if (ex != 1 || ey != 1) k.scale(ex, ey);
        k.drawBitmap(q.image, q.x - q.px, q.y - q.py, p);
        k.restore();
    }

    private final Random hasard = new Random();

    private void effet(Canvas k, Piece q, double t, int graine) {
        float[] n = q.n;
        hasard.setSeed(graine * 31L + 7);
        p.setStyle(Paint.Style.FILL);
        switch (q.genre) {
            case "etoiles":
                for (int i = 0; i < n[0]; i++) {
                    float x = n[2] + hasard.nextFloat() * (L - n[2]), y = hasard.nextFloat() * n[1], g = 1.6f + 2.2f * hasard.nextFloat();
                    float a = .5f + .5f * onde(t, 2 + 4 * hasard.nextFloat(), 6 * hasard.nextFloat());
                    p.setColor(Color.WHITE); p.setAlpha((int) (240 * a * a));
                    k.drawCircle(x, y, g, p);
                }
                break;
            case "filante": {
                double u = t % 17 / .8;
                if (u >= 1) break;
                hasard.setSeed((long) (t / 17));
                float x = n[0] + hasard.nextFloat() * (n[1] - n[0]) + (float) u * 260, y = n[2] + hasard.nextFloat() * (n[3] - n[2]) + (float) u * 110;
                p.setColor(Color.WHITE); p.setStrokeWidth(4); p.setStrokeCap(Paint.Cap.ROUND); p.setAlpha((int) (230 * Math.sin(Math.PI * u)));
                k.drawLine(x, y, x - 130, y - 55, p);
                break;
            }
            case "reflets":
                for (int i = 0; i < n[4]; i++) {
                    float y = n[2] + hasard.nextFloat() * (n[3] - n[2]), l = 26 + hasard.nextFloat() * (40 + (y - n[2]) * .5f), x = n[0] + hasard.nextFloat() * Math.max(1, n[1] - n[0] - l);
                    float a = .5f + .5f * onde(t, 2 + 3 * hasard.nextFloat(), 6 * hasard.nextFloat());
                    p.setColor(q.couleur); p.setAlpha((int) (255 * n[5] * a * a));
                    x += 9 * onde(t, 5, i);
                    k.drawRoundRect(x, y, x + l, y + 4 + (y - n[2]) / 60, 3, 3, p);
                }
                break;
            case "grille":
                p.setColor(q.couleur);
                for (int i = 0; i < 9; i++) {
                    float u = (float) ((i + t * .45 % 1) / 9), y = n[0] + (n[1] - n[0]) * (float) Math.pow(u, 1.9);
                    p.setAlpha((int) (190 * Math.min(1, u * 6)));
                    k.drawRect(0, y, L, y + 3 + 4 * u, p);
                }
                break;
            case "montee": case "chute":
                for (int i = 0; i < n[4]; i++) {
                    float x = n[0] + hasard.nextFloat() * (n[1] - n[0]), u = (float) ((hasard.nextFloat() + t / (n[5] * (.7 + .8 * hasard.nextFloat()))) % 1), g = n[6] * (.5f + .7f * hasard.nextFloat());
                    boolean monte = q.genre.equals("montee");
                    float y = monte ? n[3] - u * (n[3] - n[2]) : n[2] + u * (n[3] - n[2]);
                    x += 26 * onde(t, 5 + i % 4, i);
                    p.setColor(q.confetti ? CONFETTIS[i % CONFETTIS.length] : q.couleur); p.setAlpha((int) (215 * Math.min(1, 5 * Math.min(u, 1 - u)) * (monte ? .55f + .45f * onde(t, 1.8, i) : 1)));
                    if (!q.confetti) { k.drawCircle(x, y, g, p); continue; }
                    k.save(); k.translate(x, y); k.rotate((float) (t * 90 + i * 40) % 360); k.scale(1, onde(t, 1.6, i));
                    k.drawRoundRect(-g / 2, -g / 3, g / 2, g / 3, 2, 2, p);
                    k.restore();
                }
                break;
            default: break;
        }
    }

    @Override public void onWindowFocusChanged(boolean a) { super.onWindowFocusChanged(a); invalidate(); }
    @Override public void onVisibilityAggregated(boolean v) { super.onVisibilityAggregated(v); if (v) invalidate(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); vider(); }
}
