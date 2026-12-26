package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Un anneau rempli de 0 à 1 (plein). */
final class Anneau extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float part;
    private final int couleur;

    Anneau(Context c, float part, int couleur) {
        super(c);
        this.couleur = couleur;
        this.part = Math.max(0, Math.min(1, part));
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(Ui.dp(c, 3));
    }

    @Override protected void onDraw(Canvas c) {
        float b = p.getStrokeWidth() / 2, l = getWidth() - b, h = getHeight() - b;
        p.setColor(Ui.DOUX & 0xFFFFFF | 0x40000000);
        c.drawOval(b, b, l, h, p);
        p.setColor(couleur);
        c.drawArc(b, b, l, h, -90, 360 * part, false, p);
    }
}
