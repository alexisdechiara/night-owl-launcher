package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/** Le panneau « Personnaliser » : chaque choix s'applique tout de suite à l'accueil, visible à gauche. */
final class Perso extends FrameLayout {
    static final String[] CLES = {"dispo", "theme", "format", "carte", "tuile", "nomsApplis", "nomsTitres", "heure", "ronds.visibles", "ordre", "masquees", "ordreRangees", "rangeesMasquees",
        "texte", "forme", "dock", "dockAuto", "outilsBas", "batterie", "tourne", "direct", "paysage", "nuit", "soiree", "meteo", "ville", "ville.lat", "ville.lon", "ronds", "hero", "lundiz", "lundizHeure", "lundizImage", "nomsRangees", "logosTitres", "tags", "tuileLargeur", "packIcones", "veilleNuit", "nuitHeure", "nuitEncore", "fondImage", "fondMoment", "fondAnime", "de", "deLundi", "acces", "filtreAvant", "discord", "discordTitre", "discordSans", "discordNavigateurs", "discordNom", "discordDetails", "discordEtat", "discordImage", "discordBadge", "discordTemps", "discordStatut", "discordAmis", "discordAmi", "discordPile", "heroStyle", "accent", "date", "jour.0", "jour.1", "jour.2", "jour.3", "jour.4", "jour.5", "jour.6"};
    private final Home home;
    private final SharedPreferences r;
    private final ScrollView defile;
    private final LinearLayout corps;
    private final ImageView chevron;
    /** L'onglet ouvert et le plein écran survivent à la fermeture du panneau, pas à celle de l'appli. */
    private static int onglet;
    private static boolean plein;
    private static final int[] ICONES = {R.drawable.ic_palette, R.drawable.ic_image, R.drawable.ic_eclair, R.drawable.ic_applis, R.drawable.ic_lune, R.drawable.ic_lien};

    Perso(Home h, SharedPreferences reglages) {
        super(h);
        home = h; r = reglages;
        defile = new ScrollView(h);
        corps = Ui.pile(h, true);
        corps.setClickable(true);
        addView(corps, Ui.fp(cote(), Ui.M, Gravity.END));
        chevron = Ui.rond(h, 48, "", v -> agrandir());
        chevron.setBackgroundColor(Ui.CHOIX); chevron.setImageResource(R.drawable.ic_chevron); chevron.setColorFilter(Ui.ENCRE_CHOIX);
        int m = Ui.dp(h, 12);
        chevron.setPadding(m, m, m, m); chevron.setElevation(Ui.dp(h, 6));
        if (large() >= 700) addView(chevron, Ui.fp(Ui.dp(h, 48), Ui.dp(h, 48), Gravity.CENTER_VERTICAL)); else plein = false;
        remplir();
    }

    private int large() { return home.getResources().getConfiguration().screenWidthDp; }
    private int cote() { return plein ? Ui.M : Ui.dp(home, Math.min(500, large())); }

