package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.widget.LinearLayout;

/** Un groupe de réglages : une tuile par ligne, séparées de 2 dp, comme les listes de Material 3 Expressive. */
final class Groupe extends LinearLayout {
    /** Le repère d'une vue qui forme une ligne à elle seule ; les autres vues voisines restent dans la même tuile. */
    static final String LIGNE = "ligne";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path creux = new Path(), tuile = new Path();

    Groupe(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setBackground(Ui.forme(c, Ui.CARTE, 24));
    }

    /** Les séparations se dessinent par-dessus les lignes, dont le fond couvre la carte. */
    @Override protected void dispatchDraw(Canvas k) {
        super.dispatchDraw(k);
        p.setColor(Ui.FOND);
        for (int i = 1; i < getChildCount(); i++) {
            View a = getChildAt(i - 1), b = getChildAt(i);
            if (LIGNE.equals(a.getTag()) || LIGNE.equals(b.getTag())) separer(k, (a.getBottom() + b.getTop()) / 2f);
        }
    }

    /** Un trait de 2 dp, et les coins de 4 dp des deux tuiles qu'il sépare. */
    private void separer(Canvas k, float y) {
        float u = Ui.dp(getContext(), 1), r = Ui.dp(getContext(), 4), l = getWidth();
        creux.reset(); creux.addRect(0, y - u - r, l, y + u + r, Path.Direction.CW);
        tuile.reset();
        tuile.addRoundRect(0, y - u - 4 * r, l, y - u, r, r, Path.Direction.CW);
        tuile.addRoundRect(0, y + u, l, y + u + 4 * r, r, r, Path.Direction.CW);
        creux.op(tuile, Path.Op.DIFFERENCE);
        k.drawPath(creux, p);
    }
}
