package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.widget.LinearLayout;

/** Un groupe de réglages : une tuile par ligne, comme les listes de Material 3 Expressive. */
final class Groupe extends LinearLayout {
    /** Le repère d'une vue qui forme une ligne à elle seule ; les autres vues voisines restent dans la même tuile. */
    static final String LIGNE = "ligne";
    /** En dp. Material met 2 entre les tuiles ; 4 se voit encore de loin, sur une tablette posée. */
    private static final int ECART = 4, AIR = 14;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path creux = new Path(), tuile = new Path();

    Groupe(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setBackground(Ui.forme(c, Ui.CARTE, 24));
    }

    /** Seule source des marges autour d'une ligne : le contenu voisin ne touche jamais la séparation. */
    @Override protected void onMeasure(int l, int h) {
        View a = null;
        for (int i = 0; i < getChildCount(); i++) {
            View b = getChildAt(i);
            if (b.getVisibility() == GONE) continue;
            if (a != null && (ligne(a) || ligne(b))) ((LayoutParams) b.getLayoutParams()).topMargin = Ui.dp(getContext(), ligne(a) && ligne(b) ? ECART : ECART + AIR);
            a = b;
        }
        super.onMeasure(l, h);
    }

    /** Les séparations se dessinent par-dessus les lignes, dont le fond couvre la carte. */
    @Override protected void dispatchDraw(Canvas k) {
        super.dispatchDraw(k);
        p.setColor(Ui.FOND);
        float m = Ui.dp(getContext(), ECART) / 2f;
        View a = null;
        for (int i = 0; i < getChildCount(); i++) {
            View b = getChildAt(i);
            if (b.getVisibility() == GONE) continue;
            if (a != null && ligne(a)) separer(k, a.getBottom() + m, m);
            else if (a != null && ligne(b)) separer(k, b.getTop() - m, m);
            a = b;
        }
    }

    private static boolean ligne(View v) { return LIGNE.equals(v.getTag()); }

    /** Un trait centré sur y, de demi-épaisseur m, et les coins de 4 dp des deux tuiles qu'il sépare. */
    private void separer(Canvas k, float y, float m) {
        float r = Ui.dp(getContext(), 4), l = getWidth();
        creux.reset(); creux.addRect(0, y - m - r, l, y + m + r, Path.Direction.CW);
        tuile.reset();
        tuile.addRoundRect(0, y - m - 4 * r, l, y - m, r, r, Path.Direction.CW);
        tuile.addRoundRect(0, y + m, l, y + m + 4 * r, r, r, Path.Direction.CW);
        creux.op(tuile, Path.Op.DIFFERENCE);
        k.drawPath(creux, p);
    }
}
