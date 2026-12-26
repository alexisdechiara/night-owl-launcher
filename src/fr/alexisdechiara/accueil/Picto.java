package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Le petit dessin d'un choix, pour le reconnaître sans lire. Tout est tracé dans une case de 72 sur 48. */
final class Picto extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String cle;
    private final boolean pris;
    private Canvas k;

    Picto(Context c, String cle, boolean pris) { super(c); this.cle = cle; this.pris = pris; }

    private int encre() { return pris ? Ui.ENCRE_CHOIX : Ui.ENCRE; }
    private int pale() { return encre() & 0xFFFFFF | 0x73000000; }
    /** Sur une case déjà remplie de la couleur principale, l'accent passe à la couleur du texte pour rester visible. */
    private boolean fondu() { return pris && Ui.CHOIX == Ui.SOLEIL; }
    private int accent() { return fondu() ? Ui.ENCRE_CHOIX : Ui.SOLEIL; }
    private int surAccent() { return fondu() ? Ui.CHOIX : Ui.FOND; }
    private void plein(int c) { p.setStyle(Paint.Style.FILL); p.setColor(c); }
    private void trait(int c, float e) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(e); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(c); }
    private void bloc(float x, float y, float l, float h, float r) { k.drawRoundRect(x, y, x + l, y + h, r, r, p); }

    private void soleil(float x, float y, float r) {
        plein(0xFFFFC857); k.drawCircle(x, y, r, p);
        trait(0xFFFFC857, 2.4f);
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; k.drawLine(x + (float) Math.cos(a) * r * 1.45f, y + (float) Math.sin(a) * r * 1.45f, x + (float) Math.cos(a) * r * 1.85f, y + (float) Math.sin(a) * r * 1.85f, p); }
    }

    private void lune(float x, float y, float r) {
        Path a = new Path(), b = new Path();
        a.addCircle(x, y, r, Path.Direction.CW); b.addCircle(x + r * .5f, y - r * .35f, r * .85f, Path.Direction.CW);
        a.op(b, Path.Op.DIFFERENCE);
        plein(0xFFB9C4FF); k.drawPath(a, p);
    }

    private void cadran(float h) {
        trait(encre(), 2.6f); k.drawCircle(36, 24, 18, p);
        double a = Math.toRadians(h % 12 * 30 - 90);
        k.drawLine(36, 24, 36 + (float) Math.cos(a) * 9, 24 + (float) Math.sin(a) * 9, p);
        trait(accent(), 2.6f); k.drawLine(36, 24, 36, 11.5f, p);
    }

    private void part(float minutes) {
        plein(accent() & 0xFFFFFF | 0x8C000000); k.drawArc(18, 6, 54, 42, -90, minutes * 6, true, p);
        trait(encre(), 2.6f); k.drawCircle(36, 24, 18, p); k.drawLine(36, 24, 36, 11.5f, p);
    }

    private void triangle(float x, float y, float r) {
        Path t = new Path(); t.moveTo(x - r * .6f, y - r); t.lineTo(x + r, y); t.lineTo(x - r * .6f, y + r); t.close();
        k.drawPath(t, p);
    }

    private void paysage(float x, float y, float l, float h) {
        plein(pale()); bloc(x, y, l, h, 5);
        plein(encre()); k.drawCircle(x + l * .7f, y + h * .32f, Math.min(l, h) * .12f, p);
        Path m = new Path(); m.moveTo(x + 3, y + h - 3); m.lineTo(x + l * .36f, y + h * .45f); m.lineTo(x + l * .58f, y + h * .72f); m.lineTo(x + l * .7f, y + h * .6f); m.lineTo(x + l - 3, y + h - 3); m.close(); k.drawPath(m, p);
    }

    static void de(Canvas k, Paint p, float x, float y, float c, int face, int points) {
        p.setStyle(Paint.Style.FILL); p.setColor(face); k.drawRoundRect(x - c / 2, y - c / 2, x + c / 2, y + c / 2, c * .22f, c * .22f, p);
        p.setColor(points);
        for (float[] a : new float[][] {{-1, -1}, {1, -1}, {0, 0}, {-1, 1}, {1, 1}}) k.drawCircle(x + a[0] * c * .25f, y + a[1] * c * .25f, c * .085f, p);
    }

    @Override protected void onDraw(Canvas canvas) {
        k = canvas;
        float e = Math.min(getWidth() / 72f, getHeight() / 48f);
        k.save(); k.translate((getWidth() - 72 * e) / 2, (getHeight() - 48 * e) / 2); k.scale(e, e);
        int n = Character.isDigit(cle.charAt(cle.length() - 1)) ? Integer.parseInt(cle.replaceAll("\\D", "")) : 0;
        switch (cle.replaceAll("\\d", "")) {
            case "h": cadran(n); break;
            case "m": part(n); break;
            case "non": trait(encre(), 2.8f); k.drawCircle(36, 24, 17, p); k.drawLine(24, 36, 48, 12, p); break;
            case "soleil": soleil(36, 24, 9.5f); break;
            case "lune": lune(36, 24, 16); break;
            case "soleillune": soleil(23, 24, 7); lune(53, 24, 11); break;
            case "force":
                plein(0xFFE8E4DA); bloc(10, 5, 52, 38, 7);
                plein(0xFF9AA4B8); bloc(16, 12, 40, 14, 3); bloc(16, 31, 26, 5, 2);
                plein(new int[] {0x4D1A0900, 0x801A0900, 0xAD1A0900}[n]); bloc(10, 5, 52, 38, 7); break;
            case "aa":
                plein(encre()); p.setTypeface(Ui.police(getContext(), 2)); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(19 + 8 * n);
                k.drawText("Aa", 36, 24 + (19 + 8 * n) * .35f, p); break;
            case "fiche":
                plein(pale()); bloc(8, 6, 56, 36, 6); plein(encre()); bloc(13, 11, 18, 26, 3); bloc(36, 13, 22, 4, 2); bloc(36, 21, 16, 4, 2); plein(accent()); bloc(36, 30, 18, 7, 3.5f); break;
            case "lancer": plein(accent()); k.drawCircle(36, 24, 18, p); plein(surAccent()); triangle(35.5f, 24, 8); break;
            case "film":
                plein(pale()); bloc(8, 6, 56, 36, 6); plein(0xFFFFC857);
                Path s = new Path();
                for (int i = 0; i < 10; i++) { double a = -Math.PI / 2 + i * Math.PI / 5; float r = i % 2 == 0 ? 13 : 5.6f, x = 36 + (float) Math.cos(a) * r, y = 25 + (float) Math.sin(a) * r; if (i == 0) s.moveTo(x, y); else s.lineTo(x, y); }
                s.close(); k.drawPath(s, p); break;
            case "reprise":
                plein(pale()); bloc(8, 6, 56, 36, 6); plein(encre()); triangle(35.5f, 21, 8); plein(encre() & 0xFFFFFF | 0x59000000); bloc(13, 35, 46, 3.5f, 1.7f); plein(accent()); bloc(13, 35, 28, 3.5f, 1.7f); break;
            case "tableau": paysage(8, 6, 56, 36); soleil(47, 17, 4); break;
            case "paysage": paysage(10, 9, 52, 30); break;
            case "portrait": paysage(23, 4, 26, 40); break;
            case "carte": { float l = 16 + 7 * n, h = l * .58f; plein(encre()); for (int i = 0; i < 2; i++) bloc(36 - l - 2 + i * (l + 4), 24 - h / 2, l, h, 3); break; }
            case "largeur":
                plein(encre());
                if (n == 0) { bloc(3, 8, 3, 32, 1.5f); bloc(66, 8, 3, 32, 1.5f); for (int i = 0; i < 3; i++) bloc(10 + i * 18, 16, 16, 16, 4.5f); }
                else { for (int i = 0; i < 3; i++) bloc(5 + i * 21, 15, 18, 18, 5); bloc(68, 15, 4, 18, 1); }
                break;
            case "tuile": { float c = 10 + 3 * n; plein(encre()); for (int i = -1; i < 2; i++) bloc(36 + i * (c + 4) - c / 2, 24 - c / 2, c, c, c * .28f); break; }
            case "forme": plein(encre()); bloc(20, 8, 32, 32, n == 0 ? 9 : n == 1 ? 16 : 2); plein(pris ? Ui.CHOIX : Ui.SURFACE); triangle(35, 24, 7); break;
            case "dock": { float h = 12 + 5 * n, l = 42 + 9 * n; trait(encre(), 2); bloc(36 - l / 2, 24 - h / 2, l, h, h / 2); plein(encre()); for (int i = -2; i < 3; i++) k.drawCircle(36 + i * l * .17f, 24, h * .22f, p); break; }
            case "hero": {
                plein(pale()); bloc(8, 4, 56, 40, 5);
                int f = encre();
                if (n == 0) { p.setShader(new android.graphics.LinearGradient(8, 0, 64, 0, accent() & 0xFFFFFF | 0x33000000, accent(), android.graphics.Shader.TileMode.CLAMP)); bloc(8, 4, 56, 25, 5); p.setShader(null); plein(f); bloc(13, 14, 20, 4, 2); bloc(13, 21, 11, 4, 2); }
                else if (n == 3) { k.save(); k.clipRect(8, 4, 64, 32); plein(accent()); bloc(8, -8, 56, 39, 9); k.restore(); plein(surAccent()); bloc(13, 14, 20, 4, 2); bloc(13, 21, 11, 4, 2); }
                else { plein(accent()); bloc(12, 10, 48, 21, 7); plein(surAccent()); bloc(16, 18, 18, 4, 2); bloc(16, 24, 10, 3, 1.5f); }
                plein(f); for (int i = 0; i < 5; i++) bloc(12 + i * 10, 35, 7, 5, 1.5f);
                break;
            }
            case "accent":
                if (n == 0) { plein(Ui.accentTheme); k.drawCircle(36, 24, 15, p); if (pris) { trait(encre(), 2.6f); k.drawCircle(36, 24, 18, p); } }
                else if (n == 1) for (int i = 0; i < 7; i++) { double a = -Math.PI / 2 + i * 2 * Math.PI / 7; plein(Ui.jour(getContext().getSharedPreferences("reglages", 0), i + 2)); k.drawCircle(36 + (float) Math.cos(a) * 14, 24 + (float) Math.sin(a) * 14, 5, p); }
                else { paysage(6, 8, 40, 30); plein(accent()); k.drawCircle(54, 31, 11, p); }
                break;
            case "de": de(k, p, 36, 24, 36, encre(), pris ? Ui.CHOIX : Ui.SURFACE); break;
            default: break;
        }
        k.restore();
    }

    /** La carte du hasard : deux dés, à la taille d'une illustration. */
    static final class Des extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Des(Context c) { super(c); }
        @Override protected void onDraw(Canvas k) {
            float l = getWidth(), h = getHeight();
            p.setShader(new android.graphics.LinearGradient(0, 0, l, h, new int[] {0xFF6A4BFF, 0xFFD25BFF, 0xFFFF8A5C}, null, android.graphics.Shader.TileMode.CLAMP));
            k.drawRect(0, 0, l, h, p); p.setShader(null);
            k.save(); k.rotate(-14, l * .38f, h * .52f); de(k, p, l * .38f, h * .52f, h * .52f, 0xFFFFFFFF, 0xFF5A35D6); k.restore();
            k.save(); k.rotate(16, l * .66f, h * .44f); de(k, p, l * .66f, h * .44f, h * .4f, 0xFFFFE9A8, 0xFFC4376B); k.restore();
        }
    }
}
