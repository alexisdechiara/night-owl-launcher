package fr.alexisdechiara.accueil;

import android.content.ClipData;
import android.graphics.Rect;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Le glisser-déposer de l'accueil. Les cases s'écartent pendant le geste ; une bande en haut ou en bas
 * peut proposer une action (retirer, masquer, épingler). Un appui long sans bouger ouvre le menu.
 */
final class Glisser implements View.OnDragListener {
    interface Ordre { void fait(List<String> cles); }

    /** Ce qui peut arriver à une case. ordre est nul si la case ne se range pas, zone est nul s'il n'y a pas de bande. */
    static final class Prise {
        String cle, zone;
        ViewGroup rang;
        boolean zoneEnBas;
        Runnable menu, action;
        Ordre ordre;
        private View vue;
    }

    private final FrameLayout racine;
    private final Runnable fini;
    private Prise p;
    private TextView bande;
    private float x0, y0;
    private boolean parti, bouge, dansZone, change;

    /** fini est appelé à la fin de chaque geste : l'accueil se remet alors à jour. */
    Glisser(FrameLayout racine, Runnable fini) {
        this.racine = racine; this.fini = fini;
        racine.setOnDragListener(this);
    }

    boolean enCours() { return p != null; }

    static void marquer(View v, String cle) { v.setTag(R.id.cle, cle); }
    private static String cle(View v) { return (String) v.getTag(R.id.cle); }

    boolean prendre(View v, Prise prise) {
        if (p != null) return false;
        prise.vue = v; prise.cle = cle(v);
        p = prise;
        parti = bouge = dansZone = change = false;
        if (!v.startDragAndDrop(ClipData.newPlainText("", ""), new View.DragShadowBuilder(v), prise, 0)) { p = null; return false; }
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        v.setAlpha(.25f);
        return true;
    }

