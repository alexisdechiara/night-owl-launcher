package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    /** Android 16 et plus suit Material 3 Expressive ; avant, l'accueil garde le style Material 3 d'Android 15. */
    static final boolean EXPRESSIF = android.os.Build.VERSION.SDK_INT >= 36;
    static int FOND = 0xFF0C1A26, SURFACE = 0xFF1D3447, ENCRE = 0xFFF8F3E8, DOUX = 0xFFB5C3CE, SOLEIL = 0xFFF4B860;
    /** Fond des cartes, puis fond et texte d'un choix sélectionné. */
    static int CARTE = 0xFF152736, CHOIX = SOLEIL, ENCRE_CHOIX = FOND;
    /** Clé, nom, puis fond, surface, encre, texte doux, accent. */
    static final Object[][] THEMES = {
        {"android", R.string.theme_android, 0xFF0F1415, 0xFF303637, 0xFFDEE3E5, 0xFFBFC8CA, 0xFF82D3E0},
        {"bleu", R.string.theme_bleu, 0xFF0C1A26, 0xFF1D3447, 0xFFF8F3E8, 0xFFB5C3CE, 0xFFF4B860},
        {"noir", R.string.theme_noir, 0xFF000000, 0xFF232326, 0xFFF5F5F5, 0xFFB9B9C0, 0xFF8FC7FF},
        {"prune", R.string.theme_prune, 0xFF1D1020, 0xFF3C2542, 0xFFF9EFF5, 0xFFCFB9CD, 0xFFF29FB5},
        {"foret", R.string.theme_foret, 0xFF0B1C15, 0xFF1C392D, 0xFFF2F5E9, 0xFFB4C9BB, 0xFFE3C567},
        {"braise", R.string.theme_braise, 0xFF1C100B, 0xFF3D261B, 0xFFFBEFE3, 0xFFD5BAA8, 0xFFF2935A},
        {"bougie", R.string.theme_bougie, 0xFF000000, 0xFF2A1B0E, 0xFFF0D3AE, 0xFFB8946C, 0xFFE59A4C},
        {"lavande", R.string.theme_lavande, 0xFF14132A, 0xFF2D2B52, 0xFFF1EFFF, 0xFFBDB9DC, 0xFFB9A5FF},
        {"ardoise", R.string.theme_ardoise, 0xFF17191C, 0xFF30343A, 0xFFF3F4F5, 0xFFB7BCC3, 0xFF8ED1C1},
    };

    private static final float[] ECHELLES = {1f, 1.15f, 1.3f};
    private static float echelle = 1f;

    /** Couleurs et taille du texte, d'après les réglages. */
    static void regler(Context c, android.content.SharedPreferences r) {
        // Material You : les couleurs d'Android, tirées du fond d'écran.
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            int[] k = {android.R.color.system_surface_dark, android.R.color.system_surface_container_highest_dark, android.R.color.system_on_surface_dark,
                android.R.color.system_on_surface_variant_dark, android.R.color.system_primary_dark};
            for (int i = 0; i < k.length; i++) THEMES[0][i + 2] = c.getColor(k[i]);
        }
        String cle = r.getString("theme", "android");
        theme(cle);
        boolean a = cle.equals("android");
        if (a != systeme) { systeme = a; titre = null; }
        CARTE = moitie(FOND, SURFACE); CHOIX = SOLEIL; ENCRE_CHOIX = FOND;
        if (a && android.os.Build.VERSION.SDK_INT >= 34) {
            CARTE = c.getColor(android.R.color.system_surface_container_dark);
            CHOIX = c.getColor(android.R.color.system_secondary_container_dark); ENCRE_CHOIX = c.getColor(android.R.color.system_on_secondary_container_dark);
        }
        accentTheme = SOLEIL; choixTheme = CHOIX; encreTheme = ENCRE_CHOIX;
        if (r.getString("accent", "").equals("jour")) accent(jour(r, java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)));
        echelle = ECHELLES[r.getInt("texte", 0)];
    }

    /** De lundi à dimanche : sept teintes qu'on ne confond pas, même de loin. */
    private static final int[] COULEURS_JOURS = {0xFF8AB4FF, 0xFFFF8A80, 0xFF7FD992, 0xFFFFB35C, 0xFFD3A0FF, 0xFFFFE066, 0xFFFF9BD2};
    static int accentTheme; private static int choixTheme, encreTheme;

    static int jour(android.content.SharedPreferences r, int calendrier) { int i = (calendrier + 5) % 7; return r.getInt("jour." + i, COULEURS_JOURS[i]); }

    /** Change la couleur principale et celle des choix sélectionnés, dans la même teinte. */
    static void accent(int c) {
        SOLEIL = c;
        float[] t = new float[3];
        Color.colorToHSV(c, t);
        float s = t[1];
        CHOIX = Color.HSVToColor(new float[] {t[0], Math.min(.6f, s + .12f), .36f}); ENCRE_CHOIX = Color.HSVToColor(new float[] {t[0], Math.min(.16f, s), 1f});
    }

    static void accentDuTheme() { SOLEIL = accentTheme; CHOIX = choixTheme; ENCRE_CHOIX = encreTheme; }

    /** La teinte dominante d'une image, éclaircie pour rester lisible sur fond sombre. Zéro pour une image grise. */
    static int dominante(Bitmap b) {
        Bitmap p = Bitmap.createScaledBitmap(b, 48, 27, true);
        float[] poids = new float[24], x = new float[24], y = new float[24], sat = new float[24], t = new float[3];
        float total = 0;
        for (int i = 0; i < 48 * 27; i++) {
            Color.colorToHSV(p.getPixel(i % 48, i / 48), t);
            float w = t[1] * t[1] * t[2];
            int k = (int) (t[0] / 15) % 24;
            poids[k] += w; sat[k] += w * t[1]; total += w;
            x[k] += w * (float) Math.cos(Math.toRadians(t[0])); y[k] += w * (float) Math.sin(Math.toRadians(t[0]));
        }
        if (total < 25) return 0;
        int m = 0;
        for (int k = 1; k < 24; k++) if (poids[k] + poids[(k + 1) % 24] / 2 + poids[(k + 23) % 24] / 2 > poids[m] + poids[(m + 1) % 24] / 2 + poids[(m + 23) % 24] / 2) m = k;
        float h = (float) (Math.toDegrees(Math.atan2(y[m], x[m])) + 360) % 360;
        return Color.HSVToColor(new float[] {h, Math.max(.32f, Math.min(.55f, sat[m] / Math.max(.001f, poids[m]))), .95f});
    }

    private static int moitie(int a, int b) { return 0xFF000000 | ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1); }

    private static void theme(String cle) {
        Object[] t = THEMES[0];
        for (Object[] x : THEMES) if (x[0].equals(cle)) t = x;
        FOND = (int) t[2]; SURFACE = (int) t[3]; ENCRE = (int) t[4]; DOUX = (int) t[5]; SOLEIL = (int) t[6];
    }

    static int voile(int alpha) { return alpha << 24 | FOND & 0xFFFFFF; }

    private static Typeface titre, texte, moyen, fort;
    private static boolean systeme = true;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    private static Typeface police(Context c, String nom, int graisse) {
        return new Typeface.Builder(c.getAssets(), nom).setFontVariationSettings("'wght' " + graisse).build();
    }

    /** La police choisie par le système, pour les titres ou pour le texte. */
    private static Typeface police(Context c, boolean grande, int graisse) {
        int i = c.getResources().getIdentifier(grande ? "config_headlineFontFamily" : "config_bodyFontFamily", "string", "android");
        String n = i == 0 ? "" : c.getString(i);
        return Typeface.create(Typeface.create(n.isEmpty() ? "sans-serif" : n, Typeface.NORMAL), graisse, false);
    }

    /** genre : 0 titre, 1 texte, 2 texte moyen, 3 texte fort. */
    static Typeface police(Context c, int genre) {
        if (titre == null && systeme) {
            titre = police(c, true, EXPRESSIF ? 700 : 500); texte = police(c, false, 400); moyen = police(c, false, 500); fort = police(c, false, 500);
        } else if (titre == null) {
            titre = police(c, "bricolage.ttf", EXPRESSIF ? 700 : 600); texte = police(c, "instrument.ttf", 400);
            moyen = police(c, "instrument.ttf", 500); fort = police(c, "instrument.ttf", 600);
        }
        return genre == 0 ? titre : genre == 1 ? texte : genre == 2 ? moyen : fort;
    }

    static TextView texte(Context c, CharSequence s, float taille, int couleur, int genre) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextColor(couleur); t.setTypeface(police(c, genre)); t.setIncludeFontPadding(false);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, taille < 30 ? taille * echelle : taille);
        return t;
    }

    static Drawable forme(Context c, int couleur, float rayon) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(couleur); g.setCornerRadius(dp(c, rayon));
        return g;
    }

    /** Le rang i sur n d'un groupe de boutons reliés : coins ronds aux deux bouts, et partout sur le choix pris. */
    static GradientDrawable reliee(Context c, int couleur, int i, int n, boolean pris, float rayon) {
        float r = dp(c, rayon), d = dp(c, 8), a = pris || i == 0 ? r : d, b = pris || i == n - 1 ? r : d;
        GradientDrawable g = new GradientDrawable();
        g.setColor(couleur); g.setCornerRadii(new float[] {a, a, b, b, b, b, a, a});
        return g;
    }

    static Drawable appui(Context c, int couleur, float rayon) {
        return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF & (couleur == ENCRE || couleur == SOLEIL ? 0x40000000 : -1)), forme(c, couleur, rayon), forme(c, -1, rayon));
    }

    static TextView bouton(Context c, String s, int fond, int encre, float haut, float taille, View.OnClickListener l) {
        TextView t = texte(c, s, taille, encre, 3);
        t.setGravity(Gravity.CENTER); t.setPadding(dp(c, haut * .45f), 0, dp(c, haut * .45f), 0);
        t.setMinHeight(dp(c, haut)); t.setHeight(dp(c, haut));
        t.setBackground(appui(c, fond, haut / 2)); t.setClickable(true); t.setFocusable(true); t.setOnClickListener(l);
        t.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i); i.setClassName("android.widget.Button");
            }
        });
        return t;
    }

    static void arrondir(View v, float rayon) {
        int r = dp(v.getContext(), rayon);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), r); }
        });
        v.setClipToOutline(true);
    }

    /** Montre la fenêtre : la touche Entrée du clavier vaut le bouton principal, et le clavier ne recouvre pas les boutons. */
    static void valider(android.app.AlertDialog a, android.widget.EditText e, int action) {
        e.setImeOptions(action | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setOnEditorActionListener((v, i, k) -> { a.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick(); return true; });
        a.getWindow().setGravity(android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL);
        android.view.WindowManager.LayoutParams p = a.getWindow().getAttributes();
        p.y = dp(e.getContext(), 24);
        a.getWindow().setAttributes(p);
        a.show();
    }

    /** L'icône de l'appli sans la forme du système : la vue la découpe ensuite en rond ou en carré. */
    static Bitmap pleine(Context c, Drawable d, int taille) {
        Bitmap b = Bitmap.createBitmap(taille, taille, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        if (d instanceof AdaptiveIconDrawable) {
            int m = taille / 4;
            Drawable[] l = {((AdaptiveIconDrawable) d).getBackground(), ((AdaptiveIconDrawable) d).getForeground()};
            for (Drawable x : l) if (x != null) { x.setBounds(-m, -m, taille + m, taille + m); x.draw(k); }
        } else {
            int m = taille / 7;
            k.drawColor(SURFACE); d.setBounds(m, m, taille - m, taille - m); d.draw(k);
        }
        return b;
    }

    static ImageView rond(Context c, float taille, String nom, View.OnClickListener l) {
        ImageView v = new ImageView(c);
        v.setContentDescription(nom); v.setTooltipText(null); v.setFocusable(true); v.setClickable(true); v.setOnClickListener(l);
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), null, forme(c, -1, taille / 2)));
        arrondir(v, taille / 2);
        return v;
    }

    static LinearLayout pile(Context c, boolean vertical) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(Context c, float w, float h, float gauche, float haut) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w < 0 ? (int) w : dp(c, w), h < 0 ? (int) h : dp(c, h));
        p.leftMargin = dp(c, gauche); p.topMargin = dp(c, haut);
        return p;
    }

    static FrameLayout.LayoutParams fp(int w, int h, int g) { return new FrameLayout.LayoutParams(w, h, g); }
    static final int M = ViewGroup.LayoutParams.MATCH_PARENT, W = ViewGroup.LayoutParams.WRAP_CONTENT;
}