    /** Le panneau s'étire jusqu'à remplir l'écran, ou revient sur le côté. */
    private void agrandir() {
        int de = corps.getWidth(), entier = getWidth();
        plein = !plein;
        int vers = plein ? entier : cote();
        if (plein) remplir();
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(de, vers);
        a.setDuration(320); a.setInterpolator(new android.view.animation.PathInterpolator(.2f, 0, 0, 1));
        a.addUpdateListener(x -> { corps.getLayoutParams().width = (int) x.getAnimatedValue(); corps.requestLayout(); });
        a.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator x) { corps.getLayoutParams().width = cote(); remplir(); }
        });
        a.start();
    }

    private void ouvrir(int i) { onglet = i; remplir(); defile.post(() -> defile.scrollTo(0, 0)); }

    /** Le cadre autour des réglages : onglets en haut sur le côté, menu à gauche en plein écran. */
    private void cadre() {
        Context c = home;
        if (defile.getParent() != null) ((android.view.ViewGroup) defile.getParent()).removeView(defile);
        corps.removeAllViews();
        corps.setOrientation(plein ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        GradientDrawable bord = new GradientDrawable();
        float a = plein ? 0 : Ui.dp(c, 28);
        bord.setColor(Ui.FOND); bord.setCornerRadii(new float[] {a, a, 0, 0, 0, 0, a, a});
        corps.setBackground(bord);
        LinearLayout e = Ui.pile(c, false);
        e.setGravity(Gravity.CENTER_VERTICAL);
        e.setPadding(Ui.dp(c, 36), Ui.dp(c, 28), Ui.dp(c, 20), Ui.dp(c, 8));
        TextView t = Ui.texte(c, plein ? Mots.liste(R.array.onglets)[onglet] : Mots.de(R.string.personnaliser), 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        e.addView(Ui.bouton(c, Mots.de(R.string.termine), Ui.SOLEIL, Ui.FOND, 48, 18, v -> home.quitterPerso()));
        LinearLayout.LayoutParams reste = new LinearLayout.LayoutParams(Ui.M, 0, 1);
        if (!plein) {
            corps.addView(e);
            LinearLayout b = Ui.pile(c, false);
            b.setPadding(Ui.dp(c, 12), Ui.dp(c, 4), Ui.dp(c, 12), Ui.dp(c, 6));
            for (int i = 0; i < ICONES.length; i++) b.addView(ongletCourt(i), new LinearLayout.LayoutParams(0, Ui.W, 1));
            corps.addView(b);
            corps.addView(defile, reste);
        } else {
            LinearLayout g = Ui.pile(c, true);
            g.setPadding(Ui.dp(c, 20), Ui.dp(c, 28), Ui.dp(c, 28), Ui.dp(c, 28));
            TextView n = Ui.texte(c, Mots.de(R.string.personnaliser), 32, Ui.ENCRE, 0);
            n.setPadding(Ui.dp(c, 16), 0, 0, Ui.dp(c, 16));
            g.addView(n);
            for (int i = 0; i < ICONES.length; i++) g.addView(ongletLong(i), Ui.lp(c, Ui.M, Ui.W, 0, 6));
            ScrollView s = new ScrollView(c);
            s.addView(g);
            corps.addView(s, new LinearLayout.LayoutParams(Ui.dp(c, 380), Ui.M));
            LinearLayout d = Ui.pile(c, true);
            d.setBackgroundColor(Ui.FOND);
            d.addView(e); d.addView(defile, reste);
            corps.addView(d, new LinearLayout.LayoutParams(0, Ui.M, 1));
        }
        chevron.setContentDescription(plein ? Mots.de(R.string.panneau_cote) : Mots.de(R.string.panneau_plein));
        chevron.setBackgroundColor(Ui.CHOIX); chevron.setColorFilter(Ui.ENCRE_CHOIX);
        chevron.setRotation(plein ? 0 : 180); // il montre où va le bord du panneau
        FrameLayout.LayoutParams q = (FrameLayout.LayoutParams) chevron.getLayoutParams();
        if (q == null) return;
        q.gravity = Gravity.CENTER_VERTICAL | (plein ? Gravity.START : Gravity.END);
        q.leftMargin = plein ? Ui.dp(c, 380 - 24) : 0; q.rightMargin = plein ? 0 : cote() - Ui.dp(c, 24);
        chevron.setLayoutParams(q);
    }

    private ImageView icone(int i, boolean pris) {
        ImageView v = new ImageView(home);
        v.setImageResource(ICONES[i]); v.setColorFilter(pris ? Ui.ENCRE_CHOIX : Ui.DOUX);
        return v;
    }

    private View ongletCourt(int i) {
        boolean pris = i == onglet;
        LinearLayout b = Ui.pile(home, true);
        b.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView v = icone(i, pris);
        v.setPadding(0, Ui.dp(home, 5), 0, Ui.dp(home, 5));
        v.setBackground(Ui.appui(home, pris ? Ui.CHOIX : Ui.FOND, 17));
        b.addView(v, Ui.lp(home, 60, 34, 0, 6));
        TextView t = Ui.texte(home, Mots.liste(R.array.onglets_courts)[i], 14, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 2);
        t.setSingleLine();
        b.addView(t, Ui.lp(home, Ui.W, Ui.W, 0, 4));
        choisissable(b, Mots.de(R.string.onglet, Mots.liste(R.array.onglets)[i]), pris, x -> ouvrir(i));
        return b;
    }

    private View ongletLong(int i) {
        boolean pris = i == onglet;
        LinearLayout b = Ui.pile(home, false);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(Ui.dp(home, 18), Ui.dp(home, 13), Ui.dp(home, 14), Ui.dp(home, 13));
        b.setBackground(Ui.appui(home, pris ? Ui.CHOIX : Ui.FOND, 24));
        b.addView(icone(i, pris), Ui.lp(home, 26, 26, 0, 0));
        LinearLayout t = Ui.pile(home, true);
        t.addView(Ui.texte(home, Mots.liste(R.array.onglets)[i], 18, pris ? Ui.ENCRE_CHOIX : Ui.ENCRE, 2));
        t.addView(Ui.texte(home, Mots.liste(R.array.onglets_details)[i], 14, pris ? Ui.ENCRE_CHOIX : Ui.DOUX, 1));
        b.addView(t, Ui.lp(home, Ui.W, Ui.W, 18, 0));
        choisissable(b, Mots.de(R.string.onglet, Mots.liste(R.array.onglets)[i]), pris, x -> ouvrir(i));
        return b;
    }

    private void changer(SharedPreferences.Editor e) {
        e.apply();
        Nuit.replanifier();
        home.rebatir();
        remplir();
    }

    private void remplir() {
        int y = defile.getScrollY();
        Context c = home;
        cadre();
        defile.removeAllViews();
        LinearLayout p = Ui.pile(c, true);
        p.setPadding(Ui.dp(c, 20), 0, Ui.dp(c, plein ? 48 : 20), Ui.dp(c, 72));
        switch (onglet) {
            case 0: sectionDisposition(p); sectionCouleurs(p); sectionTextes(p); break;
            case 1: sectionGrandeImage(p); if (r.getBoolean("soireeCachee", false)) sectionLundiz(p); break;
            case 2: acces(p); sectionHaut(p); sectionBas(p); break;
            case 3: sectionApplis(p); sectionRangees(p); sectionFilms(p); break;
            case 4: sectionLit(p); sectionHeure(p); break;
            case 5: services(p); sectionVie(p); break;
            default: break;
        }
        cartes(p);
        defile.addView(p);
        defile.post(() -> defile.scrollTo(0, y));
    }

    private boolean suivi, actualise, nuitActive;

    /** La couleur de l'image a changé pendant que le panneau est ouvert. */
    void recolorer() { post(this::remplir); }

    private static final int[] PALETTE = {0xFF8AB4FF, 0xFF6FD6F2, 0xFF6FE0C5, 0xFF7FD992, 0xFFC3E267, 0xFFFFE066, 0xFFFFB35C, 0xFFFF9B7A, 0xFFFF8A80, 0xFFFF9BD2, 0xFFD3A0FF, 0xFFE4E4EA};

    private void couleurDuJour(int jour) {
        android.app.AlertDialog[] d = new android.app.AlertDialog[1];
        android.widget.GridLayout g = new android.widget.GridLayout(home);
        g.setColumnCount(6);
        g.setPadding(Ui.dp(home, 20), Ui.dp(home, 16), Ui.dp(home, 20), 0);
        for (int c : PALETTE) {
            View v = new View(home);
            v.setBackground(Ui.appui(home, c, 26));
            choisissable(v, Mots.de(R.string.couleur, Integer.toHexString(c & 0xFFFFFF)), false, x -> { d[0].dismiss(); changer(r.edit().putInt("jour." + jour, c)); });
            android.widget.GridLayout.LayoutParams q = new android.widget.GridLayout.LayoutParams();
            q.width = q.height = Ui.dp(home, 52); q.setMargins(Ui.dp(home, 6), Ui.dp(home, 6), Ui.dp(home, 6), Ui.dp(home, 6));
            g.addView(v, q);
        }
        d[0] = new android.app.AlertDialog.Builder(home).setTitle(Mots.de(R.string.couleur_du_jour, Mots.jour(jour, false))).setView(g)
            .setNeutralButton(Mots.de(R.string.couleur_origine), (x, w) -> changer(r.edit().remove("jour." + jour))).setNegativeButton(Mots.de(R.string.annuler), null).show();
    }

    // ---- Les sections, dans l'ordre des onglets

    private void sectionDisposition(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.disposition));
        String[][] d = {{"affiche", Mots.de(R.string.dispo_affiche)}, {"compacte", Mots.de(R.string.dispo_compacte)}, {"colonne", Mots.de(R.string.dispo_colonne)}, {"applis", Mots.de(R.string.dispo_applis)}};
        for (int i = 0; i < d.length; i += 2) {
            LinearLayout l = Ui.pile(c, false);
            for (int k = i; k < i + 2; k++) {
                LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
                q.leftMargin = k == i ? 0 : Ui.dp(c, 12);
                l.addView(disposition(d[k][0], d[k][1]), q);
            }
            p.addView(l, Ui.lp(c, Ui.M, Ui.W, 0, i == 0 ? 14 : 12));
        }
    }

    private void sectionGrandeImage(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.grande_image));
        if (home.dispo().equals("applis")) p.addView(Ui.texte(c, Mots.de(R.string.pas_de_grande_image), 16, Ui.DOUX, 1), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        String hero = r.getString("hero", "");
        String[] st = {"", "material", "carte"};
        choix(p, Mots.de(R.string.style), new String[] {Mots.de(R.string.hero_fondue), "Material", Mots.de(R.string.hero_carte)}, new String[] {"hero0", "hero3", "hero1"}, Math.max(0, java.util.Arrays.asList(st).indexOf(r.getString("heroStyle", ""))), i -> r.edit().putString("heroStyle", st[i]));
        String[] h = {"", "derniere", "fond"};
        choix(p, Mots.de(R.string.montrer), new String[] {Mots.de(R.string.hero_film), Mots.de(R.string.hero_derniere), Mots.de(R.string.hero_illustration)}, new String[] {"film", "reprise", "tableau"}, Math.max(0, java.util.Arrays.asList(h).indexOf(hero)), i -> r.edit().putString("hero", h[i]));
        if (hero.equals("fond")) fonds(p);
        if (hero.isEmpty()) oui(p, Mots.de(R.string.hero_tourne), "tourne", false);
        if (hero.equals("derniere") && !Suivi.actif(c)) {
            p.addView(Ui.texte(c, Mots.de(R.string.hero_suivi), 16, Ui.DOUX, 1), Ui.lp(c, Ui.W, Ui.W, 0, 14));
            p.addView(Ui.bouton(c, Mots.de(R.string.suivi_activer), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.expliquerSuivi()), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        }
    }

    private void sectionLundiz(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.lundiz_soiree));
        oui(p, Mots.de(R.string.lundiz_afficher), "lundiz", false);
        if (r.getBoolean("lundiz", false)) {
            int[] debuts = {18, 19, 20, 21};
            choix(p, Mots.de(R.string.a_partir_de), new String[] {Mots.heureRonde(18), Mots.heureRonde(19), Mots.heureRonde(20), Mots.heureRonde(21)}, new String[] {"h18", "h19", "h20", "h21"}, Math.max(0, Math.min(3, r.getInt("lundizHeure", 19) - 18)), i -> r.edit().putInt("lundizHeure", debuts[i]));
        }
        p.addView(Ui.texte(c, Mots.de(R.string.illustration), 18, Ui.ENCRE, 1), Ui.lp(c, Ui.W, Ui.W, 0, 18));
        int image = r.getInt("lundizImage", -1);
        List<View> w = new ArrayList<>();
        w.add(carte(new Picto.Des(c), Mots.de(R.string.au_hasard), image < 0, () -> changer(image < 0 ? r.edit().putInt("deLundi", r.getInt("deLundi", 0) + 1) : r.edit().remove("lundizImage"))));
        for (int i = 0; i < Home.LUNDIZ.length; i++) { int k = i; w.add(vignette("lundiz_" + Home.LUNDIZ[k], Mots.liste(R.array.lundiz_noms)[k], k == image, () -> changer(r.edit().putInt("lundizImage", k)))); }
        grille(p, w, 3);
        if (image < 0) aide(p, Mots.de(R.string.lundiz_hasard));
        p.addView(Ui.bouton(c, Mots.de(R.string.voir_apercu), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.apercuLundi()), Ui.lp(c, Ui.W, Ui.W, 0, 14));
    }

    private void sectionCouleurs(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.couleur_principale));
        String[] ac = {"", "jour", "image"};
        String accent = r.getString("accent", "");
        choix(p, Mots.de(R.string.couleur_suit), new String[] {Mots.de(R.string.suit_theme), Mots.de(R.string.suit_jour), Mots.de(R.string.suit_image)}, new String[] {"accent0", "accent1", "accent2"}, Math.max(0, java.util.Arrays.asList(ac).indexOf(accent)), i -> r.edit().putString("accent", ac[i]));
        if (accent.equals("jour")) {
            aide(p, Mots.de(R.string.couleur_jour_aide));
            LinearLayout js = Ui.pile(c, false);
            int ici = (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7;
            for (int i = 0; i < 7; i++) {
                int k = i;
                LinearLayout b = Ui.pile(c, true);
                b.setGravity(Gravity.CENTER_HORIZONTAL);
                View rond = new View(c);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL); g.setColor(Ui.jour(r, i + 2));
                if (i == ici) g.setStroke(Ui.dp(c, 4), Ui.ENCRE);
                rond.setBackground(g);
                b.addView(rond, Ui.lp(c, 44, 44, 0, 0));
                b.addView(Ui.texte(c, Mots.jour(i, true), 15, i == ici ? Ui.ENCRE : Ui.DOUX, i == ici ? 3 : 1), Ui.lp(c, Ui.W, Ui.W, 0, 6));
                choisissable(b, Mots.de(R.string.couleur_du_jour, Mots.jour(i, false)), i == ici, v -> couleurDuJour(k));
                js.addView(b, new LinearLayout.LayoutParams(0, Ui.W, 1));
            }
            p.addView(js, Ui.lp(c, Ui.M, Ui.W, 0, 14));
        }

        titre(p, Mots.de(R.string.theme));
        LinearLayout l = null;
        String theme = r.getString("theme", "android");
        for (int i = 0; i < Ui.THEMES.length; i++) {
            Object[] x = Ui.THEMES[i];
            if (i % 4 == 0) p.addView(l = Ui.pile(c, false), Ui.lp(c, Ui.M, Ui.W, 0, i == 0 ? 14 : 18));
            LinearLayout b = Ui.pile(c, true);
            b.setGravity(Gravity.CENTER_HORIZONTAL);
            boolean pris = x[0].equals(theme);
            View rond = new View(c);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {(int) x[3], (int) x[2]});
            g.setShape(GradientDrawable.OVAL);
            g.setStroke(Ui.dp(c, pris ? 4 : 2), (int) x[6] & (pris ? -1 : 0x80FFFFFF));
            rond.setBackground(g);
            b.addView(rond, Ui.lp(c, 52, 52, 0, 0));
            TextView n = Ui.texte(c, Mots.de((int) x[1]), 15, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 1);
            n.setSingleLine();
            b.addView(n, Ui.lp(c, Ui.W, Ui.W, 0, 8));
            choisissable(b, Mots.de(R.string.couleurs, Mots.de((int) x[1])), pris, v -> changer(r.edit().putString("theme", (String) x[0]))); radio(b, pris);
            l.addView(b, new LinearLayout.LayoutParams(0, Ui.W, 1));
        }
        // La dernière ligne garde l'alignement des autres.
        for (int i = Ui.THEMES.length; i % 4 != 0; i++) l.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
        choix(p, Mots.de(R.string.taille_texte), new String[] {Mots.de(R.string.normale), Mots.de(R.string.grande), Mots.de(R.string.tres_grande)}, new String[] {"aa0", "aa1", "aa2"}, r.getInt("texte", 0), i -> r.edit().putInt("texte", i));
    }

    private void sectionTextes(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.textes_afficher));
        oui(p, Mots.de(R.string.noms_applis), "nomsApplis", true);
        oui(p, Mots.de(R.string.noms_titres), "nomsTitres", true);
        oui(p, Mots.de(R.string.tags), "tags", true);
        oui(p, Mots.de(R.string.logos_titres), "logosTitres", true);
        oui(p, Mots.de(R.string.noms_rangees), "nomsRangees", true);
    }

    private void sectionLit(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.au_lit));
        aide(p, Mots.de(R.string.nocturne_aide));
        p.addView(Ui.bouton(home, Mots.de(R.string.nocturne_regler), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.reglageAndroid(android.provider.Settings.ACTION_NIGHT_DISPLAY_SETTINGS)), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (android.os.Build.MODEL.equals("Pixel C")) {
        aide(p, Mots.de(R.string.pixel_c_aide));
        p.addView(Ui.bouton(home, Mots.de(R.string.options_developpeurs), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.reglageAndroid(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        }
        int[] heures = {21, 22, 23, 0};
        int nuit = 2;
        for (int i = 0; i < 4; i++) if (heures[i] == r.getInt("nuit", 23)) nuit = i;
        choix(p, Mots.de(R.string.nuit_commence), new String[] {Mots.heureRonde(21), Mots.heureRonde(22), Mots.heureRonde(23), Mots.heureRonde(0)}, new String[] {"h21", "h22", "h23", "h0"}, nuit, i -> r.edit().putInt("nuit", heures[i]));
        oui(p, Mots.de(R.string.soiree_proposer), "soiree", true);
        bascule(p, Mots.de(R.string.encore_demander), r.getBoolean("veilleNuit", false), o -> {
            if (o && !Nuit.actif(home)) expliquerNuit();
            changer(r.edit().putBoolean("veilleNuit", o));
        });
        if (r.getBoolean("veilleNuit", false)) {
            nuitActive = Nuit.actif(home);
            int[] quand = {23, 0, 1, 2}, encore = {0, 30, 60};
            choix(p, Mots.de(R.string.demander_a), new String[] {Mots.heureRonde(23), Mots.heureRonde(0), Mots.heureRonde(1), Mots.heureRonde(2)}, new String[] {"h23", "h0", "h1", "h2"}, rang(quand, r.getInt("nuitHeure", 0)), i -> r.edit().putInt("nuitHeure", quand[i]));
            choix(p, Mots.de(R.string.redemander), new String[] {Mots.de(R.string.non), Mots.de(R.string.apres, Mots.duree(30)), Mots.de(R.string.apres, Mots.duree(60))}, new String[] {"non", "m30", "m60"}, rang(encore, r.getInt("nuitEncore", 0)), i -> r.edit().putInt("nuitEncore", encore[i]));
            aide(p, nuitActive ? Mots.de(R.string.encore_aide) : Mots.de(R.string.encore_autorisation));
            p.addView(Ui.bouton(c, nuitActive ? Mots.de(R.string.essayer) : Mots.de(R.string.donner_autorisation), nuitActive ? Ui.SURFACE : Ui.SOLEIL, nuitActive ? Ui.ENCRE : Ui.FOND, 48, 17, v -> {
                if (!nuitActive) expliquerNuit(); else if (!Nuit.essayer()) home.dire(Mots.de(R.string.service_demarre));
            }), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        }
        oui(p, Mots.de(R.string.paysage_garder), "paysage", false);
    }

    private void sectionFilms(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.films_series));
        choix(p, Mots.de(R.string.toucher_film), new String[] {Mots.de(R.string.voir_fiche), Mots.de(R.string.le_lancer)}, new String[] {"fiche", "lancer"}, r.getBoolean("direct", false) ? 1 : 0, i -> r.edit().putBoolean("direct", i == 1));
        choix(p, Mots.de(R.string.format), new String[] {Mots.de(R.string.paysage), Mots.de(R.string.affiche)}, new String[] {"paysage", "portrait"}, r.getString("format", "").equals("affiche") ? 1 : 0, i -> r.edit().putString("format", i == 1 ? "affiche" : "paysage"));
        choix(p, Mots.de(R.string.taille), new String[] {Mots.de(R.string.petite), Mots.de(R.string.moyenne), Mots.de(R.string.grande)}, new String[] {"carte0", "carte1", "carte2"}, r.getInt("carte", 1), i -> r.edit().putInt("carte", i));
    }

    private void sectionApplis(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.applis_streaming));
        boolean colonne = home.dispo().equals("colonne");
        if (!colonne) choix(p, Mots.de(R.string.taille_applis), new String[] {Mots.de(R.string.taille_adaptee), Mots.de(R.string.taille_fixe)}, new String[] {"largeur0", "largeur1"}, r.getBoolean("tuileLargeur", true) ? 0 : 1, i -> r.edit().putBoolean("tuileLargeur", i == 0));
        if (colonne || !r.getBoolean("tuileLargeur", true))
            choix(p, colonne ? Mots.de(R.string.taille_applis) : Mots.de(R.string.taille_choisie), new String[] {Mots.de(R.string.petite), Mots.de(R.string.moyenne), Mots.de(R.string.grande), Mots.de(R.string.tres_grande)}, new String[] {"tuile0", "tuile1", "tuile2", "tuile3"}, r.getInt("tuile", 1), i -> r.edit().putInt("tuile", i));
        choix(p, Mots.de(R.string.forme_logos), new String[] {Mots.de(R.string.arrondis), Mots.de(R.string.ronds), Mots.de(R.string.carres)}, new String[] {"forme0", "forme1", "forme2"}, r.getInt("forme", 0), i -> r.edit().putInt("forme", i));
        packs(p);
        List<String> cles = new ArrayList<>(), noms = new ArrayList<>();
        for (Plat x : home.plateformes()) { cles.add(x.cle); noms.add(home.nom(x)); }
        aide(p, Mots.de(R.string.applis_aide));
        liste(p, cles, noms, "ordre", k -> home.habiller(Plat.de(k).installe(c), Plat.de(k).nom), Collections.emptySet(), Mots.de(R.string.retirer), k -> home.retirer(Plat.de(k), () -> { home.rebatir(); remplir(); }));
        plateformes(p);
    }

    /** Le pack d'icônes : il habille toutes les applis de l'accueil, sauf celles dont l'icône a été choisie à la main. */
    private void packs(LinearLayout p) {
        java.util.Map<String, String> m = Pack.installes(home);
        m.keySet().removeAll(r.getStringSet("discretes", Collections.emptySet()));
        p.addView(Ui.texte(home, Mots.de(R.string.pack), 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
        if (m.isEmpty()) { aide(p, Mots.de(R.string.pack_aucun)); return; }
        String pris = Pack.choisi(r);
        LinearLayout l = Ui.pile(home, true);
        ligne(l, Mots.de(R.string.icones_origine), pris.isEmpty(), "");
        m.forEach((s, n) -> ligne(l, n, s.equals(pris), s));
        p.addView(l, Ui.lp(home, Ui.M, Ui.W, 0, 10));
        aide(p, Mots.de(R.string.pack_aide));
    }

    private void ligne(LinearLayout l, String nom, boolean pris, String pack) {
        LinearLayout b = Ui.pile(home, false);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinimumHeight(Ui.dp(home, 56));
        b.setPadding(Ui.dp(home, 14), Ui.dp(home, 6), Ui.dp(home, 14), Ui.dp(home, 6));
        b.setBackground(Ui.appui(home, pris ? Ui.CHOIX : Ui.SURFACE, 18));
        if (!pack.isEmpty()) {
            ImageView v = image(pack);
            Ui.arrondir(v, 10);
            b.addView(v, Ui.lp(home, 40, 40, 0, 0));
        }
        b.addView(Ui.texte(home, nom, 17, pris ? Ui.ENCRE_CHOIX : Ui.ENCRE, pris ? 3 : 1), Ui.lp(home, Ui.W, Ui.W, pack.isEmpty() ? 0 : 14, 0));
        choisissable(b, Mots.de(R.string.pack_nom, nom), pris, v -> { changer(r.edit().putString("packIcones", pack)); home.iconesChangees(); home.suivrePack(); });
        radio(b, pris);
        l.addView(b, Ui.lp(home, Ui.M, Ui.W, 0, l.getChildCount() == 0 ? 0 : 8));
    }

    private void sectionRangees(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.rangees));
        LinkedHashMap<String, String> m = home.nomsRangees();
        List<String> cles = new ArrayList<>(m.keySet()), noms = new ArrayList<>(m.values());
        aide(p, Mots.de(R.string.rangees_aide));
        Set<String> sans = new HashSet<>(r.getStringSet("rangeesMasquees", Collections.emptySet()));
        liste(p, cles, noms, "ordreRangees", k -> renommer(k, m.get(k)), sans, null, k -> {
            if (!sans.remove(k)) sans.add(k);
            changer(r.edit().putStringSet("rangeesMasquees", sans));
        });
    }

    private void sectionHaut(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.haut_ecran));
        oui(p, Mots.de(R.string.heure), "heure", true);
        oui(p, Mots.de(R.string.batterie), "batterie", true);
        oui(p, Mots.de(R.string.date), "date", true);
    }

    private void sectionBas(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.bas_ecran));
        oui(p, Mots.de(R.string.barre_montrer), "ronds.visibles", true);
        if (r.getBoolean("ronds.visibles", true)) {
            epingles(p);
            choix(p, Mots.de(R.string.taille), new String[] {Mots.de(R.string.petite), "Android", Mots.de(R.string.grande)}, new String[] {"dock0", "dock1", "dock2"}, r.getInt("dock", 1), i -> r.edit().putInt("dock", i));
            oui(p, Mots.de(R.string.barre_cacher), "dockAuto", false);
            oui(p, Mots.de(R.string.barre_acces), "outilsBas", false);
        }
    }

    private void sectionHeure(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.horloge));
        oui(p, Mots.de(R.string.meteo), "meteo", true);
        if (r.getBoolean("meteo", true)) p.addView(ligneOuvrir(Mots.de(R.string.ville_titre), r.getString("ville", "Paris"), v -> ville()), Ui.lp(c, Ui.M, Ui.W, 0, 6));
    }

    private void sectionVie(LinearLayout p) {
        Context c = home;
        titre(p, Mots.de(R.string.accueil_vie_privee));
        boolean defaut = home.parDefaut();
        service(p, null, Mots.de(R.string.accueil_defaut), defaut ? Mots.de(R.string.accueil_defaut_oui) : Mots.de(R.string.accueil_defaut_non), defaut ? Mots.de(R.string.changer) : Mots.de(R.string.definir), v -> home.choisirAccueil());
        service(p, null, Mots.de(R.string.historique), Mots.de(R.string.historique_detail), Mots.de(R.string.effacer), v -> home.effacerTout());
        if (home.aDesDiscretes()) service(p, null, Mots.de(R.string.applis_discretes), Mots.de(R.string.discretes_detail), Mots.de(R.string.ouvrir), v -> home.applisDiscretes());
        aide(p, Mots.de(R.string.sources));

        p.addView(Ui.bouton(c, Mots.de(R.string.reinitialiser), Ui.SURFACE, Ui.ENCRE, 52, 18, v ->
            new android.app.AlertDialog.Builder(c).setTitle(Mots.de(R.string.reinitialiser_question))
                .setMessage(Mots.de(R.string.reinitialiser_texte))
                .setPositiveButton(Mots.de(R.string.revenir), (dialogue, bouton) -> { SharedPreferences.Editor x = r.edit(); for (String k : CLES) x.remove(k); changer(x); home.iconesChangees(); home.suivrePack(); })
                .setNegativeButton(Mots.de(R.string.annuler), null).show()), Ui.lp(c, Ui.W, Ui.W, 0, 28));
        p.getChildAt(p.getChildCount() - 1).setTag("titre");
    }


    private static int rang(int[] l, int v) { for (int i = 0; i < l.length; i++) if (l[i] == v) return i; return 0; }

    private void expliquerNuit() {
        new android.app.AlertDialog.Builder(home).setTitle(Mots.de(R.string.encore_autoriser))
            .setMessage(Mots.de(R.string.encore_autoriser_texte, Mots.de(R.string.nuit)))
            .setPositiveButton(Mots.de(R.string.ouvrir_reglage), (d, w) -> home.startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton(Mots.de(R.string.annuler), null).show();
    }

    /** Au retour des réglages d'Android, l'état du suivi a pu changer. */
    @Override public void onWindowFocusChanged(boolean ici) {
        super.onWindowFocusChanged(ici);
        if (ici && (suivi != Suivi.actif(home) || r.getBoolean("veilleNuit", false) && nuitActive != Nuit.actif(home))) remplir();
    }

    /**
     * Ce que l'accueil sait de chaque service : appli installée et catalogue reçu. Android ne laisse aucune appli voir
     * les comptes ouverts dans une autre, donc le compte est noté à la main.
     */
    private void services(LinearLayout p) {
        Context c = home;
        Catalogue k = Catalogue.de(c);
        titre(p, Mots.de(R.string.services_connexions));
        aide(p, Mots.de(R.string.services_aide));
        suivi = Suivi.actif(c);
        service(p, null, Mots.de(R.string.catalogues), actualise ? Mots.de(R.string.catalogues_en_cours) : k.date() == 0 ? Mots.de(R.string.catalogues_jamais) : Mots.de(R.string.catalogues_recus, Mots.jourEtHeure(k.date())), Mots.de(R.string.actualiser), v -> {
            if (actualise) return;
            actualise = true; remplir();
            k.forcer(bien -> {
                actualise = false;
                if (!isAttachedToWindow()) return;
                home.dire(bien ? Mots.de(R.string.catalogues_a_jour) : Mots.de(R.string.catalogues_injoignables));
                home.rebatir(); remplir();
            });
        });
        p.addView(ligneInterrupteur(c, Mots.de(R.string.suivi_lectures), Mots.de(suivi ? R.string.suivi_oui : R.string.suivi_non), suivi, o -> {
            // Seul Android peut l'accorder ou le retirer : l'interrupteur garde l'état réel jusqu'au retour des réglages.
            home.expliquerSuivi(); remplir();
        }), Ui.lp(c, Ui.M, Ui.W, 0, 8));
        List<Plat> absentes = new ArrayList<>(), ici = home.plateformes();
        Set<String> retirees = Plat.retirees(r);
        for (Plat x : home.ordre()) {
            if (x.installe(c) == null && !x.ajoutee() && !retirees.contains(x.cle)) absentes.add(x);
            if (!ici.contains(x)) continue;
            int n = k.de(x).size(), d = 0;
            for (Titre t : k.de(x)) if (!t.lien.isEmpty()) d++;
            String s = x.catalogue == null ? Mots.de(R.string.installee_simple)
                : k.echecs.contains(x.cle) ? Mots.de(R.string.installee_injoignable)
                : n == 0 ? Mots.de(R.string.installee_attente)
                : d == 0 ? Mots.nombre(R.plurals.installee_titres, n, n)
                : Mots.de(R.string.avec_lien, Mots.nombre(R.plurals.installee_titres, n, n), d);
            boolean ok = r.getBoolean("compte." + x.cle, false);
            String nom = home.nom(x);
            LinearLayout e = service(p, x, nom, ok ? Mots.de(R.string.connecte) + " · " + s : s, null, null);
            e.addView(interrupteurSeul(c, Mots.de(R.string.compte) + " " + nom, ok, o -> changer(r.edit().putBoolean("compte." + x.cle, o))));
        }
        if (absentes.isEmpty()) return;
        titre(p, Mots.de(R.string.services_autres));
        aide(p, Mots.de(R.string.services_autres_aide));
        for (Plat x : absentes) service(p, x, x.nom, Mots.de(x.catalogue == null ? R.string.sans_recommandations : R.string.avec_recommandations, idee(x)), Mots.de(R.string.installer), v -> home.magasin(x.paquets[0]));
    }

    /** Une ligne qui ouvre une fenêtre : la valeur actuelle sous le nom, un chevron à droite. */
    private View ligneOuvrir(String nom, String valeur, View.OnClickListener suite) {
        LinearLayout l = Ui.pile(home, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(home, 72));
        l.setTag(Groupe.LIGNE);
        LinearLayout t = Ui.pile(home, true);
        t.addView(Ui.texte(home, nom, 18, Ui.ENCRE, 1));
        t.addView(Ui.texte(home, valeur, 15, Ui.DOUX, 1), Ui.lp(home, Ui.W, Ui.W, 0, 3));
        l.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        ImageView v = new ImageView(home);
        v.setImageResource(R.drawable.ic_chevron); v.setColorFilter(Ui.DOUX);
        l.addView(v, Ui.lp(home, 24, 24, 16, 0));
        l.setBackground(Ui.appui(home, Ui.CARTE, 12));
        choisissable(l, nom + ", " + valeur, false, suite);
        return l;
    }

    private LinearLayout service(LinearLayout p, Plat x, String nom, String etat, String bouton, View.OnClickListener l) {
        LinearLayout e = Ui.pile(home, false);
        e.setTag(Groupe.LIGNE);
        e.setGravity(Gravity.CENTER_VERTICAL);
        e.setMinimumHeight(Ui.dp(home, 72));
        if (x != null) {
            e.addView(home.carre(x, 48, 11));
            if (x.installe(home) != null) { e.setClickable(true); e.setFocusable(true); e.setContentDescription(Mots.de(R.string.ouvrir_nom, nom, etat)); e.setOnClickListener(v -> x.ouvrir(home, null)); }
        }
        LinearLayout t = Ui.pile(home, true);
        t.setPadding(x == null ? 0 : Ui.dp(home, 14), 0, Ui.dp(home, 12), 0);
        t.addView(Ui.texte(home, nom, 18, Ui.ENCRE, 2));
        t.addView(Ui.texte(home, etat, 15, Ui.DOUX, 1));
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        if (bouton != null) {
            TextView b = Ui.bouton(home, bouton, Ui.SURFACE, Ui.ENCRE, 48, 16, l);
            b.setPadding(Ui.dp(home, 16), 0, Ui.dp(home, 16), 0);
            b.setContentDescription(bouton + " " + nom);
            e.addView(b);
        }
        p.addView(e, Ui.lp(home, Ui.M, Ui.W, 0, 16));
        return e;
    }

    private void titre(LinearLayout p, String s) {
        TextView t = Ui.texte(home, s, 17, Ui.SOLEIL, 2);
        t.setTag("titre"); t.setPadding(Ui.dp(home, 16), 0, 0, Ui.dp(home, 4));
        t.setAccessibilityHeading(true);
        p.addView(t, Ui.lp(home, Ui.W, Ui.W, 0, 28));
    }

    /** Range les réglages de chaque titre dans une carte arrondie, comme les réglages d'Android. */
    private void cartes(LinearLayout p) {
        List<View> v = new ArrayList<>();
        for (int i = 0; i < p.getChildCount(); i++) v.add(p.getChildAt(i));
        p.removeAllViews();
        LinearLayout carte = null;
        boolean debut = true;
        for (View x : v) {
            if (debut || "titre".equals(x.getTag())) { debut = false; carte = null; p.addView(x); continue; }
            if (carte == null) {
                carte = new Groupe(home);
                carte.setPadding(Ui.dp(home, 16), Ui.dp(home, 4), Ui.dp(home, 16), Ui.dp(home, 16));
                p.addView(carte, Ui.lp(home, Ui.M, Ui.W, 0, 8));
            }
            carte.addView(x);
        }
    }

    private void aide(LinearLayout p, String s) { p.addView(Ui.texte(home, s, 16, Ui.DOUX, 1), Ui.lp(home, Ui.W, Ui.W, 0, 14)); }

    private void renommer(String cle, String nom) {
        android.widget.EditText e = new android.widget.EditText(home);
        e.setSingleLine(); e.setText(nom); e.setSelectAllOnFocus(true); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        FrameLayout f = new FrameLayout(home);
        f.setPadding(Ui.dp(home, 20), Ui.dp(home, 8), Ui.dp(home, 20), 0);
        f.addView(e);
        new android.app.AlertDialog.Builder(home).setTitle(Mots.de(R.string.rangee_nom)).setView(f)
            .setPositiveButton(Mots.de(R.string.enregistrer), (d, w) -> {
                String s = e.getText().toString().trim();
                changer(s.isEmpty() ? r.edit().remove("rangee." + cle) : r.edit().putString("rangee." + cle, s));
            })
            .setNeutralButton(Mots.de(R.string.nom_origine), (d, w) -> changer(r.edit().remove("rangee." + cle)))
            .setNegativeButton(Mots.de(R.string.annuler), null).show();
    }

    private static void choisissable(View v, String nom, boolean pris, View.OnClickListener l) {
        v.setContentDescription(nom); v.setSelected(pris); v.setClickable(true); v.setFocusable(true); v.setOnClickListener(l);
    }

    /** Un choix parmi plusieurs : TalkBack l'annonce comme un bouton radio, coché ou non. */
    static void radio(View v, boolean pris) {
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View w, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(w, i); i.setClassName("android.widget.RadioButton"); i.setCheckable(true); i.setChecked(pris); i.setSelected(false);
            }
        });
    }

    private final java.util.Map<Integer, android.graphics.Bitmap> vignettes = new java.util.HashMap<>();

    /** Une illustration en petit, à la lumière du moment : la moitié droite, où se passe la scène. */
    private View vignette(String scene, String nom, boolean pris, Runnable choisir) {
        ImageView v = new ImageView(home);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setImageBitmap(vignettes.computeIfAbsent(Tableau.vignette(home, r, scene), k -> {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inSampleSize = 4; o.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
            android.graphics.Bitmap g = android.graphics.BitmapFactory.decodeResource(getResources(), k, o);
            int d = g.getWidth() * 9 / 20;
            return android.graphics.Bitmap.createBitmap(g, d, 0, g.getWidth() - d, g.getHeight());
        }));
        return carte(v, nom, pris, choisir);
    }

    private View carte(View v, String nom, boolean pris, Runnable choisir) {
        LinearLayout b = Ui.pile(home, true);
        Ui.arrondir(v, 14);
        if (pris) {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(Ui.dp(home, 14)); g.setStroke(Ui.dp(home, 4), Ui.SOLEIL);
            v.setForeground(g);
        }
        b.addView(v, Ui.lp(home, Ui.M, plein ? 130 : large() < 600 ? 72 : 84, 0, 0));
        b.addView(Ui.texte(home, nom, 16, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 1), Ui.lp(home, Ui.W, Ui.W, 0, 8));
        choisissable(b, Mots.de(R.string.illustration_nom, nom), pris, x -> choisir.run()); radio(b, pris);
        return b;
    }

    /** Les accès rapides : ceux du haut se rangent en les faisant glisser, ceux d'en dessous s'ajoutent. */
    private void acces(LinearLayout p) {
        List<String> pris = home.accesChoisis();
        titre(p, Mots.de(R.string.acces_affiches));
        aide(p, Mots.de(R.string.acces_aide));
        android.widget.GridLayout haut = boutons(p);
        for (String c : pris) {
            View b = acces(haut, c, true, () -> {
                if (c.equals("regler")) { home.dire(Mots.de(R.string.acces_reste)); return; }
                List<String> l = new ArrayList<>(pris); l.remove(c);
                changer(r.edit().putString("acces", String.join(",", l)));
            });
            Glisser.marquer(b, c);
            b.setOnLongClickListener(v -> {
                Glisser.Prise g = new Glisser.Prise();
                g.rang = haut;
                g.ordre = k -> post(() -> changer(r.edit().putString("acces", String.join(",", k))));
                return home.glisser().prendre(b, g);
            });
        }
        if (pris.size() == Home.ACCES.length) return;
        titre(p, Mots.de(R.string.a_ajouter));
        android.widget.GridLayout bas = boutons(p);
        for (String c : Home.ACCES) if (!pris.contains(c)) acces(bas, c, false, () -> {
            List<String> l = new ArrayList<>(pris); l.add(Math.max(0, l.indexOf("regler")), c);
            changer(r.edit().putString("acces", String.join(",", l)));
        });
    }

    private android.widget.GridLayout boutons(LinearLayout p) {
        android.widget.GridLayout g = new android.widget.GridLayout(home);
        g.setColumnCount(plein ? 6 : 4);
        p.addView(g, Ui.lp(home, Ui.M, Ui.W, 0, 8));
        return g;
    }

    private View acces(android.widget.GridLayout g, String c, boolean pris, Runnable toucher) {
        Home.Acces a = home.acces(c);
        ImageView v = new ImageView(home);
        v.setImageResource(a.icone); v.setColorFilter(pris ? Ui.ENCRE_CHOIX : Ui.ENCRE);
        int m = Ui.dp(home, 17);
        v.setPadding(m, m, m, m); v.setBackground(Ui.appui(home, pris ? Ui.CHOIX : Ui.SURFACE, 30));
        return bouton(g, v, a.court, pris, c.equals("regler"), toucher);
    }

    /** Une image ronde, son nom et la pastille qui l'ajoute ou la retire. */
    private View bouton(android.widget.GridLayout g, View v, String nom, boolean pris, boolean fixe, Runnable toucher) {
        LinearLayout b = Ui.pile(home, true);
        b.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout f = new FrameLayout(home);
        f.addView(v, Ui.fp(Ui.dp(home, 60), Ui.dp(home, 60), Gravity.CENTER));
        if (!fixe) {
            TextView s = Ui.texte(home, pris ? "−" : "+", 16, pris ? Ui.ENCRE : Ui.FOND, 3);
            s.setGravity(Gravity.CENTER); s.setBackground(Ui.forme(home, pris ? Ui.SURFACE : Ui.SOLEIL, 11)); s.setIncludeFontPadding(false);
            f.addView(s, Ui.fp(Ui.dp(home, 22), Ui.dp(home, 22), Gravity.TOP | Gravity.END));
        }
        b.addView(f, Ui.lp(home, 66, 66, 0, 10));
        TextView t = Ui.texte(home, nom, 14, Ui.ENCRE, 1);
        t.setGravity(Gravity.CENTER); t.setMaxLines(2); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.addView(t, Ui.lp(home, Ui.W, 38, 0, 6));
        choisissable(b, Mots.de(pris ? R.string.retirer : R.string.ajouter) + " " + nom, false, x -> toucher.run());
        android.widget.GridLayout.LayoutParams q = new android.widget.GridLayout.LayoutParams(android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED), android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f));
        q.width = 0;
        g.addView(b, q);
        return b;
    }

    private static boolean toutesApplis;

    /** Les applis de la barre du bas : les ranger, en retirer, en ajouter. */
    private boolean toutesPlateformes;

    /** Ajouter une appli quelconque à la rangée des plateformes, ou remettre une de celles qu'on a retirées. */
    private void plateformes(LinearLayout p) {
        Set<String> prises = new HashSet<>();
        for (Plat x : home.plateformes()) prises.add(x.installe(home));
        LinkedHashMap<String, String> libres = home.applis();
        // Une web app masquée avec une version précédente n'est pas dans la liste des applis.
        for (Plat x : home.ordre()) { String s = x.installe(home); if (s != null && Site.est(s)) libres.put(s, home.nom(x)); }
        libres.keySet().removeAll(prises);
        LinearLayout deux = Ui.pile(home, false);
        deux.addView(Ui.bouton(home, toutesPlateformes ? Mots.de(R.string.liste_fermer) : Mots.de(R.string.plateforme_ajouter), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { toutesPlateformes = !toutesPlateformes; remplir(); }));
        deux.addView(Ui.bouton(home, Mots.de(R.string.web_ajouter), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.ajouterSite()), Ui.lp(home, Ui.W, Ui.W, 12, 0));
        p.addView(deux, Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (!toutesPlateformes) return;
        aide(p, Mots.de(R.string.plateforme_aide));
        android.widget.GridLayout t = boutons(p);
        libres.forEach((s, n) -> bouton(t, image(s), n, false, false, () -> { home.ajouterPlateforme(s); home.dire(Mots.de(R.string.sur_accueil, n)); home.rebatir(); remplir(); }));
    }

    private static String idee(Plat x) {
        switch (x.cle) {
            case "arte": return Mots.de(R.string.idee_arte);
            case "m6": return Mots.de(R.string.idee_m6);
            case "pluto": return Mots.de(R.string.idee_pluto);
            case "kick": return Mots.de(R.string.idee_kick);
            case "plex": return Mots.de(R.string.idee_plex);
            case "jellyfin": return Mots.de(R.string.idee_jellyfin);
            case "rakuten": return Mots.de(R.string.idee_rakuten);
            case "mubi": return Mots.de(R.string.idee_mubi);
            case "apple": case "paramount": return Mots.de(R.string.idee_abonnement);
            default: return Mots.de(R.string.pas_installee);
        }
    }

    private void epingles(LinearLayout p) {
        java.util.Map<String, String> noms = home.applis();
        List<String> pris = home.listeRonds();
        p.addView(Ui.texte(home, Mots.de(R.string.applis_epinglees), 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
        aide(p, Mots.de(R.string.epingles_aide));
        android.widget.GridLayout g = boutons(p);
        for (String s : pris) if (noms.containsKey(s)) {
            View b = bouton(g, image(s), noms.get(s), true, false, () -> { List<String> l = new ArrayList<>(pris); l.remove(s); changer(r.edit().putString("ronds", String.join(",", l))); });
            Glisser.marquer(b, s);
            b.setOnLongClickListener(v -> {
                Glisser.Prise q = new Glisser.Prise();
                q.rang = g;
                q.ordre = k -> post(() -> changer(r.edit().putString("ronds", String.join(",", Glisser.fusion(pris, k)))));
                return home.glisser().prendre(b, q);
            });
        }
        p.addView(Ui.bouton(home, toutesApplis ? Mots.de(R.string.liste_fermer) : Mots.de(R.string.applis_ajouter), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { toutesApplis = !toutesApplis; remplir(); }), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (toutesApplis) {
            android.widget.GridLayout t = boutons(p);
            noms.forEach((s, n) -> { if (!pris.contains(s)) bouton(t, image(s), n, false, false, () -> { List<String> l = new ArrayList<>(pris); l.add(s); changer(r.edit().putString("ronds", String.join(",", l))); }); });
        }
        aide(p, Mots.de(R.string.barre_android_aide));
        if (home.natif()) p.addView(Ui.bouton(home, Mots.de(R.string.barre_android), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.barreNative()), Ui.lp(home, Ui.W, Ui.W, 0, 12));
    }

    private ImageView image(String s) {
        ImageView v = new ImageView(home);
        try { v.setImageBitmap(home.icone(s)); } catch (android.content.pm.PackageManager.NameNotFoundException e) { /* désinstallée entre-temps */ }
        Ui.arrondir(v, 30);
        return v;
    }

    /** Des cartes à toucher avec un dessin : le choix se reconnaît sans lire. */
    private void choix(LinearLayout p, String nom, String[] noms, String[] dessins, int pris, Edition e) {
        p.addView(Ui.texte(home, nom, 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
        LinearLayout l = Ui.pile(home, false);
        for (int i = 0; i < noms.length; i++) {
            int x = i;
            boolean oui = i == pris;
            LinearLayout b = Ui.pile(home, true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(Ui.dp(home, 4), Ui.dp(home, 10), Ui.dp(home, 4), Ui.dp(home, 8));
            b.setBackground(Ui.appui(home, oui ? Ui.CHOIX : Ui.SURFACE, 18));
            if (Ui.EXPRESSIF) b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x40FFFFFF), Ui.reliee(home, oui ? Ui.CHOIX : Ui.SURFACE, i, noms.length, oui, 24), Ui.reliee(home, -1, i, noms.length, oui, 24)));
            if (oui) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(Ui.dp(home, Ui.EXPRESSIF ? 24 : 18)); g.setStroke(Ui.dp(home, 2.5f), Ui.SOLEIL); b.setForeground(g); }
            if (dessins[i].startsWith("appli:")) {
                ImageView v = new ImageView(home);
                try { v.setImageBitmap(home.icone(dessins[i].substring(6))); } catch (android.content.pm.PackageManager.NameNotFoundException z) { /* désinstallée : le nom suffit */ }
                Ui.arrondir(v, 11);
                b.addView(v, Ui.lp(home, 48, 48, 0, 0));
            } else b.addView(new Picto(home, dessins[i], oui), Ui.lp(home, Ui.M, 48, 0, 0));
            TextView t = Ui.texte(home, noms[i], 15, oui ? Ui.ENCRE_CHOIX : Ui.ENCRE, oui ? 3 : 1);
            t.setGravity(Gravity.CENTER); t.setMaxLines(2);
            b.addView(t, Ui.lp(home, Ui.M, 40, 0, 4));
            choisissable(b, nom + " " + noms[i], oui, v -> changer(e.pour(x))); radio(b, oui);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i == 0 ? 0 : Ui.dp(home, Ui.EXPRESSIF ? 2 : 8);
            l.addView(b, q);
        }
        p.addView(l, Ui.lp(home, Ui.M, Ui.W, 0, 10));
    }

    private void grille(LinearLayout p, List<View> l, int parLigne) {
        LinearLayout w = null;
        for (int i = 0; i < l.size() || i % parLigne != 0; i++) {
            if (i % parLigne == 0) p.addView(w = Ui.pile(home, false), Ui.lp(home, Ui.M, Ui.W, 0, 12));
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i % parLigne == 0 ? 0 : Ui.dp(home, 10);
            // Une ligne incomplète garde des cases vides : toutes les cartes ont la même taille.
            w.addView(i < l.size() ? l.get(i) : new View(home), q);
        }
    }

    /** Le choix du fond : ciel qui suit l'heure, surprise du jour ou une illustration, rangée par thème. */
    private void fonds(LinearLayout p) {
        String s = r.getString("fondImage", "");
        List<View> t0 = new ArrayList<>();
        Ciel ciel = new Ciel(home);
        t0.add(carte(ciel, Mots.de(R.string.le_ciel), s.isEmpty(), () -> changer(r.edit().putString("fondImage", ""))));
        t0.add(carte(new Picto.Des(home), Mots.de(R.string.au_hasard), s.equals("jour"), () -> changer(s.equals("jour") ? r.edit().putInt("de", r.getInt("de", 0) + 1) : r.edit().putString("fondImage", "jour"))));
        grille(p, t0, 3);
        if (s.equals("jour")) aide(p, Mots.de(R.string.fond_hasard));
        String[] themes = Mots.liste(R.array.fonds_themes);
        for (int t = 0; t < themes.length; t++) {
            p.addView(Ui.texte(home, themes[t], 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
            List<View> l = new ArrayList<>();
            for (int i = 3 * t; i < 3 * t + 3; i++) { String k = Home.FONDS_CLES[i]; l.add(vignette("fond_" + k, Mots.liste(R.array.fonds_noms)[i], k.equals(s), () -> changer(r.edit().putString("fondImage", k)))); }
            grille(p, l, 3);
        }
        String m = r.getString("fondMoment", "");
        if (!s.isEmpty()) choix(p, Mots.de(R.string.lumiere), new String[] {Mots.de(R.string.selon_soleil), Mots.de(R.string.jour), Mots.de(R.string.nuit_moment)}, new String[] {"soleillune", "soleil", "lune"}, m.equals("jour") ? 1 : m.equals("nuit") ? 2 : 0, i -> r.edit().putString("fondMoment", i == 0 ? "" : i == 1 ? "jour" : "nuit"));
        oui(p, Mots.de(R.string.fond_anime), "fondAnime", true);
    }

    private View disposition(String cle, String nom) {
        boolean pris = home.dispo().equals(cle);
        LinearLayout b = Ui.pile(home, true);
        b.addView(new Croquis(home, cle, pris), Ui.lp(home, Ui.M, 116, 0, 0));
        b.addView(Ui.texte(home, nom, 17, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 1), Ui.lp(home, Ui.W, Ui.W, 0, 8));
        choisissable(b, Mots.de(R.string.disposition_nom, nom), pris, v -> changer(r.edit().putString("dispo", cle))); radio(b, pris);
        return b;
    }

    private interface Edition { SharedPreferences.Editor pour(int i); }

    private void oui(LinearLayout p, String nom, String cle, boolean defaut) {
        bascule(p, nom, r.getBoolean(cle, defaut), o -> changer(r.edit().putBoolean(cle, o)));
    }

    /** Une ligne avec un interrupteur ; toute la ligne se touche. Il ne bascule pas seul : suite change le réglage et refait la page, ou annule. */
    private void bascule(LinearLayout p, String nom, boolean oui, java.util.function.Consumer<Boolean> suite) { p.addView(ligneInterrupteur(home, nom, oui, suite), Ui.lp(home, Ui.M, Ui.W, 0, 6)); }

    static View ligneInterrupteur(Context home, String nom, boolean oui, java.util.function.Consumer<Boolean> suite) { return ligneInterrupteur(home, nom, null, oui, suite); }

    /** etat : une ligne d'explication sous le nom, ou null. */
    static View ligneInterrupteur(Context home, String nom, String etat, boolean oui, java.util.function.Consumer<Boolean> suite) {
        LinearLayout l = Ui.pile(home, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(home, etat == null ? 56 : 72));
        l.setTag(Groupe.LIGNE);
        LinearLayout t = Ui.pile(home, true);
        t.setPadding(0, 0, Ui.dp(home, 16), 0);
        t.addView(Ui.texte(home, nom, 18, Ui.ENCRE, 1));
        if (etat != null) t.addView(Ui.texte(home, etat, 15, Ui.DOUX, 1), Ui.lp(home, Ui.W, Ui.W, 0, 3));
        l.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        l.setBackground(Ui.appui(home, Ui.CARTE, 12));
        return basculable(l, new Interrupteur(home, nom, oui), 52, etat == null ? nom : nom + ", " + etat, suite);
    }

    /** L'interrupteur seul, pour une ligne qui fait déjà autre chose quand on la touche. Le trait sépare les deux zones. */
    static View interrupteurSeul(Context home, String nom, boolean oui, java.util.function.Consumer<Boolean> suite) {
        LinearLayout l = Ui.pile(home, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(home, 48));
        View trait = new View(home);
        trait.setBackgroundColor(Ui.DOUX & 0xFFFFFF | 0x40000000);
        l.addView(trait, Ui.lp(home, 1, 32, 0, 0));
        return basculable(l, new Interrupteur(home, nom, oui), 68, nom, suite);
    }

    private static View basculable(LinearLayout l, Interrupteur i, float large, String lu, java.util.function.Consumer<Boolean> suite) {
        // Le dessin garde 52 dp ; le reste de la largeur éloigne l'interrupteur du trait.
        l.addView(i, Ui.lp(l.getContext(), 52, 32, large - 52, 0));
        l.setClickable(true); l.setFocusable(true); l.setContentDescription(lu);
        l.setOnClickListener(v -> { i.toucher(); suite.accept(!i.oui); });
        l.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo n) {
                super.onInitializeAccessibilityNodeInfo(v, n); n.setClassName("android.widget.Switch"); n.setCheckable(true); n.setChecked(i.oui);
            }
        });
        return l;
    }

    /** L'interrupteur de Material 3, aux couleurs du thème. Le pouce glisse, et grossit sous le doigt. */
    private static final class Interrupteur extends View {
        /** Un réglage refait la page : le nouvel interrupteur part de la position de celui qu'on vient de toucher. */
        private static String touche;
        private static long quand;
        private static boolean versOui;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.animation.ArgbEvaluator teinte = new android.animation.ArgbEvaluator();
        private final String nom;
        private final boolean oui;
        private boolean appuye;
        /** De 0, éteint, à 1, allumé. */
        private float place;

        Interrupteur(Context c, String nom, boolean oui) {
            super(c);
            this.nom = nom; this.oui = oui; place = oui ? 1 : 0;
            setDuplicateParentStateEnabled(true);
            if (nom.equals(touche) && android.os.SystemClock.uptimeMillis() - quand < 300) { touche = null; if (oui == versOui) { place = oui ? 0 : 1; glisser(); } }
        }

        void toucher() { touche = nom; versOui = !oui; quand = android.os.SystemClock.uptimeMillis(); }

        private void glisser() {
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(place, oui ? 1 : 0);
            // Expressive : le pouce dépasse un peu sa place, puis y revient, comme sur un ressort.
            a.setDuration(Ui.EXPRESSIF ? 350 : 200);
            a.setInterpolator(Ui.EXPRESSIF ? new android.view.animation.OvershootInterpolator(1.2f) : new android.view.animation.PathInterpolator(.2f, 0, 0, 1));
            a.addUpdateListener(x -> { place = (float) x.getAnimatedValue(); invalidate(); });
            a.start();
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            boolean a = false;
            for (int e : getDrawableState()) a |= e == android.R.attr.state_pressed;
            if (a != appuye) { appuye = a; invalidate(); }
        }

        private int entre(int non, int oui) { return (int) teinte.evaluate(Math.max(0, Math.min(1, place)), non, oui); }

        @Override protected void onDraw(Canvas k) {
            float l = getWidth(), h = getHeight(), u = h / 32f;
            p.setStyle(Paint.Style.FILL); p.setColor(entre(Ui.SURFACE, Ui.SOLEIL));
            k.drawRoundRect(0, 0, l, h, h / 2, h / 2, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setColor(entre(Ui.DOUX, Ui.SOLEIL));
            k.drawRoundRect(u, u, l - u, h - u, h / 2 - u, h / 2 - u, p);
            p.setStyle(Paint.Style.FILL); p.setColor(entre(Ui.DOUX, Ui.FOND));
            float x = h / 2 + (l - h) * place;
            k.drawCircle(x, h / 2, (appuye ? 14 : Ui.EXPRESSIF ? 12 : 8 + 4 * place) * u, p);
            if (place < .5f) {
                if (!Ui.EXPRESSIF) return;
                p.setColor(Ui.SURFACE); p.setAlpha((int) (255 * Math.min(1, 1 - place * 2)));
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setStrokeCap(Paint.Cap.ROUND);
                float d = 3.5f * u;
                k.drawLine(x - d, h / 2 - d, x + d, h / 2 + d, p); k.drawLine(x - d, h / 2 + d, x + d, h / 2 - d, p);
                p.setAlpha(255);
                return;
            }
            p.setColor(Ui.SOLEIL); p.setAlpha((int) (255 * Math.min(1, place * 2 - 1)));
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setStrokeCap(Paint.Cap.ROUND);
            k.drawLine(x - 4.5f * u, h / 2 + .3f * u, x - 1.5f * u, h / 2 + 3.3f * u, p); k.drawLine(x - 1.5f * u, h / 2 + 3.3f * u, x + 4.8f * u, h / 2 - 3.2f * u, p);
            p.setAlpha(255);
        }
    }

    private void ville() {
        android.widget.EditText e = new android.widget.EditText(home);
        e.setSingleLine(); e.setHint(Mots.de(R.string.ville_nom)); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout f = new FrameLayout(home);
        f.setPadding(Ui.dp(home, 20), Ui.dp(home, 8), Ui.dp(home, 20), 0);
        f.addView(e);
        new android.app.AlertDialog.Builder(home).setTitle(Mots.de(R.string.ville_titre)).setView(f)
            .setPositiveButton(Mots.de(R.string.chercher), (d, w) -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) new Thread(() -> chercher(s)).start(); })
            .setNegativeButton(Mots.de(R.string.annuler), null).show();
    }

    private void chercher(String s) {
        String erreur;
        try {
            org.json.JSONArray a = new org.json.JSONObject(Catalogue.lire("https://geocoding-api.open-meteo.com/v1/search?count=1&language=" + Mots.langue() + "&name=" + android.net.Uri.encode(s), null)).optJSONArray("results");
            if (a != null && a.length() > 0) {
                org.json.JSONObject o = a.getJSONObject(0);
                SharedPreferences.Editor x = r.edit().putString("ville", o.getString("name")).putString("ville.lat", o.getString("latitude")).putString("ville.lon", o.getString("longitude"));
                home.runOnUiThread(() -> { x.apply(); if (isAttachedToWindow()) remplir(); });
                return;
            }
            erreur = Mots.de(R.string.ville_aucune, s);
        } catch (Exception e) { erreur = Mots.de(R.string.recherche_echec); }
        String m = erreur;
        home.runOnUiThread(() -> android.widget.Toast.makeText(home, m, android.widget.Toast.LENGTH_LONG).show());
    }

    /** Ordre et visibilité : on attrape la poignée pour déplacer ; TalkBack garde « Monter » et « Descendre ». verbe nomme le bouton de droite ; null y met un interrupteur. */
    private void liste(LinearLayout p, List<String> cles, List<String> noms, String ordre, java.util.function.Consumer<String> toucher, Set<String> sans, String verbe, java.util.function.Consumer<String> basculer) {
        LinearLayout b = Ui.pile(home, true);
        for (int i = 0; i < cles.size(); i++) {
            String cle = cles.get(i), nom = noms.get(i);
            boolean cache = sans.contains(cle);
            int x = i;
            LinearLayout l = Ui.pile(home, false);
            l.setGravity(Gravity.CENTER_VERTICAL);
            TextView t = Ui.texte(home, nom, 18, cache ? Ui.DOUX : Ui.ENCRE, 1);
            t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            l.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
            Glisser.marquer(l, cle);
            l.setOnClickListener(v -> toucher.accept(cle));
            l.setOnLongClickListener(v -> attraper(l, b, ordre));
            l.addView(poignee(nom, l, b, cles, x, ordre), 0, Ui.lp(home, 48, 48, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).leftMargin = Ui.dp(home, 8);
            if (verbe == null) l.addView(interrupteurSeul(home, nom, !cache, o -> basculer.accept(cle)), Ui.lp(home, Ui.W, Ui.W, 10, 0));
            else {
                TextView o = Ui.bouton(home, verbe, Ui.SURFACE, Ui.ENCRE, 48, 16, v -> basculer.accept(cle));
                o.setPadding(0, 0, 0, 0); o.setContentDescription(verbe + " " + nom);
                l.addView(o, Ui.lp(home, 100, Ui.W, 10, 0));
            }
            b.addView(l, Ui.lp(home, Ui.M, Ui.W, 0, i == 0 ? 0 : 8));
        }
        p.addView(b, Ui.lp(home, Ui.M, Ui.W, 0, 16));
    }

    private boolean attraper(View l, LinearLayout b, String ordre) {
        Glisser.Prise g = new Glisser.Prise();
        g.rang = b;
        // Après la fin du geste : changer() refait la page.
        g.ordre = k -> post(() -> changer(r.edit().putString(ordre, String.join(",", k))));
        return home.glisser().prendre(l, g);
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private View poignee(String nom, View l, LinearLayout b, List<String> cles, int x, String ordre) {
        ImageView v = new ImageView(home);
        v.setImageResource(R.drawable.ic_poignee); v.setColorFilter(Ui.DOUX);
        v.setContentDescription(Mots.de(R.string.deplacer, nom)); v.setFocusable(true);
        int m = Ui.dp(home, 12);
        v.setPadding(0, m, m * 2, m);
        v.setOnTouchListener((w, e) -> e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && attraper(l, b, ordre));
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View w, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(w, i);
                if (x > 0) i.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.monter, Mots.de(R.string.monter_action)));
                if (x < cles.size() - 1) i.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.descendre, Mots.de(R.string.descendre_action)));
            }
            @Override public boolean performAccessibilityAction(View w, int a, android.os.Bundle z) {
                if (a == R.id.monter && x > 0) { deplacer(cles, x, x - 1, ordre); return true; }
                if (a == R.id.descendre && x < cles.size() - 1) { deplacer(cles, x, x + 1, ordre); return true; }
                return super.performAccessibilityAction(w, a, z);
            }
        });
        return v;
    }

    private void deplacer(List<String> l, int a, int b, String cle) {
        List<String> n = new ArrayList<>(l);
        Collections.swap(n, a, b);
        changer(r.edit().putString(cle, String.join(",", n)));
    }

    /** Petit dessin de la disposition. */
    private static final class Croquis extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String cle;
        private final boolean pris;

        Croquis(Context c, String cle, boolean pris) { super(c); this.cle = cle; this.pris = pris; }

        private void bloc(Canvas k, float x, float y, float l, float h, int couleur) {
            float u = getWidth() / 100f, v = getHeight() / 62f, a = Ui.dp(getContext(), 3);
            p.setStyle(Paint.Style.FILL); p.setColor(couleur);
            k.drawRoundRect(x * u, y * v, (x + l) * u, (y + h) * v, a, a, p);
        }

        @Override protected void onDraw(Canvas k) {
            int clair = Ui.DOUX, fonce = Ui.DOUX & 0xFFFFFF | 0x59000000;
            float e = Ui.dp(getContext(), pris ? 3 : 1), a = Ui.dp(getContext(), 14);
            p.setStyle(Paint.Style.FILL); p.setColor(Ui.SURFACE);
            k.drawRoundRect(e, e, getWidth() - e, getHeight() - e, a, a, p);
            switch (cle) {
                case "colonne":
                    for (int i = 0; i < 5; i++) bloc(k, 7, 8 + i * 9.6f, 6, 7, clair);
                    bloc(k, 19, 8, 73, 26, fonce);
                    for (int i = 0; i < 4; i++) bloc(k, 19 + i * 18.7f, 40, 17, 14, fonce);
                    break;
                case "applis":
                    for (int i = 0; i < 10; i++) bloc(k, 8 + i % 5 * 17.3f, 8 + i / 5 * 15, 15, 12, clair);
                    for (int i = 0; i < 4; i++) bloc(k, 8 + i * 21.5f, 41, 19.5f, 13, fonce);
                    break;
                default:
                    boolean petit = cle.equals("compacte");
                    float h = petit ? 15 : 27;
                    bloc(k, 8, 8, 84, h, fonce);
                    for (int i = 0; i < 8; i++) bloc(k, 8 + i * 9, 11 + h, 7, 5.5f, clair);
                    for (int j = 0; j < (petit ? 2 : 1); j++) for (int i = 0; i < 4; i++) bloc(k, 8 + i * 21.5f, 20 + h + j * 11.5f, 19.5f, petit ? 9 : 8, fonce);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(e); p.setColor(pris ? Ui.SOLEIL : Ui.DOUX & 0xFFFFFF | 0x40000000);
            k.drawRoundRect(e, e, getWidth() - e, getHeight() - e, a, a, p);
        }
    }
}
