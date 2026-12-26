package fr.alexisdechiara.accueil;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Des boutons côte à côte, qui passent à la ligne quand la largeur manque (tablette en portrait, grands caractères). */
final class Flot extends ViewGroup {
    private final int trou;

    Flot(Context c, float trou) { super(c); this.trou = Ui.dp(c, trou); }

    @Override protected void onMeasure(int l, int h) {
        int max = MeasureSpec.getMode(l) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(l);
        for (int i = 0; i < getChildCount(); i++)
            getChildAt(i).measure(max == Integer.MAX_VALUE ? 0 : MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST), 0);
        int[] t = ranger(max, false);
        setMeasuredDimension(resolveSize(t[0], l), resolveSize(t[1], h));
    }

    @Override protected void onLayout(boolean change, int g, int h, int d, int b) { ranger(d - g, true); }

    /** Rend la largeur et la hauteur occupées. */
    private int[] ranger(int max, boolean poser) {
        int x = 0, y = 0, rang = 0, large = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            if (x > 0 && w > max - x) { x = 0; y += rang + trou; rang = 0; }
            if (poser) v.layout(x, y, x + w, y + h);
            large = Math.max(large, x + w);
            rang = Math.max(rang, h);
            x += w + trou;
        }
        return new int[] {large, y + rang};
    }
}
