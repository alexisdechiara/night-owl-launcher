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
    private static final String[] ONGLETS = {"Apparence", "Grande image", "Accès rapides", "Applis et rangées", "Au lit", "Services"},
        COURTS = {"Style", "Image", "Accès", "Applis", "Au lit", "Services"},
        DETAILS = {"Disposition, couleurs, textes", "Films, ciel, illustrations", "Boutons du haut et barre du bas", "Ordre, noms, icônes et tailles", "Éclairage, veille, horloge", "Connexions et vie privée"};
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
        TextView t = Ui.texte(c, plein ? ONGLETS[onglet] : "Personnaliser", 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        e.addView(Ui.bouton(c, "Terminé", Ui.SOLEIL, Ui.FOND, 48, 18, v -> home.quitterPerso()));
        LinearLayout.LayoutParams reste = new LinearLayout.LayoutParams(Ui.M, 0, 1);
        if (!plein) {
            corps.addView(e);
            LinearLayout b = Ui.pile(c, false);
            b.setPadding(Ui.dp(c, 12), Ui.dp(c, 4), Ui.dp(c, 12), Ui.dp(c, 6));
            for (int i = 0; i < ONGLETS.length; i++) b.addView(ongletCourt(i), new LinearLayout.LayoutParams(0, Ui.W, 1));
            corps.addView(b);
            corps.addView(defile, reste);
        } else {
            LinearLayout g = Ui.pile(c, true);
            g.setPadding(Ui.dp(c, 20), Ui.dp(c, 28), Ui.dp(c, 28), Ui.dp(c, 28));
            TextView n = Ui.texte(c, "Personnaliser", 32, Ui.ENCRE, 0);
            n.setPadding(Ui.dp(c, 16), 0, 0, Ui.dp(c, 16));
            g.addView(n);
            for (int i = 0; i < ONGLETS.length; i++) g.addView(ongletLong(i), Ui.lp(c, Ui.M, Ui.W, 0, 6));
            ScrollView s = new ScrollView(c);
            s.addView(g);
            corps.addView(s, new LinearLayout.LayoutParams(Ui.dp(c, 380), Ui.M));
            LinearLayout d = Ui.pile(c, true);
            d.setBackgroundColor(Ui.FOND);
            d.addView(e); d.addView(defile, reste);
            corps.addView(d, new LinearLayout.LayoutParams(0, Ui.M, 1));
        }
        chevron.setContentDescription(plein ? "Revenir au panneau sur le côté" : "Ouvrir les paramètres en plein écran");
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
        TextView t = Ui.texte(home, COURTS[i], 14, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 2);
        t.setSingleLine();
        b.addView(t, Ui.lp(home, Ui.W, Ui.W, 0, 4));
        choisissable(b, "Onglet " + ONGLETS[i], pris, x -> ouvrir(i));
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
        t.addView(Ui.texte(home, ONGLETS[i], 18, pris ? Ui.ENCRE_CHOIX : Ui.ENCRE, 2));
        t.addView(Ui.texte(home, DETAILS[i], 14, pris ? Ui.ENCRE_CHOIX : Ui.DOUX, 1));
        b.addView(t, Ui.lp(home, Ui.W, Ui.W, 18, 0));
        choisissable(b, "Onglet " + ONGLETS[i], pris, x -> ouvrir(i));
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
            choisissable(v, "Couleur " + Integer.toHexString(c & 0xFFFFFF), false, x -> { d[0].dismiss(); changer(r.edit().putInt("jour." + jour, c)); });
            android.widget.GridLayout.LayoutParams q = new android.widget.GridLayout.LayoutParams();
            q.width = q.height = Ui.dp(home, 52); q.setMargins(Ui.dp(home, 6), Ui.dp(home, 6), Ui.dp(home, 6), Ui.dp(home, 6));
            g.addView(v, q);
        }
        d[0] = new android.app.AlertDialog.Builder(home).setTitle("Couleur du " + new String[] {"lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche"}[jour]).setView(g)
            .setNeutralButton("Couleur d'origine", (x, w) -> changer(r.edit().remove("jour." + jour))).setNegativeButton("Annuler", null).show();
    }

    // ---- Les sections, dans l'ordre des onglets

    private void sectionDisposition(LinearLayout p) {
        Context c = home;
        titre(p, "Disposition");
        String[][] d = {{"affiche", "Grande affiche"}, {"compacte", "Compacte"}, {"colonne", "Colonne"}, {"applis", "Applis d'abord"}};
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
        titre(p, "Grande image");
        if (home.dispo().equals("applis")) p.addView(Ui.texte(c, "« Applis d'abord » n'a pas de grande image.", 16, Ui.DOUX, 1), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        String hero = r.getString("hero", "");
        String[] st = {"", "material", "carte"};
        choix(p, "Style", new String[] {"Fondue", "Material", "Carte"}, new String[] {"hero0", "hero3", "hero1"}, Math.max(0, java.util.Arrays.asList(st).indexOf(r.getString("heroStyle", ""))), i -> r.edit().putString("heroStyle", st[i]));
        String[] h = {"", "derniere", "fond"};
        choix(p, "Montrer", new String[] {"Un film conseillé", "Ma dernière lecture", "Une illustration"}, new String[] {"film", "reprise", "tableau"}, Math.max(0, java.util.Arrays.asList(h).indexOf(hero)), i -> r.edit().putString("hero", h[i]));
        if (hero.equals("fond")) fonds(p);
        if (hero.isEmpty()) oui(p, "En changer chaque minute", "tourne", false);
        if (hero.equals("derniere") && !Suivi.actif(c)) {
            p.addView(Ui.texte(c, "L'accueil connaît les films lancés d'ici. Pour ceux lancés dans les applis, il faut activer le suivi.", 16, Ui.DOUX, 1), Ui.lp(c, Ui.W, Ui.W, 0, 14));
            p.addView(Ui.bouton(c, "Activer le suivi", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.expliquerSuivi()), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        }
    }

    private void sectionLundiz(LinearLayout p) {
        Context c = home;
        titre(p, "Soirée Lundiz");
        oui(p, "L'afficher le lundi soir", "lundiz", false);
        if (r.getBoolean("lundiz", false)) {
            int[] debuts = {18, 19, 20, 21};
            choix(p, "À partir de", new String[] {"18 h", "19 h", "20 h", "21 h"}, new String[] {"h18", "h19", "h20", "h21"}, Math.max(0, Math.min(3, r.getInt("lundizHeure", 19) - 18)), i -> r.edit().putInt("lundizHeure", debuts[i]));
        }
        p.addView(Ui.texte(c, "Illustration", 18, Ui.ENCRE, 1), Ui.lp(c, Ui.W, Ui.W, 0, 18));
        int image = r.getInt("lundizImage", -1);
        List<View> w = new ArrayList<>();
        w.add(carte(new Picto.Des(c), "Au hasard", image < 0, () -> changer(image < 0 ? r.edit().putInt("deLundi", r.getInt("deLundi", 0) + 1) : r.edit().remove("lundizImage"))));
        for (int i = 0; i < Home.LUNDIZ.length; i++) { int k = i; w.add(vignette("lundiz_" + Home.LUNDIZ[k], Home.LUNDIZ_NOMS[k], k == image, () -> changer(r.edit().putInt("lundizImage", k)))); }
        grille(p, w, 3);
        if (image < 0) aide(p, "Une différente chaque lundi. Retouche les dés pour en tirer une autre.");
        p.addView(Ui.bouton(c, "Voir l'aperçu", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.apercuLundi()), Ui.lp(c, Ui.W, Ui.W, 0, 14));
    }

    private void sectionCouleurs(LinearLayout p) {
        Context c = home;
        titre(p, "Couleur principale");
        String[] ac = {"", "jour", "image"};
        String accent = r.getString("accent", "");
        choix(p, "La couleur suit", new String[] {"Le thème", "Le jour", "La grande image"}, new String[] {"accent0", "accent1", "accent2"}, Math.max(0, java.util.Arrays.asList(ac).indexOf(accent)), i -> r.edit().putString("accent", ac[i]));
        if (accent.equals("jour")) {
            aide(p, "Touche un jour pour changer sa couleur.");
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
                b.addView(Ui.texte(c, Ui.JOURS[i], 15, i == ici ? Ui.ENCRE : Ui.DOUX, i == ici ? 3 : 1), Ui.lp(c, Ui.W, Ui.W, 0, 6));
                choisissable(b, "Couleur de " + Ui.JOURS[i], i == ici, v -> couleurDuJour(k));
                js.addView(b, new LinearLayout.LayoutParams(0, Ui.W, 1));
            }
            p.addView(js, Ui.lp(c, Ui.M, Ui.W, 0, 14));
        }

        titre(p, "Thème");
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
            TextView n = Ui.texte(c, (String) x[1], 15, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 1);
            n.setSingleLine();
            b.addView(n, Ui.lp(c, Ui.W, Ui.W, 0, 8));
            choisissable(b, "Couleurs " + x[1], pris, v -> changer(r.edit().putString("theme", (String) x[0])));
            l.addView(b, new LinearLayout.LayoutParams(0, Ui.W, 1));
        }
        // La dernière ligne garde l'alignement des autres.
        for (int i = Ui.THEMES.length; i % 4 != 0; i++) l.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
        choix(p, "Taille du texte", new String[] {"Normale", "Grande", "Très grande"}, new String[] {"aa0", "aa1", "aa2"}, r.getInt("texte", 0), i -> r.edit().putInt("texte", i));
    }

    private void sectionTextes(LinearLayout p) {
        Context c = home;
        titre(p, "Textes à afficher");
        oui(p, "Noms des applis", "nomsApplis", true);
        oui(p, "Titres des films et séries", "nomsTitres", true);
        oui(p, "Tags : genre, épisode", "tags", true);
        oui(p, "Logo de la plateforme sur les images", "logosTitres", true);
        oui(p, "Noms des rangées", "nomsRangees", true);
    }

    private void sectionLit(LinearLayout p) {
        Context c = home;
        titre(p, "Au lit");
        aide(p, "L'éclairage nocturne d'Android réchauffe tout l'écran, vidéos comprises. Ses horaires et sa force se règlent dans Android.");
        p.addView(Ui.bouton(home, "Régler l'éclairage nocturne", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.reglageAndroid(android.provider.Settings.ACTION_NIGHT_DISPLAY_SETTINGS)), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (android.os.Build.MODEL.equals("Pixel C")) {
        aide(p, "Sur la Pixel C, il n'agit que si « Désactiver les superpositions matérielles » est activé dans les options pour les développeurs. Android l'oublie à chaque redémarrage.");
        p.addView(Ui.bouton(home, "Options pour les développeurs", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.reglageAndroid(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        }
        int[] heures = {21, 22, 23, 0};
        int nuit = 2;
        for (int i = 0; i < 4; i++) if (heures[i] == r.getInt("nuit", 23)) nuit = i;
        choix(p, "La nuit commence à", new String[] {"21 h", "22 h", "23 h", "Minuit"}, new String[] {"h21", "h22", "h23", "h0"}, nuit, i -> r.edit().putInt("nuit", heures[i]));
        oui(p, "Proposer d'arrêter après un épisode, la nuit", "soiree", true);
        bascule(p, "Demander si je regarde encore", r.getBoolean("veilleNuit", false), o -> {
            if (o && !Nuit.actif(home)) expliquerNuit();
            changer(r.edit().putBoolean("veilleNuit", o));
        });
        if (r.getBoolean("veilleNuit", false)) {
            nuitActive = Nuit.actif(home);
            int[] quand = {23, 0, 1, 2}, encore = {0, 30, 60};
            choix(p, "Demander à", new String[] {"23 h", "Minuit", "1 h", "2 h"}, new String[] {"h23", "h0", "h1", "h2"}, rang(quand, r.getInt("nuitHeure", 0)), i -> r.edit().putInt("nuitHeure", quand[i]));
            choix(p, "Si je réponds oui, redemander", new String[] {"Non", "30 min après", "1 h après"}, new String[] {"non", "m30", "m60"}, rang(encore, r.getInt("nuitEncore", 0)), i -> r.edit().putInt("nuitEncore", encore[i]));
            aide(p, nuitActive ? "Sans réponse en une minute : pause et veille." : "Il manque l'autorisation d'Android pour afficher la question et éteindre l'écran.");
            p.addView(Ui.bouton(c, nuitActive ? "Essayer maintenant" : "Donner l'autorisation", nuitActive ? Ui.SURFACE : Ui.SOLEIL, nuitActive ? Ui.ENCRE : Ui.FOND, 48, 17, v -> {
                if (!nuitActive) expliquerNuit(); else if (!Nuit.essayer()) home.dire("Le service démarre, réessaie dans un instant.");
            }), Ui.lp(c, Ui.W, Ui.W, 0, 12));
        }
        oui(p, "Garder l'accueil en paysage, même allongé", "paysage", false);
    }

    private void sectionFilms(LinearLayout p) {
        Context c = home;
        titre(p, "Films et séries");
        choix(p, "Toucher un film", new String[] {"Voir la fiche", "Le lancer"}, new String[] {"fiche", "lancer"}, r.getBoolean("direct", false) ? 1 : 0, i -> r.edit().putBoolean("direct", i == 1));
        choix(p, "Format", new String[] {"Paysage", "Affiche"}, new String[] {"paysage", "portrait"}, r.getString("format", "").equals("affiche") ? 1 : 0, i -> r.edit().putString("format", i == 1 ? "affiche" : "paysage"));
        choix(p, "Taille", new String[] {"Petite", "Moyenne", "Grande"}, new String[] {"carte0", "carte1", "carte2"}, r.getInt("carte", 1), i -> r.edit().putInt("carte", i));
    }

    private void sectionApplis(LinearLayout p) {
        Context c = home;
        titre(p, "Applis de streaming");
        boolean colonne = home.dispo().equals("colonne");
        if (!colonne) choix(p, "Taille des applis", new String[] {"Adaptée à la largeur", "Taille fixe"}, new String[] {"largeur0", "largeur1"}, r.getBoolean("tuileLargeur", true) ? 0 : 1, i -> r.edit().putBoolean("tuileLargeur", i == 0));
        if (colonne || !r.getBoolean("tuileLargeur", true))
            choix(p, colonne ? "Taille des applis" : "Taille choisie", new String[] {"Petite", "Moyenne", "Grande", "Très grande"}, new String[] {"tuile0", "tuile1", "tuile2", "tuile3"}, r.getInt("tuile", 1), i -> r.edit().putInt("tuile", i));
        choix(p, "Forme des logos", new String[] {"Arrondis", "Ronds", "Carrés"}, new String[] {"forme0", "forme1", "forme2"}, r.getInt("forme", 0), i -> r.edit().putInt("forme", i));
        packs(p);
        List<String> cles = new ArrayList<>(), noms = new ArrayList<>();
        for (Plat x : home.plateformes()) { cles.add(x.cle); noms.add(home.nom(x)); }
        aide(p, "Touche un nom pour changer le nom ou l'icône.");
        liste(p, cles, noms, "ordre", k -> home.habiller(Plat.de(k).installe(c), Plat.de(k).nom), Collections.emptySet(), "Retirer", k -> home.retirer(Plat.de(k), () -> { home.rebatir(); remplir(); }));
        plateformes(p);
    }

    /** Le pack d'icônes : il habille toutes les applis de l'accueil, sauf celles dont l'icône a été choisie à la main. */
    private void packs(LinearLayout p) {
        java.util.Map<String, String> m = Pack.installes(home);
        m.keySet().removeAll(r.getStringSet("discretes", Collections.emptySet()));
        p.addView(Ui.texte(home, "Pack d'icônes", 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
        if (m.isEmpty()) { aide(p, "Aucun pack installé. Installe un pack compatible Nova ou ADW depuis ton magasin d'applis, il apparaîtra ici."); return; }
        String pris = Pack.choisi(r);
        LinearLayout l = Ui.pile(home, true);
        ligne(l, "Icônes d'origine", pris.isEmpty(), "");
        m.forEach((s, n) -> ligne(l, n, s.equals(pris), s));
        p.addView(l, Ui.lp(home, Ui.M, Ui.W, 0, 10));
        aide(p, "Une appli que le pack ne connaît pas garde son icône. Une icône choisie à la main passe toujours avant.");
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
        choisissable(b, "Pack d'icônes : " + nom, pris, v -> { changer(r.edit().putString("packIcones", pack)); home.iconesChangees(); home.suivrePack(); });
        l.addView(b, Ui.lp(home, Ui.M, Ui.W, 0, l.getChildCount() == 0 ? 0 : 8));
    }

    private void sectionRangees(LinearLayout p) {
        Context c = home;
        titre(p, "Rangées");
        LinkedHashMap<String, String> m = home.nomsRangees();
        List<String> cles = new ArrayList<>(m.keySet()), noms = new ArrayList<>(m.values());
        aide(p, "Touche un nom pour le changer.");
        Set<String> sans = new HashSet<>(r.getStringSet("rangeesMasquees", Collections.emptySet()));
        liste(p, cles, noms, "ordreRangees", k -> renommer(k, m.get(k)), sans, "Masquer", k -> {
            if (!sans.remove(k)) sans.add(k);
            changer(r.edit().putStringSet("rangeesMasquees", sans));
        });
    }

    private void sectionHaut(LinearLayout p) {
        Context c = home;
        titre(p, "En haut de l'écran");
        oui(p, "Heure", "heure", true);
        oui(p, "Batterie", "batterie", true);
        oui(p, "Date", "date", true);
    }

    private void sectionBas(LinearLayout p) {
        Context c = home;
        titre(p, "En bas de l'écran");
        oui(p, "Barre des applis épinglées", "ronds.visibles", true);
        if (r.getBoolean("ronds.visibles", true)) {
            epingles(p);
            choix(p, "Taille", new String[] {"Petite", "Android", "Grande"}, new String[] {"dock0", "dock1", "dock2"}, r.getInt("dock", 1), i -> r.edit().putInt("dock", i));
            oui(p, "La cacher en descendant dans les films", "dockAuto", false);
            oui(p, "Y mettre les accès rapides", "outilsBas", false);
        }
    }

    private void sectionHeure(LinearLayout p) {
        Context c = home;
        titre(p, "Horloge");
        oui(p, "Météo", "meteo", true);
        if (r.getBoolean("meteo", true)) p.addView(Ui.bouton(c, "Ville : " + r.getString("ville", "Paris"), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> ville()), Ui.lp(c, Ui.W, Ui.W, 0, 12));
    }

    private void sectionVie(LinearLayout p) {
        Context c = home;
        titre(p, "Accueil et vie privée");
        boolean defaut = home.parDefaut();
        service(p, null, "Accueil par défaut", defaut ? "Cette appli est ton accueil" : "Android ouvre encore l'ancien accueil", defaut ? "Changer" : "Définir", false, v -> home.choisirAccueil());
        service(p, null, "Historique et liste", "« Reprendre », « Ma liste » et titres exclus", "Effacer", false, v -> home.effacerTout());
        if (home.aDesDiscretes()) service(p, null, "Applis discrètes", "Demande le code de la tablette", "Ouvrir", false, v -> home.applisDiscretes());
        aide(p, "Titres : OmniCatalogs, Streaming Catalogs, Cinemeta et Wikidata. Météo : Open-Meteo. Logos cherchés : App Store.");

        p.addView(Ui.bouton(c, "Revenir à l'accueil d'origine", Ui.SURFACE, Ui.ENCRE, 52, 18, v ->
            new android.app.AlertDialog.Builder(c).setTitle("Revenir à l'accueil d'origine ?")
                .setMessage("Tous les choix de ce panneau et les applis de la barre du bas reprennent leur valeur de départ. Ton historique et ta liste restent.")
                .setPositiveButton("Revenir", (dialogue, bouton) -> { SharedPreferences.Editor x = r.edit(); for (String k : CLES) x.remove(k); changer(x); home.iconesChangees(); home.suivrePack(); })
                .setNegativeButton("Annuler", null).show()), Ui.lp(c, Ui.W, Ui.W, 0, 28));
        p.getChildAt(p.getChildCount() - 1).setTag("titre");
    }


    private static int rang(int[] l, int v) { for (int i = 0; i < l.length; i++) if (l[i] == v) return i; return 0; }

    private void expliquerNuit() {
        new android.app.AlertDialog.Builder(home).setTitle("Autoriser la veille de nuit")
            .setMessage("Dans la liste qui s'ouvre, touche « Night Owl : veille de nuit », puis active-la. Android l'annonce comme un accès large. L'accueil s'en sert seulement pour afficher la question par-dessus la vidéo et éteindre l'écran. Il ne demande pas à lire l'écran.")
            .setPositiveButton("Ouvrir le réglage", (d, w) -> home.startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton("Annuler", null).show();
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
        titre(p, "Services et connexions");
        aide(p, "Touche un service pour l'ouvrir et t'y connecter. Android cache les comptes des autres applis : touche « Compte » pour noter où tu en es.");
        java.text.DateFormat h = new java.text.SimpleDateFormat("EEEE HH:mm", java.util.Locale.FRANCE);
        suivi = Suivi.actif(c);
        service(p, null, "Catalogues des films", actualise ? "Actualisation en cours" : k.date() == 0 ? "Jamais reçus" : "Reçus " + h.format(new java.util.Date(k.date())), "Actualiser", false, v -> {
            if (actualise) return;
            actualise = true; remplir();
            k.forcer(bien -> {
                actualise = false;
                if (!isAttachedToWindow()) return;
                home.dire(bien ? "Catalogues à jour." : "Catalogues injoignables. Vérifie le Wi-Fi.");
                home.rebatir(); remplir();
            });
        });
        service(p, null, "Suivi des lectures", suivi ? "Voit le titre en cours dans tes applis" : "Ne voit que les films lancés d'ici", suivi ? "Activé" : "Activer", suivi, v -> home.expliquerSuivi());
        List<Plat> absentes = new ArrayList<>(), ici = home.plateformes();
        Set<String> retirees = Plat.retirees(r);
        for (Plat x : home.ordre()) {
            if (x.installe(c) == null && !x.ajoutee() && !retirees.contains(x.cle)) absentes.add(x);
            if (!ici.contains(x)) continue;
            int n = k.de(x).size(), d = 0;
            for (Titre t : k.de(x)) if (!t.lien.isEmpty()) d++;
            String s = x.catalogue == null ? "Installée, ouverture simple"
                : k.echecs.contains(x.cle) ? "Installée, catalogue injoignable"
                : n == 0 ? "Installée, catalogue pas encore reçu"
                : "Installée, " + n + " titres" + (d > 0 ? ", " + d + " avec lien direct" : "");
            boolean ok = r.getBoolean("compte." + x.cle, false);
            service(p, x, home.nom(x), s, ok ? "Connecté" : "Compte ?", ok, v -> changer(r.edit().putBoolean("compte." + x.cle, !ok)));
        }
        if (absentes.isEmpty()) return;
        titre(p, "Autres services à installer");
        aide(p, "« Installer » ouvre la fiche dans ton magasin d'applis. Une fois installée, l'appli arrive toute seule sur l'accueil.");
        for (Plat x : absentes) service(p, x, x.nom, idee(x) + (x.catalogue == null ? ", sans recommandations" : ", avec recommandations"), "Installer", false, v -> home.magasin(x.paquets[0]));
    }

    private void service(LinearLayout p, Plat x, String nom, String etat, String bouton, boolean ok, View.OnClickListener l) {
        LinearLayout e = Ui.pile(home, false);
        e.setGravity(Gravity.CENTER_VERTICAL);
        if (x != null) {
            e.addView(home.carre(x, 48, 11));
            if (x.installe(home) != null) { e.setClickable(true); e.setFocusable(true); e.setContentDescription("Ouvrir " + nom + ", " + etat); e.setOnClickListener(v -> x.ouvrir(home, null)); }
        }
        LinearLayout t = Ui.pile(home, true);
        t.setPadding(x == null ? 0 : Ui.dp(home, 14), 0, Ui.dp(home, 12), 0);
        t.addView(Ui.texte(home, nom, 18, Ui.ENCRE, 2));
        t.addView(Ui.texte(home, etat, 15, Ui.DOUX, 1));
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        if (bouton != null) {
            TextView b = Ui.bouton(home, bouton, ok ? Ui.SOLEIL : Ui.SURFACE, ok ? Ui.FOND : Ui.ENCRE, 48, 16, l);
            b.setPadding(Ui.dp(home, 16), 0, Ui.dp(home, 16), 0);
            b.setContentDescription(bouton + " " + nom); b.setSelected(ok);
            e.addView(b);
        }
        p.addView(e, Ui.lp(home, Ui.M, Ui.W, 0, 16));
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
                carte = Ui.pile(home, true);
                carte.setBackground(Ui.forme(home, Ui.CARTE, 24));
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
        new android.app.AlertDialog.Builder(home).setTitle("Nom de la rangée").setView(f)
            .setPositiveButton("Enregistrer", (d, w) -> {
                String s = e.getText().toString().trim();
                changer(s.isEmpty() ? r.edit().remove("rangee." + cle) : r.edit().putString("rangee." + cle, s));
            })
            .setNeutralButton("Nom d'origine", (d, w) -> changer(r.edit().remove("rangee." + cle)))
            .setNegativeButton("Annuler", null).show();
    }

    private static void choisissable(View v, String nom, boolean pris, View.OnClickListener l) {
        v.setContentDescription(nom); v.setSelected(pris); v.setClickable(true); v.setFocusable(true); v.setOnClickListener(l);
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
        choisissable(b, "Illustration " + nom, pris, x -> choisir.run());
        return b;
    }

    /** Les accès rapides : ceux du haut se rangent en les faisant glisser, ceux d'en dessous s'ajoutent. */
    private void acces(LinearLayout p) {
        List<String> pris = home.accesChoisis();
        titre(p, "Accès rapides affichés");
        aide(p, "Maintiens un bouton puis fais-le glisser pour le ranger. Touche-le pour le retirer.");
        android.widget.GridLayout haut = boutons(p);
        for (String c : pris) {
            View b = acces(haut, c, true, () -> {
                if (c.equals("regler")) { home.dire("Ce bouton reste, il ouvre ces paramètres."); return; }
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
        titre(p, "À ajouter");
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
        choisissable(b, (pris ? "Retirer " : "Ajouter ") + nom, false, x -> toucher.run());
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
        deux.addView(Ui.bouton(home, toutesPlateformes ? "Fermer la liste" : "Ajouter une plateforme", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { toutesPlateformes = !toutesPlateformes; remplir(); }));
        deux.addView(Ui.bouton(home, "Ajouter une web app", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.ajouterSite()), Ui.lp(home, Ui.W, Ui.W, 12, 0));
        p.addView(deux, Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (!toutesPlateformes) return;
        aide(p, "Une appli ajoutée ici s'ouvre d'un toucher. Si elle ne fait pas partie des catalogues, elle n'aura ni tendances, ni recommandations, ni « Reprendre ».");
        android.widget.GridLayout t = boutons(p);
        libres.forEach((s, n) -> bouton(t, image(s), n, false, false, () -> { home.ajouterPlateforme(s); home.dire(n + " est sur l'accueil."); home.rebatir(); remplir(); }));
    }

    private static final String[] IDEES = {
        "arte", "Gratuit, films et documentaires", "m6", "Gratuit avec un compte, direct et replay", "pluto", "Gratuit avec publicités",
        "kick", "Gratuit, directs de streamers", "plex", "Gratuit avec publicités, et tes propres vidéos", "jellyfin", "Gratuit, tes propres vidéos depuis ton serveur",
        "rakuten", "Location, et des films gratuits", "apple", "Abonnement", "paramount", "Abonnement", "mubi", "Abonnement, cinéma d'auteur"};

    private static String idee(Plat x) { for (int i = 0; i < IDEES.length; i += 2) if (IDEES[i].equals(x.cle)) return IDEES[i + 1]; return "Pas installée"; }

    private void epingles(LinearLayout p) {
        java.util.Map<String, String> noms = home.applis();
        List<String> pris = home.listeRonds();
        p.addView(Ui.texte(home, "Applis épinglées", 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
        aide(p, "Maintiens une appli puis fais-la glisser pour la ranger. Touche-la pour la retirer.");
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
        p.addView(Ui.bouton(home, toutesApplis ? "Fermer la liste" : "Ajouter des applis", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { toutesApplis = !toutesApplis; remplir(); }), Ui.lp(home, Ui.W, Ui.W, 0, 12));
        if (toutesApplis) {
            android.widget.GridLayout t = boutons(p);
            noms.forEach((s, n) -> { if (!pris.contains(s)) bouton(t, image(s), n, false, false, () -> { List<String> l = new ArrayList<>(pris); l.add(s); changer(r.edit().putString("ronds", String.join(",", l))); }); });
        }
        aide(p, "Dans les autres applis, c'est la barre d'Android qui s'affiche. Elle a sa propre liste, qu'Android réserve à son accueil.");
        if (home.natif()) p.addView(Ui.bouton(home, "Régler la barre d'Android", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> home.barreNative()), Ui.lp(home, Ui.W, Ui.W, 0, 12));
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
            if (oui) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(Ui.dp(home, 18)); g.setStroke(Ui.dp(home, 2.5f), Ui.SOLEIL); b.setForeground(g); }
            if (dessins[i].startsWith("appli:")) {
                ImageView v = new ImageView(home);
                try { v.setImageBitmap(home.icone(dessins[i].substring(6))); } catch (android.content.pm.PackageManager.NameNotFoundException z) { /* désinstallée : le nom suffit */ }
                Ui.arrondir(v, 11);
                b.addView(v, Ui.lp(home, 48, 48, 0, 0));
            } else b.addView(new Picto(home, dessins[i], oui), Ui.lp(home, Ui.M, 48, 0, 0));
            TextView t = Ui.texte(home, noms[i], 15, oui ? Ui.ENCRE_CHOIX : Ui.ENCRE, oui ? 3 : 1);
            t.setGravity(Gravity.CENTER); t.setMaxLines(2);
            b.addView(t, Ui.lp(home, Ui.M, 40, 0, 4));
            choisissable(b, nom + " " + noms[i], oui, v -> changer(e.pour(x)));
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i == 0 ? 0 : Ui.dp(home, 8);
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
        t0.add(carte(ciel, "Le ciel", s.isEmpty(), () -> changer(r.edit().putString("fondImage", ""))));
        t0.add(carte(new Picto.Des(home), "Au hasard", s.equals("jour"), () -> changer(s.equals("jour") ? r.edit().putInt("de", r.getInt("de", 0) + 1) : r.edit().putString("fondImage", "jour"))));
        grille(p, t0, 3);
        if (s.equals("jour")) aide(p, "Une illustration différente chaque jour. Retouche les dés pour en tirer une autre.");
        String[] themes = {"Bord de mer", "Villes", "Nature", "Espace", "Rêves"};
        for (int t = 0; t < themes.length; t++) {
            p.addView(Ui.texte(home, themes[t], 18, Ui.ENCRE, 1), Ui.lp(home, Ui.W, Ui.W, 0, 18));
            List<View> l = new ArrayList<>();
            for (int i = 3 * t; i < 3 * t + 3; i++) { String k = Home.FONDS_CLES[i]; l.add(vignette("fond_" + k, Home.FONDS_NOMS[i], k.equals(s), () -> changer(r.edit().putString("fondImage", k)))); }
            grille(p, l, 3);
        }
        String m = r.getString("fondMoment", "");
        if (!s.isEmpty()) choix(p, "Lumière", new String[] {"Selon le soleil", "Jour", "Nuit"}, new String[] {"soleillune", "soleil", "lune"}, m.equals("jour") ? 1 : m.equals("nuit") ? 2 : 0, i -> r.edit().putString("fondMoment", i == 0 ? "" : i == 1 ? "jour" : "nuit"));
        oui(p, "Animer les illustrations", "fondAnime", true);
    }

    private View disposition(String cle, String nom) {
        boolean pris = home.dispo().equals(cle);
        LinearLayout b = Ui.pile(home, true);
        b.addView(new Croquis(home, cle, pris), Ui.lp(home, Ui.M, 116, 0, 0));
        b.addView(Ui.texte(home, nom, 17, pris ? Ui.ENCRE : Ui.DOUX, pris ? 3 : 1), Ui.lp(home, Ui.W, Ui.W, 0, 8));
        choisissable(b, "Disposition " + nom, pris, v -> changer(r.edit().putString("dispo", cle)));
        return b;
    }

    private interface Edition { SharedPreferences.Editor pour(int i); }

    private void oui(LinearLayout p, String nom, String cle, boolean defaut) {
        bascule(p, nom, r.getBoolean(cle, defaut), o -> changer(r.edit().putBoolean(cle, o)));
    }

    /** Une ligne avec un interrupteur ; toute la ligne se touche. */
    private void bascule(LinearLayout p, String nom, boolean oui, java.util.function.Consumer<Boolean> suite) { p.addView(ligneInterrupteur(home, nom, oui, suite), Ui.lp(home, Ui.M, Ui.W, 0, 6)); }

    static View ligneInterrupteur(Context home, String nom, boolean oui, java.util.function.Consumer<Boolean> suite) {
        LinearLayout l = Ui.pile(home, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(home, 56));
        TextView t = Ui.texte(home, nom, 18, Ui.ENCRE, 1);
        t.setPadding(0, 0, Ui.dp(home, 16), 0);
        l.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        l.addView(new Interrupteur(home, oui), Ui.lp(home, 52, 32, 0, 0));
        l.setClickable(true); l.setFocusable(true); l.setContentDescription(nom);
        l.setBackground(Ui.appui(home, Ui.CARTE, 12));
        l.setOnClickListener(v -> suite.accept(!oui));
        l.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i); i.setClassName("android.widget.Switch"); i.setCheckable(true); i.setChecked(oui);
            }
        });
        return l;
    }

    /** L'interrupteur de Material 3, aux couleurs du thème. */
    private static final class Interrupteur extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean oui;
        Interrupteur(Context c, boolean oui) { super(c); this.oui = oui; }

        @Override protected void onDraw(Canvas k) {
            float l = getWidth(), h = getHeight(), u = h / 32f;
            p.setStyle(Paint.Style.FILL); p.setColor(oui ? Ui.SOLEIL : Ui.SURFACE);
            k.drawRoundRect(0, 0, l, h, h / 2, h / 2, p);
            if (!oui) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setColor(Ui.DOUX); k.drawRoundRect(u, u, l - u, h - u, h / 2 - u, h / 2 - u, p); p.setStyle(Paint.Style.FILL); }
            p.setColor(oui ? Ui.FOND : Ui.DOUX);
            float x = oui ? l - h / 2 : h / 2;
            k.drawCircle(x, h / 2, (oui ? 12 : 8) * u, p);
            if (!oui) return;
            p.setColor(Ui.SOLEIL); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setStrokeCap(Paint.Cap.ROUND);
            k.drawLine(x - 4.5f * u, h / 2 + .3f * u, x - 1.5f * u, h / 2 + 3.3f * u, p); k.drawLine(x - 1.5f * u, h / 2 + 3.3f * u, x + 4.8f * u, h / 2 - 3.2f * u, p);
        }
    }

    private void ville() {
        android.widget.EditText e = new android.widget.EditText(home);
        e.setSingleLine(); e.setHint("Nom de la ville"); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout f = new FrameLayout(home);
        f.setPadding(Ui.dp(home, 20), Ui.dp(home, 8), Ui.dp(home, 20), 0);
        f.addView(e);
        new android.app.AlertDialog.Builder(home).setTitle("Ville pour la météo").setView(f)
            .setPositiveButton("Chercher", (d, w) -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) new Thread(() -> chercher(s)).start(); })
            .setNegativeButton("Annuler", null).show();
    }

    private void chercher(String s) {
        String erreur;
        try {
            org.json.JSONArray a = new org.json.JSONObject(Catalogue.lire("https://geocoding-api.open-meteo.com/v1/search?count=1&language=fr&name=" + android.net.Uri.encode(s), null)).optJSONArray("results");
            if (a != null && a.length() > 0) {
                org.json.JSONObject o = a.getJSONObject(0);
                SharedPreferences.Editor x = r.edit().putString("ville", o.getString("name")).putString("ville.lat", o.getString("latitude")).putString("ville.lon", o.getString("longitude"));
                home.runOnUiThread(() -> { x.apply(); if (isAttachedToWindow()) remplir(); });
                return;
            }
            erreur = "Aucune ville trouvée pour « " + s + " ».";
        } catch (Exception e) { erreur = "La recherche n'a pas abouti. Vérifie le Wi-Fi."; }
        String m = erreur;
        home.runOnUiThread(() -> android.widget.Toast.makeText(home, m, android.widget.Toast.LENGTH_LONG).show());
    }

    /** Ordre et visibilité : on attrape la poignée pour déplacer ; TalkBack garde « Monter » et « Descendre ». */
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
            TextView o = Ui.bouton(home, cache ? "Montrer" : verbe, cache ? Ui.SOLEIL : Ui.SURFACE, cache ? Ui.FOND : Ui.ENCRE, 48, 16, v -> basculer.accept(cle));
            o.setPadding(0, 0, 0, 0); o.setContentDescription((cache ? "Montrer " : verbe + " ") + nom);
            l.addView(o, Ui.lp(home, 100, Ui.W, 10, 0));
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
        v.setContentDescription("Déplacer " + nom); v.setFocusable(true);
        int m = Ui.dp(home, 12);
        v.setPadding(0, m, m * 2, m);
        v.setOnTouchListener((w, e) -> e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && attraper(l, b, ordre));
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View w, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(w, i);
                if (x > 0) i.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.monter, "Monter"));
                if (x < cles.size() - 1) i.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(R.id.descendre, "Descendre"));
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
