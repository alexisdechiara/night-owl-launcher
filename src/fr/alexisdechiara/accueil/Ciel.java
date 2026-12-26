package fr.alexisdechiara.accueil;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;
import java.util.Calendar;
import java.util.Random;

/** Le fond dynamique : un paysage dont le ciel suit l'heure, avec nuages le jour et étoiles la nuit. */
final class Ciel extends View {
    /** Heure, puis haut du ciel, milieu, horizon et part de nuit en pour cent. */
    private static final int[][] HEURES = {
        {0, 0xFF060A1C, 0xFF10193F, 0xFF2A2F66, 100}, {5, 0xFF0A1030, 0xFF282656, 0xFF6B4473, 90}, {7, 0xFF2A4C86, 0xFFC67F86, 0xFFFFD09A, 15},
        {10, 0xFF2A72B8, 0xFF66A6D8, 0xFFBFDDEB, 0}, {16, 0xFF2C6BAA, 0xFF7FAFD0, 0xFFF3DDB4, 0}, {18, 0xFF262A60, 0xFF9C4F80, 0xFFFFA468, 25},
        {20, 0xFF0D1334, 0xFF2B2A60, 0xFF6E477F, 85}, {24, 0xFF060A1C, 0xFF10193F, 0xFF2A2F66, 100}};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] etoiles = new float[4 * 110];
    private final Path[] collines = new Path[3];
    private final Rect vu = new Rect();
    private int haut, milieu, bas;
    private float nuit;
    private LinearGradient fond;

    Ciel(Context c) {
        super(c);
        Random r = new Random(4);
        for (int i = 0; i < etoiles.length; i++) etoiles[i] = r.nextFloat();
    }

    private static int melange(int a, int b, float t) {
        int r = 0;
        for (int d = 0; d < 32; d += 8) r |= Math.round((a >>> d & 255) * (1 - t) + (b >>> d & 255) * t) << d;
        return r;
    }

    private static float heure() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60f;
    }

    /** Reprend les couleurs de l'heure ; à appeler chaque minute. */
    void actualiser() {
        float h = heure();
        int i = 0;
        while (h >= HEURES[i + 1][0]) i++;
        int[] a = HEURES[i], b = HEURES[i + 1];
        float t = (h - a[0]) / (b[0] - a[0]);
        haut = melange(a[1], b[1], t); milieu = melange(a[2], b[2], t); bas = melange(a[3], b[3], t);
        nuit = (a[4] * (1 - t) + b[4] * t) / 100f;
        fond = new LinearGradient(0, 0, 0, getHeight() * .8f, new int[] {haut, milieu, bas}, null, Shader.TileMode.CLAMP);
        invalidate();
    }

    @Override protected void onSizeChanged(int l, int h, int ol, int oh) {
        for (int i = 0; i < 3; i++) {
            Path c = collines[i] = new Path();
            c.moveTo(0, h);
            for (int x = 0; x <= l + 16; x += 16) {
                double u = (double) x / l * 6.3;
                c.lineTo(x, (float) (h * (.62 + .1 * i - .07 * Math.sin(u * (.9 + .35 * i) + 1.7 * i + 3.6) - .025 * Math.sin(u * 2.7 + i))));
            }
            c.lineTo(l + 16, h); c.close();
        }
        actualiser();
    }

    @Override protected void onDraw(Canvas k) {
        float l = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
        double s = (System.currentTimeMillis() % 86_400_000L) / 1000.0;
        p.setAlpha(255); p.setShader(fond);
        k.drawRect(0, 0, l, h, p);
        p.setShader(null);
        for (int i = 0; nuit > .1f && i < etoiles.length; i += 4) {
            double brille = .6 + .4 * Math.sin(s * (.5 + etoiles[i + 2]) + 6 * etoiles[i + 3]);
            p.setColor(0xFFFFFFFF); p.setAlpha((int) (255 * nuit * nuit * brille * (.35 + .6 * etoiles[i + 2])));
            k.drawCircle(etoiles[i] * l, etoiles[i + 1] * h * .66f, d * (.6f + 1.1f * etoiles[i + 3]), p);
        }
        // Une étoile filante par demi-minute, la nuit.
        double f = s % 31;
        if (nuit > .7f && f < .9) {
            float u = (float) (f / .9), x = l * (.55f + .25f * u), y = h * (.1f + .16f * u);
            p.setStrokeWidth(d * 2); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(0xFFFFFFFF); p.setAlpha((int) (200 * Math.sin(Math.PI * u)));
            k.drawLine(x, y, x - l * .04f, y - h * .037f, p);
        }
        astre(k, l, h, d);
        for (int i = 0; i < 5 && nuit < .9f; i++) nuage(k, (float) ((i * .27 + s / (900 + 260 * i)) % 1.3 - .15) * l, h * (.13f + .085f * (i * 3 % 5)), h * (.035f + .011f * (i % 3)), (int) (110 * (1 - nuit)));
        for (int i = 0; i < 3; i++) { p.setColor(melange(melange(bas, milieu, .5f), 0xFF070B18, .42f + .2f * i)); k.drawPath(collines[i], p); }
        if (ValueAnimator.areAnimatorsEnabled() && isShown() && hasWindowFocus() && getLocalVisibleRect(vu)) postInvalidateDelayed(nuit > .9f ? 66 : 50);
    }

    /** Le soleil de 7 h à 19 h, la lune le reste du temps, d'un bord à l'autre de la moitié droite. */
    private void astre(Canvas k, float l, float h, float d) {
        float t = heure();
        boolean jour = t >= 7 && t < 19;
        float u = jour ? (t - 7) / 12 : ((t + 5) % 24) / 12, x = l * (.55f + .38f * u), y = h * (.56f - .36f * (float) Math.sin(Math.PI * u)), r = d * (jour ? 34 : 30);
        int c = jour ? melange(0xFFFFF3CF, 0xFFFFB36B, Math.abs(u - .5f) * 2) : 0xFFF3EBD8;
        p.setShader(new RadialGradient(x, y, r * 5, new int[] {c & 0xFFFFFF | (jour ? 0x80000000 : 0x40000000), c & 0xFFFFFF}, null, Shader.TileMode.CLAMP));
        k.drawCircle(x, y, r * 5, p);
        p.setShader(null); p.setColor(c);
        k.drawCircle(x, y, r, p);
        if (jour) return;
        p.setColor(0x1F4A4668);
        k.drawCircle(x - r * .3f, y - r * .25f, r * .24f, p); k.drawCircle(x + r * .35f, y + r * .1f, r * .17f, p); k.drawCircle(x - r * .1f, y + r * .45f, r * .2f, p);
    }

    private void nuage(Canvas k, float x, float y, float r, int alpha) {
        Path n = new Path();
        n.addRoundRect(x - r * 3, y, x + r * 3, y + r * 1.1f, r * .55f, r * .55f, Path.Direction.CW);
        n.addCircle(x - r * 1.1f, y, r, Path.Direction.CW); n.addCircle(x + r * .5f, y - r * .35f, r * 1.35f, Path.Direction.CW); n.addCircle(x + r * 1.8f, y + r * .1f, r * .8f, Path.Direction.CW);
        p.setColor(0xFFFFFFFF); p.setAlpha(alpha);
        k.drawPath(n, p);
    }

    @Override public void onWindowFocusChanged(boolean a) { super.onWindowFocusChanged(a); invalidate(); }
}