    @Override public boolean onDrag(View v, DragEvent e) {
        if (p == null || e.getLocalState() != p) return false;
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_LOCATION: suivre(e.getX(), e.getY()); break;
            case DragEvent.ACTION_DRAG_ENDED: finir(); break;
            default: break;
        }
        return true;
    }

    private void suivre(float x, float y) {
        if (!parti) { parti = true; x0 = x; y0 = y; }
        if (!bouge) {
            if (Math.hypot(x - x0, y - y0) < Ui.dp(racine.getContext(), 14)) return;
            bouge = true;
            if (p.zone != null) montrerBande();
        }
        if (bande != null) {
            int h = Ui.dp(racine.getContext(), 150);
            boolean dedans = p.zoneEnBas ? y > racine.getHeight() - h : y < h;
            if (dedans != dansZone) { dansZone = dedans; peindre(); if (dedans) racine.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); }
            if (dedans) return;
        }
        if (p.ordre == null) return;
        defiler(y);
        List<View> cases = cases(p.rang);
        int ici = cases.indexOf(p.vue), pres = -1;
        double mieux = Double.MAX_VALUE;
        for (int i = 0; i < cases.size(); i++) {
            Rect r = place(cases.get(i));
            double d = Math.hypot(x - r.exactCenterX(), y - r.exactCenterY());
            if (d < mieux) { mieux = d; pres = i; }
        }
        if (ici < 0 || pres == ici) return;
        ranger(cases, ici, pres);
        change = true;
        racine.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    private static List<View> cases(ViewGroup g) {
        List<View> r = new ArrayList<>();
        for (int i = 0; i < g.getChildCount(); i++) if (cle(g.getChildAt(i)) != null) r.add(g.getChildAt(i));
        return r;
    }

    /** Position dans l'accueil, sans tenir compte des animations en cours. */
    private Rect place(View v) {
        Rect r = new Rect(0, 0, v.getWidth(), v.getHeight());
        racine.offsetDescendantRectToMyCoords(v, r);
        return r;
    }

    /** Déplace une case ; les autres enfants (espaces, trait) et les marges de chaque place ne bougent pas. */
    private static void ranger(List<View> cases, int de, int vers) {
        ViewGroup g = (ViewGroup) cases.get(0).getParent();
        List<View> tous = new ArrayList<>(), apres = new ArrayList<>(cases);
        List<ViewGroup.LayoutParams> marges = new ArrayList<>();
        for (int i = 0; i < g.getChildCount(); i++) { tous.add(g.getChildAt(i)); marges.add(g.getChildAt(i).getLayoutParams()); }
        List<float[]> avant = new ArrayList<>();
        for (View v : cases) avant.add(new float[] {v.getX(), v.getY()});
        apres.add(vers, apres.remove(de));
        g.removeAllViews();
        int n = 0;
        for (int i = 0; i < tous.size(); i++) g.addView(cle(tous.get(i)) == null ? tous.get(i) : apres.get(n++), marges.get(i));
        g.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                g.getViewTreeObserver().removeOnPreDrawListener(this);
                for (int i = 0; i < cases.size(); i++) {
                    View v = cases.get(i);
                    v.animate().cancel();
                    v.setTranslationX(avant.get(i)[0] - v.getLeft()); v.setTranslationY(avant.get(i)[1] - v.getTop());
                    v.animate().translationX(0).translationY(0).setDuration(160);
                }
                return true;
            }
        });
    }

    private void defiler(float y) {
        for (android.view.ViewParent v = p.rang.getParent(); v instanceof View && v != racine; v = v.getParent()) {
            if (!(v instanceof ScrollView)) continue;
            int bord = Ui.dp(racine.getContext(), 90), pas = Ui.dp(racine.getContext(), 14);
            if (y < bord) ((ScrollView) v).scrollBy(0, -pas); else if (y > racine.getHeight() - bord) ((ScrollView) v).scrollBy(0, pas);
            return;
        }
    }

    private void montrerBande() {
        bande = Ui.texte(racine.getContext(), p.zone, 20, Ui.ENCRE, 3);
        bande.setGravity(Gravity.CENTER);
        bande.setPadding(Ui.dp(racine.getContext(), 32), 0, Ui.dp(racine.getContext(), 32), 0);
        bande.setElevation(Ui.dp(racine.getContext(), 12));
        FrameLayout.LayoutParams l = Ui.fp(Ui.W, Ui.dp(racine.getContext(), 72), Gravity.CENTER_HORIZONTAL | (p.zoneEnBas ? Gravity.BOTTOM : Gravity.TOP));
        l.topMargin = l.bottomMargin = Ui.dp(racine.getContext(), 32);
        racine.addView(bande, l);
        peindre();
    }

    private void peindre() {
        bande.setBackground(Ui.forme(racine.getContext(), dansZone ? Ui.SOLEIL : Ui.SURFACE, 36));
        bande.setTextColor(dansZone ? Ui.FOND : Ui.ENCRE);
    }

    private void finir() {
        Prise q = p;
        q.vue.setAlpha(1f);
        if (bande != null) { racine.removeView(bande); bande = null; }
        List<String> l = new ArrayList<>();
        if (q.ordre != null) for (View v : cases(q.rang)) l.add(cle(v));
        p = null;
        if (!bouge) { if (q.menu != null) q.menu.run(); }
        else if (dansZone) q.action.run();
        else if (change) q.ordre.fait(l);
        fini.run();
    }

    /** Remet dans la liste complète les clés visibles dans leur nouvel ordre ; celles qui sont masquées gardent leur place. */
    static List<String> fusion(List<String> tout, List<String> visibles) {
        List<String> r = new ArrayList<>(tout);
        int n = 0;
        for (int i = 0; i < r.size(); i++) if (visibles.contains(r.get(i)) && n < visibles.size()) r.set(i, visibles.get(n++));
        return Collections.unmodifiableList(r);
    }
}
