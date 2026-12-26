package fr.alexisdechiara.accueil;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Un panneau qui monte du bas, aux mesures du tiroir d'applis d'Android. Il se ferme en le tirant vers le bas ou en touchant à côté. */
final class Feuille extends FrameLayout {
    private final LinearLayout carte;
    private final ScrollView liste;
    private final Runnable fermer;
    private float x0, y0;
    private boolean tire, parti;

    /** haut reste fixe au-dessus de la partie qui défile ; il peut être nul. */
    Feuille(Context c, View haut, View contenu, Runnable fermer) {
        super(c);
        this.fermer = fermer;
        setBackgroundColor(0x99000000);
        setOnClickListener(v -> fermer.run());
        carte = Ui.pile(c, true);
        carte.setGravity(Gravity.CENTER_HORIZONTAL);
        carte.setClickable(true);
        // Le bas dépasse de l'écran, seuls les coins du haut se voient arrondis.
        carte.setPadding(0, 0, 0, Ui.dp(c, 28));
        carte.setBackground(Ui.forme(c, Ui.FOND, 28));
        View poignee = new View(c);
        poignee.setBackground(Ui.forme(c, Ui.DOUX & 0xFFFFFF | 0x66000000, 2));
        carte.addView(poignee, Ui.lp(c, 32, 4, 0, 16));
        if (haut != null) carte.addView(haut);
        liste = new ScrollView(c);
        liste.setClipToPadding(false);
        liste.addView(contenu);
        carte.addView(liste, new LinearLayout.LayoutParams(Ui.M, 0, 1));
        LayoutParams l = Ui.fp(Math.min(Ui.dp(c, 868), c.getResources().getDisplayMetrics().widthPixels), Ui.M, Gravity.CENTER_HORIZONTAL);
        l.topMargin = Ui.dp(c, 28); l.bottomMargin = -Ui.dp(c, 28);
        addView(carte, l);
        getBackground().setAlpha(0);
        carte.setTranslationY(c.getResources().getDisplayMetrics().heightPixels);
        post(() -> aller(0, null));
    }

    private void aller(float y, Runnable fin) {
        carte.animate().translationY(y).setDuration(300).setInterpolator(new PathInterpolator(.2f, 0, 0, 1))
            .setUpdateListener(a -> ombre()).withEndAction(() -> { ombre(); if (fin != null) fin.run(); }).start();
    }

    private void ombre() { getBackground().setAlpha((int) (0x99 * Math.max(0, 1 - carte.getTranslationY() / Math.max(1, getHeight())))); }

    /** Redescend, puis prévient qu'on peut retirer la vue. */
    void sortir(Runnable fin) { if (parti) return; parti = true; aller(getHeight(), fin); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); tire = false; }
        // Après un appui long, le doigt déplace une appli : le panneau ne bouge plus.
        else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !tire && e.getEventTime() - e.getDownTime() < ViewConfiguration.getLongPressTimeout()) {
            float dy = e.getRawY() - y0;
            tire = dy > ViewConfiguration.get(getContext()).getScaledTouchSlop() && dy > 1.5f * Math.abs(e.getRawX() - x0) && !liste.canScrollVertically(-1);
            if (tire) y0 = e.getRawY();
        }
        return tire;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!tire) return super.onTouchEvent(e);
        float y = Math.max(0, e.getRawY() - y0);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE: carte.setTranslationY(y); ombre(); break;
            case MotionEvent.ACTION_UP: tire = false; if (y > Ui.dp(getContext(), 110)) fermer.run(); else aller(0, null); break;
            case MotionEvent.ACTION_CANCEL: tire = false; aller(0, null); break;
            default: break;
        }
        return true;
    }
}
