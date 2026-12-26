package fr.alexisdechiara.accueil;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONException;
import org.json.JSONObject;

public final class Home extends Activity {
    private static final String[] RONDS = {"com.netflix.mediaclient", "com.disney.disneyplus", "com.amazon.avod.thirdpartyclient",
        "tv.twitch.android.app", "com.google.android.youtube", "com.android.chrome", "org.lineageos.jelly"};
    private static final int CODE = 7, ACCUEIL = 8, IMAGE = 9;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Prive prive;
    private Catalogue catalogue;
    private SharedPreferences reglages;
    private FrameLayout racine;
    private ImageView fond;
    private Ciel ciel;
    private Tableau tableau;
    private TextView heure, titre, meta, regarder, garder, date;
    private int jourAccent;
    private LinearLayout ronds, rangees, dock, epingles, outils;
    private TextView etat;
    private Glisser glisser;
    private android.view.ViewGroup tuiles;
    private ScrollView defile;
    private View calque;
    private Titre choisi;
    /** Ce que montre la grande image : vide pour un film, sinon « derniere », « fond » ou « lundi ». */
    private String scene = "";
    private Runnable apresCode, gauche, droite;
    private java.util.function.Consumer<Uri> apresImage;
    private boolean apercu;
    private int lundiFini = -1;
    private long finVue, demandeA;
    private int largeurEcran;
    private boolean demandeVoulue, demandePosee, choisiMain, dockCache;
    private String signature = "";
    private final Runnable horloge = new Runnable() {
        @Override public void run() {
            heure.setText(new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date()));
            String j = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(new Date());
            date.setText(Character.toUpperCase(j.charAt(0)) + j.substring(1));
            int aujourdhui = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR);
            if (aujourdhui != jourAccent) {
                boolean change = jourAccent != 0 && reglages.getString("accent", "").equals("jour") && calque == null && !glisser.enCours();
                if (jourAccent == 0 || change || !reglages.getString("accent", "").equals("jour")) jourAccent = aujourdhui;
                if (change) { rebatir(); return; }
            }
            actualiserEtat();
            if (calque == null && !voulue().equals(scene)) remplir(true);
            else if (scene.equals("fond")) decor("fond");
            tourner();
            actualiserChaines();
            h.removeCallbacks(this);
            h.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000 + 50);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prive = Prive.de(this); catalogue = Catalogue.de(this); reglages = prive.reglages();
        getWindow().setDecorFitsSystemWindows(false);
        racine = new FrameLayout(this);
        racine.setBackgroundColor(Ui.FOND);
        setContentView(racine);
        glisser = new Glisser(racine, () -> remplir(false));
        construire();
        Discord.preparer(this);
        ouvrirDepuis(getIntent());
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        fermer();
        choisiMain = false;
        defile.smoothScrollTo(0, 0);
        ouvrirDepuis(i);
    }

    /** En sortant de la veille : sans code, on passe l'écran verrouillé ; avec un code, il reste demandé et rien ne s'affiche avant. */
    private void passerVerrou() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (!k.isKeyguardLocked() || k.isKeyguardSecure()) return;
        setShowWhenLocked(true);
        k.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() { setShowWhenLocked(false); }
            @Override public void onDismissCancelled() { setShowWhenLocked(false); }
            @Override public void onDismissError() { setShowWhenLocked(false); }
        });
    }

    // Après l'affichage : lancée pendant onResume, la demande est refusée par Android sans rien montrer.
    private final Runnable proposer = () -> { if (hasWindowFocus()) demanderAccueil(false); };

    /** Demande d'Android pour devenir l'accueil : posée seule une fois, puis à la demande dans « Toutes les applis ». */
    @SuppressWarnings("deprecation")
    private void demanderAccueil(boolean voulue) {
        RoleManager m = getSystemService(RoleManager.class);
        if (!m.isRoleAvailable(RoleManager.ROLE_HOME) || m.isRoleHeld(RoleManager.ROLE_HOME)) return;
        if (!voulue && (demandePosee || reglages.getBoolean("accueilPropose", false) || calque != null || getSystemService(KeyguardManager.class).isKeyguardLocked())) return;
        demandePosee = true;
        demandeVoulue = voulue; demandeA = android.os.SystemClock.elapsedRealtime();
        startActivityForResult(m.createRequestRoleIntent(RoleManager.ROLE_HOME), ACCUEIL);
    }

    private void ouvrirDepuis(Intent i) {
        if (i.getBooleanExtra("veille", false)) { i.removeExtra("veille"); passerVerrou(); }
        if (Discord.estRetour(this, i.getData())) {
            Uri u = i.getData();
            i.setData(null);
            Discord.revenir(this, u, erreur -> {
                if (erreur == null) { reglages.edit().putBoolean("discord", true).apply(); Discord.preparer(this); Suivi.maintenant(); }
                if (isDestroyed()) return;
                dire(erreur == null ? "Compte Discord connecté." : erreur);
                suivreAmis();
                discord();
            });
        }
        String site = i.getStringExtra("site");
        if (site != null) {
            i.removeExtra("site");
            ajouterPlateforme(site);
            logos.remove(site);
            fermer(); rebatir();
        }
        String s = i.getStringExtra("titre");
        if (s == null) return;
        i.removeExtra("titre");
        try { choisiMain = true; choisir(Titre.de(new JSONObject(s))); } catch (JSONException e) { /* lien abîmé : on reste sur l'accueil */ }
    }

    @Override protected void onResume() {
        super.onResume();
        horloge.run();
        Discord.change = () -> { if (!isDestroyed()) { remplirRonds(); garnirBulle(); if (refaireDiscord != null) refaireDiscord.run(); if (refaireAmis != null) refaireAmis.run(); } };
        Discord.amisChange = () -> { if (!isDestroyed()) { montrerAmi(); garnirPile(); garnirBulle(); if (refaireAmis != null) refaireAmis.run(); } };
        suivreAmis();
        Suivi.maintenant();
        remplir(false);
        actualiserChaines();
        catalogue.rafraichir(() -> { if (!isDestroyed()) remplir(false); });
        long d = prive.dernierLancement;
        if (!prive.mode() && reglages.getBoolean("soiree", true) && prive.tard() && d != finVue && d > 0 && System.currentTimeMillis() - d > 15 * 60_000L
            && System.currentTimeMillis() - d < 6 * 3600_000L && calque == null) { finVue = d; soiree(true); }
        h.postDelayed(proposer, 1200);
    }

    @Override protected void onPause() { super.onPause(); apercu = false; h.removeCallbacks(horloge); h.removeCallbacks(proposer); fermerBulle();
        // Écran éteint, personne ne regarde : inutile de rester en ligne sur Discord.
        Discord.suivreAmis(this, false, getSystemService(android.os.PowerManager.class).isInteractive() ? 60_000 : 0);
    }

    @Override public void onWindowFocusChanged(boolean a) {
        super.onWindowFocusChanged(a);
        // Au retour des réglages d'Android, une autorisation a pu changer.
        if (a && refaireTitres != null) refaireTitres.run();
        WindowInsetsController c = getWindow().getInsetsController();
        if (a && c != null) {
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsets.Type.statusBars());
        }
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (calque != null) { fermer(); return; }
        defile.smoothScrollTo(0, 0);
        // Le film touché laisse sa place à ce que la grande image montre d'habitude.
        if (choisiMain) { choisiMain = false; choisi = null; remplir(true); }
    }

    // ---- Écran principal

    private void construire() {
        setRequestedOrientation(reglages.getBoolean("paysage", false) ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        largeurEcran = getResources().getConfiguration().screenWidthDp;
        String dispo = dispo();
        boolean colonne = dispo.equals("colonne"), applis = dispo.equals("applis"), compacte = dispo.equals("compacte");
        racine.setBackgroundColor(Ui.FOND);
        LinearLayout page = Ui.pile(this, true);
        FrameLayout affiche = new FrameLayout(this);
        affiche.setOnLongClickListener(v -> { personnaliser(); return true; });
        // « cadre » porte l'image et son texte : tout l'en-tête, ou une carte sous l'heure.
        boolean carte = carte();
        FrameLayout cadre = affiche;
        int hautBarre = 84 + (reglages.getBoolean("date", true) ? 22 : 0);
        if (carte) {
            cadre = new FrameLayout(this);
            cadre.setBackgroundColor(Ui.CARTE);
            Ui.arrondir(cadre, 28);
            cadre.setElevation(Ui.dp(this, 6));
            FrameLayout.LayoutParams q = Ui.fp(Ui.M, Ui.M, 0);
            int bord = Ui.dp(this, 48); // aligné sur les tuiles et les rangées
            q.setMargins(bord, Ui.dp(this, hautBarre), bord, Ui.dp(this, 8));
            affiche.addView(cadre, q);
        }
        if (material()) {
            // Toute la largeur, seuls les coins du bas sont arrondis.
            int r = Ui.dp(this, 40);
            affiche.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, -r, v.getWidth(), v.getHeight(), r); }
            });
            affiche.setClipToOutline(true);
            affiche.setBackgroundColor(Ui.CARTE);
        }
        boolean fondue = !carte && !material();
        fond = new ImageView(this);
        fond.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cadre.addView(fond, Ui.fp(Ui.M, Ui.M, 0));
        ciel = new Ciel(this);
        ciel.setVisibility(View.GONE);
        cadre.addView(ciel, Ui.fp(Ui.M, Ui.M, 0));
        tableau = new Tableau(this, reglages);
        tableau.setVisibility(View.GONE);
        tableau.pret = this::teinter;
        cadre.addView(tableau, Ui.fp(Ui.M, Ui.M, 0));
        cadre.addView(voile(GradientDrawable.Orientation.LEFT_RIGHT, Ui.voile(fondue ? 0xF2 : 0xBF), Ui.voile(fondue ? 0xA6 : 0x80), Ui.voile(0)), Ui.fp(Ui.M, Ui.M, 0));
        if (!carte) affiche.addView(voile(GradientDrawable.Orientation.TOP_BOTTOM, Ui.voile(0x80), Ui.voile(0), Ui.voile(0)), Ui.fp(Ui.M, Ui.dp(this, 150), 0));
        if (fondue) affiche.addView(voile(GradientDrawable.Orientation.BOTTOM_TOP, Ui.voile(0xFF), Ui.voile(0)), Ui.fp(Ui.M, Ui.dp(this, 90), Gravity.BOTTOM));

        LinearLayout barre = Ui.pile(this, false);
        barre.setGravity(Gravity.CENTER_VERTICAL);
        heure = Ui.texte(this, "", 30, Ui.ENCRE, 0);
        heure.setGravity(Gravity.CENTER_VERTICAL); heure.setMinHeight(Ui.dp(this, 48));
        heure.setContentDescription(null); heure.setClickable(true); heure.setFocusable(true);
        heure.setOnClickListener(v -> veille());
        heure.setVisibility(reglages.getBoolean("heure", true) ? View.VISIBLE : View.GONE);
        LinearLayout gaucheHaut = Ui.pile(this, true), ligne = Ui.pile(this, false);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        ligne.addView(heure);
        gaucheHaut.addView(ligne);
        barre.addView(gaucheHaut);
        etat = Ui.texte(this, "", 17, Ui.ENCRE, 2);
        ligne.addView(etat, Ui.lp(this, Ui.W, Ui.W, heure.getVisibility() == View.VISIBLE ? 20 : 0, 0));
        date = Ui.texte(this, "", 18, Ui.SOLEIL, 2);
        date.setVisibility(reglages.getBoolean("date", true) ? View.VISIBLE : View.GONE);
        gaucheHaut.addView(date, Ui.lp(this, Ui.W, Ui.W, 0, -4));
        barre.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        ronds = Ui.pile(this, false);
        HorizontalScrollView defileRonds = new HorizontalScrollView(this); // beaucoup d'accès rapides sur un écran étroit
        defileRonds.setHorizontalScrollBarEnabled(false);
        defileRonds.addView(ronds);
        barre.addView(defileRonds);
        FrameLayout.LayoutParams b = Ui.fp(Ui.M, Ui.W, Gravity.TOP);
        b.setMargins(Ui.dp(this, 48), Ui.dp(this, 24), Ui.dp(this, 48), 0);
        if (!applis) affiche.addView(barre, b);

        LinearLayout bloc = Ui.pile(this, true);
        titre = Ui.texte(this, "", 60, Ui.ENCRE, 0);
        titre.setMaxLines(compacte ? 1 : 2); titre.setEllipsize(TextUtils.TruncateAt.END); titre.setLetterSpacing(-.02f);
        titre.setAccessibilityHeading(true);
        meta = Ui.texte(this, "", 20, Ui.ENCRE, 1);
        meta.setMaxLines(compacte ? 2 : 3); meta.setEllipsize(TextUtils.TruncateAt.END); meta.setLineSpacing(0, 1.25f);
        LinearLayout actions = Ui.pile(this, false);
        regarder = Ui.bouton(this, "", Ui.SOLEIL, Ui.FOND, 60, 20, v -> { if (gauche != null) gauche.run(); });
        garder = Ui.bouton(this, "", Ui.SURFACE, Ui.ENCRE, 60, 20, v -> { if (droite != null) droite.run(); });
        actions.addView(regarder);
        actions.addView(garder, Ui.lp(this, Ui.W, Ui.W, 12, 0));
        bloc.addView(titre);
        bloc.addView(meta, Ui.lp(this, Ui.W, Ui.W, 0, 12));
        bloc.addView(actions, Ui.lp(this, Ui.W, Ui.W, 0, 20));
        FrameLayout.LayoutParams t = Ui.fp(Ui.dp(this, 700), Ui.W, Gravity.BOTTOM | Gravity.START);
        t.setMargins(Ui.dp(this, carte ? 32 : 48), 0, 0, Ui.dp(this, 26));
        cadre.addView(bloc, t);
        LinearLayout tout = null;
        if (applis) {
            LinearLayout.LayoutParams h = Ui.lp(this, Ui.M, Ui.W, 48, 24);
            h.rightMargin = h.leftMargin;
            page.addView(barre, h);
            GridLayout g = new GridLayout(this);
            g.setColumnCount(Math.max(2, (getResources().getConfiguration().screenWidthDp - 96 + 24) / (tuile() + 24)));
            tuiles = g;
            page.addView(g, Ui.lp(this, Ui.W, Ui.W, 40, 28));
        } else if (colonne) {
            LinearLayout l = Ui.pile(this, true);
            l.setPadding(0, Ui.dp(this, 28), 0, Ui.dp(this, 28));
            l.setGravity(Gravity.CENTER_HORIZONTAL);
            tuiles = l;
            ScrollView s = new ScrollView(this);
            s.setVerticalScrollBarEnabled(false); s.setFillViewport(true);
            s.addView(l);
            tout = Ui.pile(this, false);
            tout.addView(s, Ui.lp(this, tuile() + 56, Ui.M, 0, 0));
            page.addView(affiche, Ui.lp(this, Ui.M, carte ? hautBarre + 368 : 440, 0, 0));
        } else {
            page.addView(affiche, Ui.lp(this, Ui.M, carte ? hautBarre + (compacte ? 250 : 368) : compacte ? 312 : 440, 0, 0));
            LinearLayout l = Ui.pile(this, false);
            l.setPadding(Ui.dp(this, 48), 0, Ui.dp(this, 48), 0);
            tuiles = l;
            HorizontalScrollView s = new HorizontalScrollView(this);
            s.setHorizontalScrollBarEnabled(false); s.setFillViewport(true);
            s.addView(l);
            page.addView(s, Ui.lp(this, Ui.M, Ui.W, 0, 18));
        }

        defile = new ScrollView(this);
        defile.setVerticalScrollBarEnabled(false);
        rangees = Ui.pile(this, true);
        boolean barreBas = barreBas();
        rangees.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, barreBas ? 65 * echelleDock() + 60 : 40));
        page.addView(rangees);
        // Toute la page défile d'un bloc : affiche, applis et rangées.
        defile.addView(page);
        defile.setOnScrollChangeListener((v, x, y, ox, oy) -> { if (oy > y && y < affiche.getHeight()) { tableau.invalidate(); ciel.invalidate(); } charger(); cacherDock(y > oy && y > Ui.dp(this, 60)); });
        dockCache = false;
        if (tout != null) tout.addView(defile, new LinearLayout.LayoutParams(0, Ui.M, 1));
        FrameLayout ecran = new FrameLayout(this);
        ecran.addView(tout != null ? tout : defile, Ui.fp(Ui.M, Ui.M, 0));
        construireDock();
        dock.setVisibility(barreBas ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams d = Ui.fp(Ui.W, Ui.dp(this, 65 * echelleDock()), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        d.setMargins(Ui.dp(this, 48), 0, Ui.dp(this, 48), Ui.dp(this, 24));
        ecran.addView(dock, d);
        racine.addView(ecran, 0, Ui.fp(Ui.M, Ui.M, 0));
    }

    /** Styles de la grande image : vide pour l'image fondue dans la page, « material » pour les coins du bas arrondis, et « carte ». */
    private boolean carte() { return !reglages.getString("heroStyle", "").isEmpty() && !material(); }
    private boolean material() { return reglages.getString("heroStyle", "").equals("material"); }

    /** Option : la couleur principale suit l'image affichée. Seuls les éléments visibles sont retouchés, sans refaire la page. */
    private void teinter(android.graphics.Bitmap b) {
        if (!reglages.getString("accent", "").equals("image")) return;
        int c = b == null ? 0 : Ui.dominante(b), avant = Ui.SOLEIL;
        if (c == 0) Ui.accentDuTheme(); else Ui.accent(c);
        if (Ui.SOLEIL == avant) return;
        regarder.setBackground(Ui.appui(this, Ui.SOLEIL, 30));
        date.setTextColor(Ui.SOLEIL);
        remplirRonds();
        if (calque instanceof Perso) ((Perso) calque).recolorer();
    }

    /** 1 : les mesures exactes de la barre des tâches d'Android. */
    private float echelleDock() { return new float[] {.86f, 1f, 1.22f}[reglages.getInt("dock", 1)]; }
    private float tailleDock() { return 41 * echelleDock(); }

    /** Option : la barre s'efface en descendant dans les films et revient dès qu'on remonte. */
    private void cacherDock(boolean oui) {
        if (oui == dockCache || oui && !reglages.getBoolean("dockAuto", false)) return;
        dockCache = oui;
        dock.animate().translationY(oui ? Ui.dp(this, 65 * echelleDock() + 40) : 0).setDuration(180);
    }

    /**
     * La barre du bas, aux mesures et aux couleurs de la barre des tâches d'Android : toutes les applis, un trait, les applis
     * épinglées et, au choix, les boutons rapides. Une appli ne peut pas garder la vraie à l'écran, elle se cache seule.
     */
    private void construireDock() {
        dock = Ui.pile(this, false);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        float e = echelleDock();
        dock.setPadding(Ui.dp(this, 8 * e), 0, Ui.dp(this, 11.5f * e), 0);
        GradientDrawable g = new GradientDrawable();
        g.setColor(getColor(R.color.barre_fond)); g.setCornerRadius(Ui.dp(this, 32.5f * e)); g.setStroke(Ui.dp(this, 1), 0x29BDC1C6);
        dock.setBackground(g);
        dock.setElevation(Ui.dp(this, 8));
        dock.setClickable(true); // un appui entre deux icônes ne traverse pas vers les films
        ImageView applis = Ui.rond(this, 48 * e, "Toutes les applis", v -> autres(false));
        applis.setImageResource(R.drawable.ic_applis);
        applis.setColorFilter(getColor(R.color.barre_applis));
        applis.setTranslationY(Ui.dp(this, -2));
        dock.addView(applis, Ui.lp(this, 48 * e, 48 * e, 0, 0));
        epingles = Ui.pile(this, false);
        epingles.setGravity(Gravity.CENTER_VERTICAL);
        HorizontalScrollView s = new HorizontalScrollView(this);
        s.setHorizontalScrollBarEnabled(false);
        s.addView(epingles);
        dock.addView(s, new LinearLayout.LayoutParams(Ui.W, Ui.W, 1));
        outils = Ui.pile(this, false);
        dock.addView(outils);
    }

    private boolean barreBas() { return reglages.getBoolean("ronds.visibles", true); }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        fermerBulle();
        if (c.screenWidthDp != largeurEcran) rebatir();
    }

    // ---- Personnalisation (l'écran des choix est dans Perso)

    String dispo() { return reglages.getString("dispo", "affiche"); }
    private boolean sansAffiche() { return dispo().equals("applis"); }
    private int tuile() {
        if (reglages.getBoolean("tuileLargeur", true) && dispo().equals("applis")) {
            int w = getResources().getConfiguration().screenWidthDp - 96 + 24;
            return w / Math.max(2, w / 128) - 24;
        }
        int t = new int[] {72, 88, 104, 128}[reglages.getInt("tuile", 1)];
        return sansAffiche() ? t + 36 : dispo().equals("colonne") ? t - 16 : t;
    }

    Glisser glisser() { return glisser; }

    void personnaliser() {
        View p = new Perso(this, reglages);
        p.setOnClickListener(v -> fermer());
        montrer(p);
    }

    void quitterPerso() { fermer(); }

    /** Après un choix : la page est refaite derrière le panneau, qui reste ouvert. */
    void rebatir() {
        Ui.regler(this, reglages);
        racine.removeViewAt(0);
        construire();
        if (calque != null) racine.getChildAt(0).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        horloge.run();
        Titre c = scene.isEmpty() ? choisi : null;
        choisi = null; scene = "";
        if (c != null) choisir(c);
        remplir(true);
    }

    /** Toutes les rangées possibles, dans l'ordre choisi : clé puis nom. */
    java.util.LinkedHashMap<String, String> nomsRangees() {
        java.util.LinkedHashMap<String, String> d = new java.util.LinkedHashMap<>(), r = new java.util.LinkedHashMap<>();
        d.put("reprendre", "Reprendre"); d.put("liste", "Ma liste"); d.put("chaines", "Mes chaînes Twitch"); d.put("pourtoi", "Pour toi");
        for (Plat p : plateformes()) if (p.catalogue != null) d.put(p.cle, "Tendances " + nom(p));
        String ordre = reglages.getString("ordreRangees", "");
        if (!ordre.contains("chaines")) ordre = ordre.replace("pourtoi", "chaines,pourtoi");
        for (String c : ordre.split(",")) if (d.containsKey(c)) r.put(c, d.get(c));
        for (Map.Entry<String, String> e : d.entrySet()) r.putIfAbsent(e.getKey(), e.getValue());
        r.replaceAll((c, n) -> reglages.getString("rangee." + c, n));
        return r;
    }

    private View voile(GradientDrawable.Orientation o, int... c) {
        View v = new View(this);
        v.setBackground(new GradientDrawable(o, c));
        return v;
    }

    /** Ne reconstruit les rangées que si leur contenu a changé, pour garder la position de défilement. */
    private void remplir(boolean force) {
        if (glisser.enCours()) return; // refait à la fin du geste
        remplirRonds();
        remplirTuiles();
        List<String> noms = new ArrayList<>(), cles = new ArrayList<>();
        List<List<Titre>> l = new ArrayList<>();
        boolean cache = prive.mode();
        Set<String> sans = reglages.getStringSet("rangeesMasquees", Collections.emptySet());
        for (Map.Entry<String, String> e : nomsRangees().entrySet()) {
            String c = e.getKey();
            if (sans.contains(c)) continue;
            Plat p = Plat.de(c);
            if (p == null && cache) continue;
            if (c.equals("chaines")) { if (twitch()) { noms.add(e.getValue()); cles.add(c); l.add(chaines()); } continue; }
            List<Titre> t = p != null ? catalogue.de(p) : c.equals("reprendre") ? reprendre() : c.equals("liste") ? visibles(prive.liste) : pourToi();
            if (!t.isEmpty()) { noms.add(e.getValue()); cles.add(c); l.add(t); }
        }
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < noms.size(); i++) { s.append(noms.get(i)); for (Titre t : l.get(i)) s.append(t.id).append(t.titre()).append(t.episode).append(t.lien).append(t.minutes); }
        String v = voulue();
        if (v.equals("derniere")) poser(visibles(prive.vus).get(0), v);
        else if (!v.isEmpty()) decor(v);
        else {
            // Le titre montré a pu changer de nom, d'épisode ou disparaître depuis : Suivi le reconnaît parfois après coup. Un titre touché ou cherché reste tant qu'il n'est pas retiré.
            Titre x = choisi == null || !scene.isEmpty() ? null : retrouver(l, choisi);
            choisir(x != null ? x : choisi == null || !scene.isEmpty() || force || !choisiMain ? premier(l) : choisi);
        }
        if (!force && s.toString().equals(signature)) return;
        signature = s.toString();
        rangees.removeAllViews();
        for (int i = 0; i < noms.size(); i++) if (cles.get(i).equals("chaines")) rangeeChaines(noms.get(i), l.get(i), i == 0); else rangee(noms.get(i), l.get(i), i == 0, cles.get(i).equals("reprendre"));
        if (noms.isEmpty()) {
            TextView vide = Ui.texte(this, sans.isEmpty() ? "Les titres arrivent. Vérifie le Wi-Fi si rien ne s'affiche." : "Aucune rangée à montrer. Tu peux en réafficher dans Personnaliser.", 20, Ui.DOUX, 1);
            rangees.addView(vide, Ui.lp(this, Ui.W, Ui.W, 48, 0));
        }
        rangees.post(this::charger);
    }

    private static Titre retrouver(List<List<Titre>> l, Titre t) {
        for (List<Titre> x : l) if (x.contains(t)) return t;
        for (List<Titre> x : l) for (Titre y : x) if (y.id.equals(t.id) && y.plat.equals(t.plat)) return y;
        return null;
    }

    private static Titre premier(List<List<Titre>> l) { for (List<Titre> x : l) if (!x.isEmpty() && !x.get(0).id.startsWith("twitch:")) return x.get(0); return null; }

    /** L'historique garde plus de titres que la rangée n'en montre. */
    private List<Titre> reprendre() { List<Titre> l = visibles(prive.vus); return l.size() > 20 ? l.subList(0, 20) : l; }

    private List<Titre> visibles(List<Titre> l) {
        List<Titre> r = new ArrayList<>();
        List<Plat> p = plateformes();
        for (Titre t : new ArrayList<>(l)) if (p.contains(Plat.de(t.plat))) r.add(t);
        return r;
    }

    /** Les genres vus ou gardés remontent ; sans historique, les plus regardés de chaque plateforme. Le calcul reste sur la tablette. */
    private List<Titre> pourToi() {
        Map<String, Integer> gouts = new HashMap<>();
        Set<String> connus = new HashSet<>();
        for (Titre t : prive.vus) { connus.add(t.id); for (String g : t.genres) gouts.merge(g, 2, Integer::sum); }
        for (Titre t : prive.liste) { connus.add(t.id); for (String g : t.genres) gouts.merge(g, 3, Integer::sum); }
        int total = 0;
        for (int n : gouts.values()) total += n;
        Map<Titre, Double> points = new HashMap<>();
        List<Titre> r = new ArrayList<>();
        Map<String, Integer> rang = new HashMap<>();
        for (Titre t : visibles(catalogue.tous())) {
            int n = rang.merge(t.plat, 1, Integer::sum);
            if (!connus.add(t.id)) continue;
            double p = 8 - .1 * n;
            for (String g : t.genres) p += total == 0 ? 0 : 12.0 * gouts.getOrDefault(g, 0) / total;
            points.put(t, p); r.add(t);
        }
        // Chaque titre déjà pris sur une plateforme fait reculer les suivants, pour varier.
        List<Titre> choix = new ArrayList<>();
        Map<String, Integer> pris = new HashMap<>();
        while (choix.size() < 15 && !r.isEmpty()) {
            Titre m = Collections.max(r, (a, b) -> Double.compare(points.get(a) - .5 * pris.getOrDefault(a.plat, 0), points.get(b) - .5 * pris.getOrDefault(b.plat, 0)));
            r.remove(m); choix.add(m); pris.merge(m.plat, 1, Integer::sum);
        }
        return choix;
    }

    private void rangee(String nom, List<Titre> l, boolean premiere, boolean reprise) {
        TextView n = Ui.texte(this, nom, 22, Ui.ENCRE, 3);
        n.setAccessibilityHeading(true);
        if (reglages.getBoolean("nomsRangees", true)) rangees.addView(n, Ui.lp(this, Ui.W, Ui.W, 48, premiere ? 0 : 28));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false); hs.setClipToPadding(false);
        hs.setPadding(Ui.dp(this, 48), 0, Ui.dp(this, 48), 0);
        LinearLayout ligne = Ui.pile(this, false);
        for (int i = 0; i < l.size(); i++) ligne.addView(carte(l.get(i), reprise), Ui.lp(this, largeur(), Ui.W, i == 0 ? 0 : 16, 0));
        hs.addView(ligne);
        hs.setOnScrollChangeListener((v, x, y, ox, oy) -> charger());
        rangees.addView(hs, Ui.lp(this, Ui.M, Ui.W, 0, 12));
    }

    // ---- Chaînes Twitch. Leur nom suffit : Twitch publie une image de chaque direct, et rien quand la chaîne est hors ligne.

    private boolean twitch() { Plat p = Plat.de("twitch"); return p.installe(this) != null && !discrete(p); }

    List<String> nomsChaines() { List<String> l = new ArrayList<>(Arrays.asList(reglages.getString("chaines", "").split(","))); l.remove(""); return l; }

    /** Celles qui sont en direct d'abord. */
    private List<Titre> chaines() {
        List<Titre> l = new ArrayList<>();
        for (boolean direct : new boolean[] {true, false}) for (String c : nomsChaines()) if (Direct.enDirect(c) == direct) {
            Titre t = new Titre();
            t.id = "twitch:" + c; t.nom = c; t.plat = "twitch"; t.episode = direct ? "En direct" : Direct.connue(c) ? "Hors ligne" : "";
            l.add(t);
        }
        return l;
    }

    private void actualiserChaines() { if (twitch() && !prive.mode()) Direct.actualiser(nomsChaines(), () -> { if (!isDestroyed() && calque == null) remplir(false); }); }

    private void rangeeChaines(String nom, List<Titre> l, boolean premiere) {
        TextView n = Ui.texte(this, nom, 22, Ui.ENCRE, 3);
        n.setAccessibilityHeading(true);
        if (reglages.getBoolean("nomsRangees", true)) rangees.addView(n, Ui.lp(this, Ui.W, Ui.W, 48, premiere ? 0 : 28));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false); hs.setClipToPadding(false);
        hs.setPadding(Ui.dp(this, 48), 0, Ui.dp(this, 48), 0);
        LinearLayout ligne = Ui.pile(this, false);
        for (Titre t : l) ligne.addView(carteChaine(t.nom, t.episode), Ui.lp(this, 248, Ui.W, ligne.getChildCount() == 0 ? 0 : 16, 0));
        ligne.addView(carteChaine(null, l.isEmpty() ? "Écris leur nom ou colle leur lien" : ""), Ui.lp(this, 248, Ui.W, l.isEmpty() ? 0 : 16, 0));
        hs.addView(ligne);
        rangees.addView(hs, Ui.lp(this, Ui.M, Ui.W, 0, 12));
    }

    /** Une chaîne, ou la carte d'ajout si nom est nul. */
    private View carteChaine(String nom, String sous) {
        boolean direct = nom != null && Direct.enDirect(nom);
        LinearLayout c = Ui.pile(this, true);
        FrameLayout cadre = new FrameLayout(this);
        cadre.setBackgroundColor(Ui.SURFACE);
        Ui.arrondir(cadre, 14);
        ImageView i = new ImageView(this);
        i.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cadre.addView(i, Ui.fp(Ui.M, Ui.M, 0));
        if (direct) {
            Direct.montrer(nom, i);
            TextView b = Ui.texte(this, "EN DIRECT", 13, 0xFFFFFFFF, 3);
            b.setBackground(Ui.forme(this, 0xFFC4162A, 6));
            b.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
            FrameLayout.LayoutParams q = Ui.fp(Ui.W, Ui.W, Gravity.TOP | Gravity.START);
            q.setMargins(Ui.dp(this, 10), Ui.dp(this, 10), 0, 0);
            cadre.addView(b, q);
        } else {
            TextView g = Ui.texte(this, nom == null ? "+" : nom.substring(0, 1).toUpperCase(Locale.ROOT), 48, Ui.DOUX, 0);
            cadre.addView(g, Ui.fp(Ui.W, Ui.W, Gravity.CENTER));
        }
        c.addView(cadre, Ui.lp(this, Ui.M, 140, 0, 0));
        String titre = nom == null ? "Ajouter une chaîne" : nom;
        TextView n = Ui.texte(this, titre, 17, Ui.ENCRE, 3);
        n.setSingleLine(); n.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(n, Ui.lp(this, Ui.W, Ui.W, 0, 9));
        if (!sous.isEmpty()) c.addView(Ui.texte(this, sous, 15, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 6));
        c.setFocusable(true); c.setContentDescription(sous.isEmpty() ? titre : titre + ", " + sous);
        c.setOnClickListener(v -> { if (nom == null) ajouterChaines(); else ouvrirChaine(nom); });
        if (nom != null) c.setOnLongClickListener(v -> {
            choix(nom, new String[] {"Mettre en premier", "Retirer de mes chaînes"}, k -> {
                List<String> l = nomsChaines();
                l.remove(nom);
                if (k == 0) l.add(0, nom);
                garderChaines(l);
            });
            return true;
        });
        return c;
    }

    private void garderChaines(List<String> l) {
        reglages.edit().putString("chaines", String.join(",", l)).apply();
        remplir(true);
        Direct.oublierDelai();
        actualiserChaines();
    }

    private void ouvrirChaine(String nom) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.twitch.tv/" + nom));
        String d = appliTwitch();
        for (String s : new String[] {d, d.equals(XTRA) ? TWITCH : XTRA}) try { startActivity(i.setPackage(s)); return; } catch (android.content.ActivityNotFoundException | SecurityException e) { /* la suivante */ }
        Plat.de("twitch").ouvrir(this, null);
    }

    void ajouterChaines() {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setHint("zerator, https://www.twitch.tv/…");
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        FrameLayout f = new FrameLayout(this);
        int m = Ui.dp(this, 24);
        f.setPadding(m, Ui.dp(this, 8), m, 0); f.addView(e);
        new AlertDialog.Builder(this).setTitle("Ajouter des chaînes Twitch").setMessage("Écris un nom ou colle un lien. Pour en mettre plusieurs, sépare-les par un espace ou une virgule.")
            .setView(f).setNegativeButton("Annuler", null).setPositiveButton("Ajouter", (d, w) -> {
                List<String> l = nomsChaines();
                int avant = l.size();
                for (String s : e.getText().toString().split("[\\s,;]+")) {
                    String c = s.replaceFirst("^(?:https?://)?(?:[a-z]+\\.)?twitch\\.tv/", "").replaceFirst("[/?#].*$", "").replaceFirst("^@", "").toLowerCase(Locale.ROOT);
                    if (c.matches("[a-z0-9_]{2,25}") && !l.contains(c)) l.add(c);
                }
                if (l.size() == avant) { dire("Aucune nouvelle chaîne reconnue."); return; }
                garderChaines(l);
            }).show();
    }

    private boolean affiches() { return reglages.getString("format", "").equals("affiche"); }
    private int largeur() { return (affiches() ? new int[] {124, 150, 184} : new int[] {204, 248, 304})[reglages.getInt("carte", 1)]; }

    private View carte(Titre t, boolean reprise) {
        Plat p = Plat.de(t.plat);
        LinearLayout c = Ui.pile(this, true);
        FrameLayout cadre = new FrameLayout(this);
        cadre.setBackgroundColor(t.id.startsWith("local:") ? p.fond : Ui.SURFACE);
        Ui.arrondir(cadre, 14);
        ImageView i = new ImageView(this);
        i.setScaleType(ImageView.ScaleType.CENTER_CROP);
        i.setTag(t);
        cadre.addView(i, Ui.fp(Ui.M, Ui.M, 0));
        FrameLayout.LayoutParams l = Ui.fp(Ui.dp(this, 36), Ui.dp(this, 36), (affiches() ? Gravity.TOP : Gravity.BOTTOM) | Gravity.START);
        l.setMargins(Ui.dp(this, 10), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        if (reglages.getBoolean("logosTitres", true)) cadre.addView(carre(p, 36, 9), l);
        c.addView(cadre, Ui.lp(this, Ui.M, affiches() ? largeur() * 3 / 2 : largeur() * 9 / 16, 0, 0));
        TextView n = Ui.texte(this, t.titre(), 17, Ui.ENCRE, 3);
        n.setSingleLine(); n.setEllipsize(TextUtils.TruncateAt.END);
        boolean ecrits = reglages.getBoolean("nomsTitres", true) || t.id.startsWith("local:");
        if (ecrits) c.addView(n, Ui.lp(this, Ui.W, Ui.W, 0, 9));
        String sous = reprise ? nom(p) + ", " + (t.episode.isEmpty() ? quand(t.vu) : t.episode) : genre(t).isEmpty() ? nom(p) : genre(t);
        TextView d = Ui.texte(this, sous, 15, Ui.DOUX, 1);
        d.setSingleLine(); d.setEllipsize(TextUtils.TruncateAt.END);
        if (reglages.getBoolean("tags", true)) c.addView(d, Ui.lp(this, Ui.W, Ui.W, 0, ecrits ? 6 : 9));
        c.setFocusable(true);
        c.setContentDescription(t.titre() + ", " + nom(p) + ", " + sous);
        c.setOnClickListener(v -> { choisiMain = true; if (reglages.getBoolean("direct", false)) { lancer(t); return; } choisir(t); if (Series.inconnue(t)) nommer(t, false); else if (sansAffiche() || defile.getScrollY() > Ui.dp(this, 120)) fiche(t); });
        c.setOnLongClickListener(v -> { menuTitre(t, reprise); return true; });
        return c;
    }

    /** Ne télécharge que les images proches de l'écran. */
    private void charger() {
        int marge = Ui.dp(this, 260), haut = racine.getHeight() + marge, large = racine.getWidth() + marge;
        int[] o = new int[2];
        for (int i = 0; i < rangees.getChildCount(); i++) {
            if (!(rangees.getChildAt(i) instanceof HorizontalScrollView)) continue;
            LinearLayout l = (LinearLayout) ((HorizontalScrollView) rangees.getChildAt(i)).getChildAt(0);
            l.getLocationInWindow(o);
            if (o[1] > haut || o[1] + l.getHeight() < 0) continue;
            for (int k = 0; k < l.getChildCount(); k++) {
                View c = l.getChildAt(k);
                int x = o[0] + c.getLeft();
                if (x > large || x + c.getWidth() < -marge) continue;
                ImageView v = (ImageView) ((FrameLayout) ((LinearLayout) c).getChildAt(0)).getChildAt(0);
                if (!(v.getTag() instanceof Titre)) continue;
                String id = image((Titre) v.getTag());
                if (!id.isEmpty()) Img.charger(v, id, false, affiches());
            }
        }
    }

    /** L'identifiant dont montrer l'image. Un titre hors des tendances n'en a pas : il est cherché par son nom, et revoir la pose dès qu'elle est trouvée. */
    private String image(Titre t) { return !t.id.startsWith("local:") || Series.inconnue(t) ? t.id : prive.mode() ? "" : Affiches.identifiant(t.titre(), revoir); }

    private final Runnable revoir = () -> {
        if (isDestroyed()) return;
        charger();
        rafraichirTitres();
        if (choisi != null && choisi.id.startsWith("local:") && (scene.isEmpty() || scene.equals("derniere")) && !sansAffiche()) grande(choisi);
    };

    private void grande(Titre t) { Img.grande(fond, image(t), b -> { if (choisi == t) teinter(b); }); }

    private void choisir(Titre t) { poser(t, ""); }

    /** Un film dans la grande image. La scène « derniere » le présente comme la dernière lecture. */
    private void poser(Titre t, String s) {
        boolean change = t != choisi || !s.equals(scene), derniere = s.equals("derniere");
        choisi = t; scene = s;
        ciel.setVisibility(View.GONE); tableau.cacher();
        ((LinearLayout.LayoutParams) garder.getLayoutParams()).leftMargin = Ui.dp(this, 12);
        fond.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int v = t == null ? View.GONE : View.VISIBLE;
        titre.setVisibility(v); meta.setVisibility(v); regarder.setVisibility(v);
        garder.setVisibility(t == null || prive.mode() ? View.GONE : View.VISIBLE);
        if (t == null) return;
        titre.setText(t.titre());
        titre.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, dispo().equals("compacte") ? 38 : t.titre().length() > 24 ? 44 : 60);
        StringBuilder m = new StringBuilder(t.serie ? "Série" : "Film");
        if (t.id.startsWith("local:")) m.setLength(0);
        if (!t.annee.isEmpty()) m.append(", ").append(t.annee);
        m.append(duree(t, ", "));
        if (derniere) m.insert(0, (t.episode.isEmpty() ? "" : t.episode + "\n") + "Dernière lecture, " + quand(t.vu) + (m.length() == 0 ? "" : "\n"));
        else if (!t.desc.isEmpty()) m.append("\n").append(Character.toUpperCase(t.desc.charAt(0))).append(t.desc.substring(1));
        else if (!genre(t).isEmpty()) m.append("\n").append(genre(t));
        meta.setText(m);
        regarder.setText((derniere ? "Reprendre sur " : "Regarder sur ") + nom(Plat.de(t.plat)));
        gauche = () -> lancer(t);
        droite = () -> { prive.basculerListe(t); remplir(true); };
        garder.setText(prive.dansListe(t.id) ? "Dans ma liste" : "Ajouter à ma liste");
        if (change) {
            fond.setBackgroundColor(t.id.startsWith("local:") ? Plat.de(t.plat).fond : 0);
            if (!sansAffiche()) grande(t);
            catalogue.details(t, () -> { if (choisi == t && scene.equals(s) && !isDestroyed()) poser(t, s); });
        }
    }

    /** Ce que la grande image doit montrer maintenant. Un film touché passe avant, jusqu'au retour à l'accueil. */
    private String voulue() {
        if (sansAffiche() || choisiMain && choisi != null) return "";
        if (lundi()) return "lundi";
        String s = reglages.getString("hero", "");
        return s.equals("derniere") && (prive.mode() || visibles(prive.vus).isEmpty()) ? "" : s;
    }

    /** Le lundi, de l'heure choisie jusqu'à 3 h du matin. */
    private boolean lundi() {
        if (apercu) return true;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.add(java.util.Calendar.HOUR_OF_DAY, -3);
        return reglages.getBoolean("lundiz", false) && c.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.MONDAY
            && c.get(java.util.Calendar.HOUR_OF_DAY) >= reglages.getInt("lundizHeure", 19) - 3 && c.get(java.util.Calendar.DAY_OF_YEAR) != lundiFini;
    }

    static final String[] LUNDIZ = {"salon", "vers", "expedition", "plateau", "golf", "sommet", "manoir", "appel"};
    static final String[] LUNDIZ_NOMS = {"Le salon", "Les vers", "L'expédition", "Le plateau", "Le golf", "Le sommet", "Le manoir", "L'appel"};

    static final String[] FONDS_CLES = {"promenade", "vieuxnice", "port", "paris", "tokyo", "newyork", "montagne", "foret", "ballons", "saturne", "lune", "galaxie", "abysses", "aurore", "lanternes"};
    static final String[] FONDS_NOMS = {"La Promenade", "La vieille ville", "Le port", "Paris", "Tokyo", "New York", "La montagne", "La forêt", "Les montgolfières", "Saturne", "Sur la Lune", "La galaxie", "Les abysses", "L'aurore", "Les lanternes"};
    /** L'illustration choisie, ou vide pour le ciel. « jour » en tire une par jour ; retoucher le dé en donne une autre. */
    private String fondChoisi() {
        String s = reglages.getString("fondImage", "");
        if (s.equals("jour")) s = FONDS_CLES[(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) * 4 + reglages.getInt("de", 0)) % FONDS_CLES.length];
        return Arrays.asList(FONDS_CLES).contains(s) ? "fond_" + s : "";
    }

    /** L'illustration choisie, sinon une différente chaque lundi. */
    private int illustration() {
        int i = reglages.getInt("lundizImage", -1);
        return i >= 0 && i < LUNDIZ.length ? i : (int) (((System.currentTimeMillis() / 86_400_000L + 3) / 7 + reglages.getInt("deLundi", 0)) % LUNDIZ.length);
    }

    void apercuLundi() {
        fermer();
        if (sansAffiche()) { dire("La disposition « Applis d'abord » n'a pas de grande image."); return; }
        apercu = true; choisiMain = false;
        defile.scrollTo(0, 0);
        remplir(true);
    }

    /** La grande image sans film : la soirée Lundiz, une illustration ou le ciel qui suit l'heure. */
    private void decor(String s) {
        boolean lundi = s.equals("lundi");
        String image = lundi ? "lundiz_" + LUNDIZ[illustration()] : fondChoisi();
        scene = s; choisi = null;
        for (View v : new View[] {titre, meta, regarder, garder}) v.setVisibility(View.VISIBLE);
        ciel.setVisibility(image.isEmpty() ? View.VISIBLE : View.GONE);
        titre.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, dispo().equals("compacte") ? 38 : 60);
        fond.animate().cancel(); fond.setTag(null); fond.setImageDrawable(null);
        if (image.isEmpty()) { tableau.cacher(); ciel.actualiser(); teinter(null); } else tableau.montrer(image);
        if (lundi) {
            ((LinearLayout.LayoutParams) garder.getLayoutParams()).leftMargin = Ui.dp(this, 12);
            titre.setText("C'est Lundiz !");
            meta.setText("Les streamers jouent ensemble ce soir.\nVa voir qui est en direct dans tes suivis.");
            regarder.setText("Mes suivis sur Twitch");
            gauche = this::suivis;
            garder.setText("Revoir les films");
            droite = () -> {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.add(java.util.Calendar.HOUR_OF_DAY, -3);
                if (!apercu) lundiFini = c.get(java.util.Calendar.DAY_OF_YEAR);
                apercu = false;
                remplir(true);
            };
            return;
        }
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        titre.setText(h < 5 ? "Bonne nuit" : h < 18 ? "Bonjour" : "Bonsoir");
        String d = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(new Date());
        d = Character.toUpperCase(d.charAt(0)) + d.substring(1);
        List<Titre> vus = prive.mode() ? new ArrayList<>() : visibles(prive.vus);
        Titre t = vus.isEmpty() ? null : vus.get(0);
        boolean dite = reglages.getBoolean("date", true);
        meta.setText(t == null ? dite ? "" : d : (dite ? "" : d + "\n") + "Tu regardais " + t.titre() + ".");
        meta.setVisibility(meta.length() == 0 ? View.GONE : View.VISIBLE);
        regarder.setVisibility(t == null ? View.GONE : View.VISIBLE);
        if (t != null) { regarder.setText("Reprendre sur " + nom(Plat.de(t.plat))); gauche = () -> lancer(t); }
        garder.setVisibility(View.GONE);
    }

    private static final String TWITCH = "tv.twitch.android.app", XTRA = "com.github.andreyasadchy.xtra";

    /** L'appli qu'Android ouvre pour un lien twitch.tv. Si c'est un navigateur, l'appli Twitch installée passe devant. */
    private String appliTwitch() {
        PackageManager pm = getPackageManager();
        android.content.pm.ResolveInfo r = pm.resolveActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.twitch.tv/directory/following")).addCategory(Intent.CATEGORY_BROWSABLE), PackageManager.MATCH_DEFAULT_ONLY);
        String s = r == null ? "" : r.activityInfo.packageName;
        return s.equals(XTRA) || !s.equals(TWITCH) && pm.getLaunchIntentForPackage(TWITCH) == null ? XTRA : TWITCH;
    }

    /** Les chaînes suivies dans Twitch ; Xtra n'a pas de lien vers elles, il s'ouvre sur sa page de départ. */
    private void suivis() {
        Intent x = appliTwitch().equals(XTRA) ? getPackageManager().getLaunchIntentForPackage(XTRA) : null;
        if (x != null) { startActivity(x); return; }
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.twitch.tv/directory/following")).setPackage(TWITCH)); }
        catch (android.content.ActivityNotFoundException e) { if (!Plat.de("twitch").ouvrir(this, null) && Plat.de("twitch").installe(this) == null) dire("Twitch n'est pas installé."); }
    }

    /** Sans grande affiche à l'écran, les détails et les actions s'ouvrent dans une fenêtre. */
    private void fiche(Titre t) {
        AlertDialog.Builder a = new AlertDialog.Builder(this).setTitle(t.titre()).setMessage(meta.getText())
            .setPositiveButton(regarder.getText(), (d, w) -> lancer(t)).setNegativeButton("Fermer", null);
        if (!prive.mode()) a.setNeutralButton(prive.dansListe(t.id) ? "Retirer de ma liste" : "Ajouter à ma liste", (d, w) -> { prive.basculerListe(t); remplir(true); });
        a.show();
    }

    static String duree(Titre t, String avant) {
        if (t.minutes <= 0) return "";
        return avant + (t.minutes < 60 ? t.minutes + " min" : t.minutes / 60 + " h" + (t.minutes % 60 == 0 ? "" : String.format(Locale.FRANCE, " %02d", t.minutes % 60)));
    }

    private static final Map<String, String> GENRES = new HashMap<>();
    static {
        String[] g = {"Action", "Action", "Adventure", "Aventure", "Animation", "Animation", "Biography", "Biographie", "Comedy", "Comédie", "Crime", "Policier",
            "Documentary", "Documentaire", "Drama", "Drame", "Family", "Famille", "Fantasy", "Fantastique", "History", "Histoire", "Horror", "Horreur",
            "Music", "Musique", "Musical", "Comédie musicale", "Mystery", "Mystère", "Romance", "Romance", "Sci-Fi", "Science-fiction", "Sci-fi", "Science-fiction", "Sport", "Sport",
            "Thriller", "Thriller", "War", "Guerre", "Western", "Western", "Reality-TV", "Téléréalité", "Short", "Court métrage"};
        for (int i = 0; i < g.length; i += 2) GENRES.put(g[i], g[i + 1]);
    }

    static String genreFr(String g) { return GENRES.getOrDefault(g, g); }

    private static String genre(Titre t) {
        Set<String> s = new LinkedHashSet<>();
        // Le catalogue glisse parfois un code interne (« eur ») parmi les genres.
        for (String g : t.genres) if (s.size() < 2 && !g.matches("\\p{Ll}{1,3}")) s.add(genreFr(g));
        return String.join(", ", s);
    }

    private static String quand(long t) {
        long j = (System.currentTimeMillis() - t) / 86_400_000L;
        return j < 1 ? "ouvert récemment" : j == 1 ? "ouvert hier" : "ouvert il y a " + j + " jours";
    }

    private void lancer(Titre t) {
        Plat p = Plat.de(t.plat);
        if (p.installe(this) == null) { dire(p.nom + " n'est pas installé."); return; }
        prive.noter(t, null);
        finVue = 0; choisiMain = false;
        if (!p.ouvrir(this, t)) dire("Lien direct introuvable. Cherche « " + t.titre() + " » dans " + p.nom + ".");
    }

    void dire(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void veille() {
        montrer(new Horloge(this, new Horloge.Hote() {
            @Override public void toucher(Titre t) { fermer(); if (t != null) { choisiMain = true; choisir(t); } }
            @Override public void lumineux(boolean oui) { luminosite(oui ? -1f : .03f); }
        }));
    }

    // ---- Au lit

    /** Batterie et heure de pause : l'accueil cache la barre d'état d'Android. */
    private void actualiserEtat() {
        List<String> l = new ArrayList<>();
        if (reglages.getBoolean("batterie", true)) {
            android.os.BatteryManager b = getSystemService(android.os.BatteryManager.class);
            l.add(b.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) + " %" + (b.isCharging() ? ", en charge" : ""));
        }
        long f = Minuteur.fin(this);
        if (f > 0) l.add("Pause à " + new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(f)));
        etat.setText(String.join("   ", l));
    }

    /** L'éclairage nocturne d'Android, qui couvre aussi les vidéos. Lu seulement : Android le programme et le règle. */
    private boolean nocturne() {
        try { return Settings.Secure.getInt(getContentResolver(), "night_display_activated", 0) == 1; } catch (SecurityException e) { return false; }
    }

    private void basculerNocturne() {
        // Android réserve ce réglage au système, sauf si l'autorisation a été donnée depuis un ordinateur.
        if (checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) { reglageAndroid(Settings.ACTION_NIGHT_DISPLAY_SETTINGS); return; }
        Settings.Secure.putInt(getContentResolver(), "night_display_activated", nocturne() ? 0 : 1);
        remplirRonds();
    }

    /** Option : un autre film en grand chaque minute, tant qu'on n'en a pas choisi un. */
    private void tourner() {
        if (!reglages.getBoolean("tourne", false) || !scene.isEmpty() || choisiMain || calque != null || glisser.enCours() || choisi == null || sansAffiche() || defile.getScrollY() > 0) return;
        List<Titre> l = pourToi();
        if (l.isEmpty()) return;
        int i = 0;
        while (i < l.size() && !l.get(i).id.equals(choisi.id)) i++;
        choisir(l.get((i + 1) % l.size()));
    }

    private void luminosite(float v) {
        android.view.WindowManager.LayoutParams p = getWindow().getAttributes();
        p.screenBrightness = v;
        getWindow().setAttributes(p);
    }

    // ---- Plateformes

    List<Plat> plateformes() {
        Set<String> retirees = Plat.retirees(reglages), d = discretes();
        List<Plat> r = new ArrayList<>();
        for (Plat p : ordre()) {
            String s = p.installe(this);
            if (s == null || retirees.contains(p.cle) || d.contains(s)) continue;
            // Xtra ajouté à côté de Twitch : si Twitch est désinstallé, sa tuile ouvre Xtra et une seule suffit.
            Plat connue = p.ajoutee() ? Plat.duPaquet(s) : null;
            if (connue == null || retirees.contains(connue.cle) || !s.equals(connue.installe(this))) r.add(p);
        }
        return r;
    }

    /** Une appli discrète ne doit apparaître nulle part sans le code. */
    boolean discrete(Plat p) { String s = p.installe(this); return s != null && discretes().contains(s); }

    List<Plat> ordre() {
        List<Plat> r = new ArrayList<>();
        for (String c : reglages.getString("ordre", "").split(",")) { Plat p = Plat.de(c); if (p != null) r.add(p); }
        for (Plat p : Plat.toutes()) if (!r.contains(p)) r.add(p);
        return r;
    }

    private final Map<String, android.graphics.Bitmap> logos = new HashMap<>();

    private android.graphics.Bitmap logo(Plat p) {
        String s = p.installe(this);
        if (s == null) return null;
        return logos.computeIfAbsent(s, k -> {
            android.graphics.Bitmap b = Apparence.icone(this, k);
            if (b != null) return b;
            if (Site.est(k)) return Site.icone(this, k);
            try { return Ui.pleine(this, getPackageManager().getApplicationIcon(k), Ui.dp(this, 140)); }
            catch (PackageManager.NameNotFoundException e) { return null; }
        });
    }

    private final Map<String, android.graphics.Bitmap> icones = new HashMap<>();

    android.graphics.Bitmap icone(String s) throws PackageManager.NameNotFoundException {
        if (Site.est(s)) { android.graphics.Bitmap x = Apparence.icone(this, s); return x != null ? x : Site.icone(this, s); }
        PackageManager pm = getPackageManager();
        String k = s + pm.getPackageInfo(s, 0).lastUpdateTime + Ui.SURFACE;
        android.graphics.Bitmap b = icones.get(k);
        if (b == null) b = Apparence.icone(this, s);
        if (b == null) b = Ui.pleine(this, pm.getApplicationIcon(s), Ui.dp(this, 60));
        icones.put(k, b);
        return b;
    }

    /** Le nom choisi pour une plateforme, sinon le sien. */
    String nom(Plat p) { String s = p.installe(this); return s == null ? p.nom : Apparence.nom(reglages, s, p.nom); }
    private String nom(String s, CharSequence defaut) { return Apparence.nom(reglages, s, defaut.toString()); }

    void habiller(String s, String defaut) {
        if (Site.est(s)) { montrer(new Apparence(this, s, defaut, Site.icone(this, s))); return; }
        try { montrer(new Apparence(this, s, defaut, Ui.pleine(this, getPackageManager().getApplicationIcon(s), Ui.dp(this, 140)))); }
        catch (PackageManager.NameNotFoundException e) { /* désinstallée entre-temps */ }
    }

    void apparenceChangee() { logos.clear(); icones.clear(); fermer(); signature = ""; remplir(true); }

    @SuppressWarnings("deprecation")
    void choisirImage(java.util.function.Consumer<Uri> suite) {
        apresImage = suite;
        try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), IMAGE); }
        catch (android.content.ActivityNotFoundException e) { dire("Aucune appli ne peut ouvrir tes images."); }
    }

    private float rayon() { return new float[] {.21f, .5f, .06f}[reglages.getInt("forme", 0)]; }

    ImageView carre(Plat p, float taille, float rayon) {
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.FIT_XY);
        v.setBackgroundColor(p.fond);
        v.setImageBitmap(logo(p));
        Ui.arrondir(v, rayon);
        v.setLayoutParams(Ui.lp(this, taille, taille, 0, 0));
        return v;
    }

    private void remplirTuiles() {
        tuiles.removeAllViews();
        List<Plat> l = plateformes();
        boolean droit = dispo().equals("colonne"), enLigne = !droit && !(tuiles instanceof GridLayout);
        // Adaptées à la largeur, les applis tiennent d'un bord à l'autre. À taille fixe, la rangée défile si elle déborde.
        int n0 = l.size(), taille = !enLigne || n0 == 0 ? tuile() : reglages.getBoolean("tuileLargeur", true) ? Math.max(64, Math.min(160, (largeurEcran - 96 - 16 * (n0 - 1)) / n0)) : tuile();
        for (Plat p : l) {
            LinearLayout c = Ui.pile(this, true);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView v = carre(p, taille, taille * rayon());
            v.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x40FFFFFF), null, Ui.forme(this, -1, taille * rayon())));
            c.addView(v);
            String nom = nom(p);
            TextView n = Ui.texte(this, nom, 15, Ui.ENCRE, 2);
            n.setSingleLine(); n.setEllipsize(TextUtils.TruncateAt.END);
            if (reglages.getBoolean("nomsApplis", true)) c.addView(n, Ui.lp(this, Ui.W, Ui.W, 0, 9));
            c.setFocusable(true); c.setContentDescription(nom);
            c.setOnClickListener(x -> { if (!p.ouvrir(this, null) && p.ajoutee()) dire(nom + " ne s'ouvre plus. Retire-le, puis ajoute-le de nouveau depuis le navigateur."); });
            Glisser.marquer(c, p.cle);
            c.setOnLongClickListener(x -> {
                Glisser.Prise g = new Glisser.Prise();
                g.rang = tuiles; g.menu = () -> menuPlat(p);
                g.zone = "Lâche ici pour retirer " + nom; g.action = () -> retirer(p, () -> remplir(true));
                g.ordre = k -> { List<String> o = new ArrayList<>(); for (Plat y : ordre()) o.add(y.cle); reglages.edit().putString("ordre", String.join(",", Glisser.fusion(o, k))).apply(); };
                return glisser.prendre(x, g);
            });
            if (tuiles instanceof GridLayout) {
                GridLayout.LayoutParams g = new GridLayout.LayoutParams();
                g.width = Ui.dp(this, taille + 16); g.setMargins(0, 0, Ui.dp(this, 8), Ui.dp(this, 20));
                tuiles.addView(c, g);
            } else {
                boolean debut = tuiles.getChildCount() == 0;
                // À partir de cinq applis, l'espace restant se partage entre elles ; en dessous, elles restent à gauche.
                if (enLigne && !debut) tuiles.addView(new Space(this), new LinearLayout.LayoutParams(Ui.dp(this, n0 < 5 ? 28 : 12), 1, n0 < 5 ? 0 : 1));
                tuiles.addView(c, Ui.lp(this, taille + (droit ? 28 : 0), Ui.W, 0, debut || !droit ? 0 : 18));
            }
        }
    }

    private List<String> listePlateformes() { List<String> l = new ArrayList<>(Arrays.asList(reglages.getString("plateformes", "").split(","))); l.remove(""); return l; }

    /**
     * Une appli quelconque dans la rangée des plateformes. Si l'accueil la connaît déjà, il suffit de la remettre.
     * Sauf quand la tuile connue ouvre une autre appli (Twitch, avec Xtra installé à côté) : elle reçoit alors la sienne.
     */
    void ajouterPlateforme(String s) {
        Plat p = Plat.duPaquet(s);
        boolean connue = p != null && s.equals(p.installe(this));
        List<String> l = listePlateformes();
        if (!connue && !l.contains(s)) l.add(s);
        Set<String> m = Plat.retirees(reglages);
        m.remove(connue ? p.cle : "app:" + s);
        reglages.edit().putString("plateformes", String.join(",", l)).putStringSet("masquees", m).apply();
        Plat.charger(this, reglages);
    }

    /** Enlève une plateforme de l'accueil. L'appli reste installée et se remet depuis « Personnaliser » ; une web app est oubliée, donc confirmée. */
    void retirer(Plat p, Runnable suite) {
        String s = p.installe(this), nom = nom(p);
        if (s != null && Site.est(s)) {
            new AlertDialog.Builder(this).setTitle("Retirer " + nom + " ?").setMessage("Pour la remettre, il faudra l'ajouter de nouveau depuis le navigateur.")
                .setPositiveButton("Retirer", (d, w) -> { Site.retirer(this, s); oublierPlateforme(p, s); suite.run(); }).setNegativeButton("Annuler", null).show();
            return;
        }
        oublierPlateforme(p, s);
        dire(nom + " est retiré. Tu peux le remettre dans Personnaliser.");
        suite.run();
    }

    private void oublierPlateforme(Plat p, String s) {
        List<String> l = listePlateformes();
        l.remove(s);
        Set<String> m = Plat.retirees(reglages);
        if (!p.ajoutee()) m.add(p.cle);
        reglages.edit().putString("plateformes", String.join(",", l)).putStringSet("masquees", m).apply();
        Plat.charger(this, reglages);
    }

    /** Un site s'installe depuis le navigateur, qui le propose ensuite à l'accueil (voir Epingle). */
    void ajouterSite() {
        if (!parDefaut()) { dire("Choisis d'abord cet accueil comme accueil par défaut : Android ne propose les web apps qu'à lui."); return; }
        android.widget.EditText e = new android.widget.EditText(this);
        e.setSingleLine(); e.setHint("Adresse du site"); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        f.addView(e);
        AlertDialog a = new AlertDialog.Builder(this).setTitle("Ajouter une web app").setView(f)
            .setMessage("1. Écris son adresse, puis touche Ouvrir.\n2. Dans le menu du navigateur, choisis « Ajouter à l'écran d'accueil » ou « Installer », parfois rangé sous « Plus ».\n3. Reviens ici et confirme.\n\nDans Firefox, tes extensions fonctionnent aussi dans ces web apps, comme le bloqueur de publicités uBlock Origin.")
            .setPositiveButton("Ouvrir", (d, w) -> {
                String s = e.getText().toString().trim();
                if (s.isEmpty()) return;
                if (!s.matches("(?i)https?://.*")) s = "https://" + s;
                reglages.edit().putString("siteAdresse", s).putLong("siteQuand", System.currentTimeMillis()).apply();
                web(s);
            })
            .setNeutralButton("uBlock Origin", (d, w) -> web("https://addons.mozilla.org/fr/android/addon/ublock-origin/")).setNegativeButton("Annuler", null).create();
        Ui.valider(a, e, android.view.inputmethod.EditorInfo.IME_ACTION_GO);
    }

    private void web(String s) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(s)).addCategory(Intent.CATEGORY_BROWSABLE)); }
        catch (android.content.ActivityNotFoundException e) { dire("Aucun navigateur trouvé."); }
    }

    /** La fiche de l'appli dans le magasin installé (Aurora Store, Play Store…), sinon sur le web. */
    void magasin(String s) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + s))); }
        catch (android.content.ActivityNotFoundException e) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + s))); }
            catch (android.content.ActivityNotFoundException f) { dire("Aucun magasin d'applis trouvé."); }
        }
    }

    private void menuPlat(Plat p) {
        choix(nom(p), new String[] {"Changer le nom ou l'icône", "Déplacer à gauche", "Déplacer à droite", "Retirer de l'accueil"}, i -> {
            if (i == 0) { habiller(p.installe(this), p.nom); return; }
            if (i == 3) { retirer(p, () -> remplir(true)); return; }
            List<Plat> v = plateformes(), o = ordre();
            int a = v.indexOf(p), b = a + (i == 1 ? -1 : 1);
            if (b < 0 || b >= v.size()) return;
            Collections.swap(o, o.indexOf(p), o.indexOf(v.get(b)));
            List<String> c = new ArrayList<>();
            for (Plat x : o) c.add(x.cle);
            reglages.edit().putString("ordre", String.join(",", c)).apply();
            remplir(true);
        });
    }

    // ---- Applis épinglées et autres applis

    List<String> listeRonds() { return new ArrayList<>(Arrays.asList(reglages.getString("ronds", String.join(",", RONDS)).split(","))); }
    private void garderRonds(List<String> l) { reglages.edit().putString("ronds", String.join(",", l)).apply(); }
    /** Toutes les applis qui s'ouvrent, par nom affiché, sans les discrètes. */
    java.util.LinkedHashMap<String, String> applis() {
        PackageManager pm = getPackageManager();
        Set<String> d = discretes();
        java.util.TreeMap<String, String> noms = new java.util.TreeMap<>(java.text.Collator.getInstance(Locale.FRANCE));
        for (android.content.pm.ResolveInfo i : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String s = i.activityInfo.packageName;
            if (!s.equals(getPackageName()) && !d.contains(s) && !noms.containsValue(s)) { String n = nom(s, i.activityInfo.applicationInfo.loadLabel(pm)); noms.put(noms.containsKey(n) ? n + " " + s : n, s); }
        }
        java.util.LinkedHashMap<String, String> r = new java.util.LinkedHashMap<>();
        noms.forEach((n, s) -> r.put(s, n));
        return r;
    }

    /** L'accueil de LineageOS, sans changer l'accueil par défaut : c'est lui qui range la barre visible dans les autres applis. */
    static final android.content.ComponentName NATIF = new android.content.ComponentName("com.android.launcher3", "com.android.launcher3.uioverrides.QuickstepLauncher");

    boolean natif() {
        try { getPackageManager().getActivityInfo(NATIF, 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    void barreNative() {
        List<String> l = new ArrayList<>();
        java.util.Map<String, String> noms = applis();
        for (String s : listeRonds()) if (noms.containsKey(s)) l.add(noms.get(s));
        new AlertDialog.Builder(this).setTitle("Régler la barre d'Android")
            .setMessage("L'accueil d'Android va s'ouvrir. Maintiens une appli puis pose-la dans sa barre du bas, ou sors-en une. Reviens avec le bouton Accueil.\n\nÀ y mettre, dans l'ordre :\n" + String.join(", ", l))
            .setPositiveButton("Ouvrir", (d, w) -> {
                try { startActivity(new Intent(Intent.ACTION_MAIN).setComponent(NATIF).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (android.content.ActivityNotFoundException | SecurityException e) { dire("L'accueil d'Android ne s'ouvre pas depuis ici."); }
            }).setNegativeButton("Annuler", null).show();
    }

    private Set<String> discretes() { return new HashSet<>(reglages.getStringSet("discretes", Collections.emptySet())); }

    private void remplirRonds() {
        ronds.removeAllViews();
        epingles.removeAllViews();
        outils.removeAllViews();
        PackageManager pm = getPackageManager();
        Set<String> d = discretes();
        if (barreBas()) for (String s : listeRonds()) {
            if (d.contains(s) || s.isEmpty() || pm.getLaunchIntentForPackage(s) == null) continue;
            try {
                CharSequence label = pm.getApplicationInfo(s, 0).loadLabel(pm);
                String nom = nom(s, label);
                ImageView v = Ui.rond(this, tailleDock(), nom, x -> ouvrirAppli(s));
                v.setImageBitmap(icone(s));
                v.setScaleType(ImageView.ScaleType.FIT_XY);
                Glisser.marquer(v, s);
                v.setOnLongClickListener(x -> {
                    Glisser.Prise g = new Glisser.Prise();
                    g.rang = epingles; g.menu = () -> menuAppli(s, nom, label.toString());
                    g.zone = "Lâche ici pour retirer " + nom + " de la barre";
                    g.action = () -> { List<String> l = listeRonds(); l.remove(s); garderRonds(l); };
                    g.ordre = k -> garderRonds(Glisser.fusion(listeRonds(), k));
                    return glisser.prendre(x, g);
                });
                if (epingles.getChildCount() == 0) {
                    View trait = new View(this);
                    trait.setBackground(Ui.forme(this, getColor(R.color.barre_trait), 1));
                    trait.setTranslationY(Ui.dp(this, -2));
                    epingles.addView(trait, Ui.lp(this, 2, 27 * echelleDock(), 15 * echelleDock(), 0));
                }
                epingles.addView(v, Ui.lp(this, tailleDock(), tailleDock(), (epingles.getChildCount() == 1 ? 26.5f : 23) * echelleDock(), 0));
            } catch (PackageManager.NameNotFoundException e) { /* désinstallée entre-temps */ }
        }
        portraitAmi = null; pileAmis = null;
        for (String c : accesChoisis()) if (c.equals("ami")) poserAmi(); else if (c.equals("pile")) poserPile(); else { Acces a = acces(c); habillerRond(rondIcone(a.icone, a.nom, a.allume, v -> a.action.run()), a.appli); }
        if (!barreBas() && !accesChoisis().contains("applis")) rondIcone(R.drawable.ic_plus, "Toutes les applis", false, v -> autres(false));
    }

    // ---- Accès rapides, en haut à droite. L'ordre et le choix se font dans Personnaliser.

    static final String[] ACCES = {"detente", "minuteur", "prive", "regler", "filtre", "muet", "volume", "affichage", "wifi", "bluetooth", "horloge", "twitch", "hasard", "applis", "android", "discord", "amis", "pile", "ami"};

    static final class Acces {
        final String court, nom; final int icone; final boolean allume; final Runnable action;
        /** Une appli dont le logo remplace l'icône, ou null. */
        String appli;
        /** court s'écrit sous le bouton dans les paramètres, nom est lu par TalkBack. */
        Acces(String court, String nom, int icone, boolean allume, Runnable action) { this.court = court; this.nom = nom; this.icone = icone; this.allume = allume; this.action = action; }
    }

    List<String> accesChoisis() {
        List<String> l = new ArrayList<>();
        for (String c : reglages.getString("acces", "detente,minuteur,prive,discord,regler").split(",")) if (Arrays.asList(ACCES).contains(c) && !l.contains(c)) l.add(c);
        // Sans lui, plus moyen de revenir ici.
        if (!l.contains("regler")) l.add("regler");
        return l;
    }

    Acces acces(String c) {
        android.media.AudioManager son = getSystemService(android.media.AudioManager.class);
        switch (c) {
            case "detente": return new Acces("Détente", "Mode détente", R.drawable.ic_detente, Detente.joue(), this::detente);
            case "minuteur": return new Acces("Minuteur", "Minuteur de sommeil", R.drawable.ic_lune, Minuteur.fin(this) > 0, () -> soiree(false));
            case "prive": return new Acces("Titres à reprendre", "Titres à reprendre, " + (prive.mode() ? "désactivés" : "activés"), prive.mode() ? R.drawable.ic_oeil_barre : R.drawable.ic_oeil, !prive.mode(), this::titres);
            case "filtre": {
                boolean oui = nocturne();
                return new Acces("Éclairage nocturne", oui ? "Éclairage nocturne, activé" : "Éclairage nocturne, désactivé", R.drawable.ic_bougie, oui, this::basculerNocturne);
            }
            case "muet": {
                boolean oui = son.isStreamMute(android.media.AudioManager.STREAM_MUSIC);
                return new Acces("Muet", oui ? "Remettre le son" : "Couper le son", R.drawable.ic_muet, oui, () -> {
                    son.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_TOGGLE_MUTE, android.media.AudioManager.FLAG_SHOW_UI);
                    remplirRonds();
                });
            }
            case "volume": return new Acces("Volume", "Volume", R.drawable.ic_volume, false, () -> son.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_SAME, android.media.AudioManager.FLAG_SHOW_UI));
            case "affichage": return new Acces("Luminosité", "Réglages de luminosité", R.drawable.ic_soleil, false, () -> reglageAndroid(Settings.ACTION_DISPLAY_SETTINGS));
            case "wifi": return new Acces("Wi-Fi", "Réglages Wi-Fi", R.drawable.ic_wifi, false, () -> reglageAndroid(Settings.Panel.ACTION_INTERNET_CONNECTIVITY));
            case "bluetooth": return new Acces("Bluetooth", "Réglages Bluetooth", R.drawable.ic_bluetooth, false, () -> reglageAndroid(Settings.ACTION_BLUETOOTH_SETTINGS));
            case "horloge": return new Acces("Horloge", "Horloge en grand", R.drawable.ic_horloge, false, this::veille);
            case "twitch": return new Acces("Suivis Twitch", "Mes suivis sur Twitch", R.drawable.ic_direct, false, this::suivis);
            case "hasard": return new Acces("Un film au hasard", "Proposer un film au hasard", R.drawable.ic_de, false, () -> {
                List<Titre> l = pourToi();
                if (l.isEmpty()) { dire("Les catalogues ne sont pas encore reçus."); return; }
                Titre t = l.get(new java.util.Random().nextInt(l.size()));
                if (sansAffiche()) { choisir(t); fiche(t); return; }
                choisiMain = true; choisir(t); defile.smoothScrollTo(0, 0);
            });
            case "discord": {
                Presence.Lecture l = Presence.courante();
                Acces a = new Acces("Rich Presence", l == null ? "Discord Rich Presence" : "Discord Rich Presence, montre " + l.nom, R.drawable.ic_discord, false, this::discord);
                if (l != null) a.appli = l.paquet;
                return a;
            }
            case "amis": return new Acces("Amis Discord", "Amis Discord connectés", R.drawable.ic_amis, false, this::amis);
            case "pile": return new Acces("Photos des amis", "Photos des amis Discord connectés", R.drawable.ic_pile, false, this::amis);
            case "ami": return new Acces("Un ami Discord", "Un ami Discord et son statut", R.drawable.ic_ami, false, this::amis);
            case "applis": return new Acces("Toutes les applis", "Tiroir d'applis", R.drawable.ic_applis, false, () -> autres(false));
            case "android": return new Acces("Paramètres Android", "Paramètres d'Android", R.drawable.ic_engrenage, false, () -> reglageAndroid(Settings.ACTION_SETTINGS));
            default: return new Acces("Personnaliser", "Personnaliser l'accueil", R.drawable.ic_regler, false, this::personnaliser);
        }
    }

    /** Prévient avant de passer en mode privé, qui vide l'accueil de ses rangées personnelles. En sortir ne demande rien. */
    private void basculerPrive() {
        if (prive.mode()) { prive(false); return; }
        new AlertDialog.Builder(this).setTitle("Désactiver les titres à reprendre ?")
            .setMessage("« Reprendre », « Ma liste », « Pour toi » et tes chaînes Twitch disparaissent de l'accueil, et les titres que tu regardes ne sont plus notés.\n\nRien n'est effacé : touche l'œil barré, puis rallume « Noter ce que je regarde », pour tout retrouver.")
            .setPositiveButton("Désactiver", (d, w) -> prive(true)).setNegativeButton("Annuler", null).show();
    }

    private void prive(boolean oui) {
        prive.mode(oui);
        if (oui) Presence.arreter(this); else Suivi.maintenant();
        suivreAmis();
        choisi = null;
        remplir(true); remplirRonds();
        if (refaireTitres != null) refaireTitres.run();
        dire(oui ? "Rien n'est noté." : "Les titres sont de nouveau notés.");
    }

    private Runnable refaireTitres;

    /** Ce que l'œil ouvre : l'état du suivi, les autorisations et le bouton pour couper. */
    private void titres() {
        LinearLayout p = Ui.pile(this, true);
        p.setPadding(Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 56));
        garnirTitres(p);
        montrer(new Feuille(this, null, p, this::fermer));
        refaireTitres = () -> { if (p.isAttachedToWindow()) { p.removeAllViews(); garnirTitres(p); } };
    }

    /** Une amélioration, jamais nécessaire : le nom lu à l'écran dans les plateformes installées qui ne le transmettent pas (voir Ecran). */
    private void reconnaissance(LinearLayout p) {
        List<String> noms = new ArrayList<>();
        for (String x : Ecran.PLATEFORMES) { Plat n = Plat.de(x); if (n.installe(this) != null && !discrete(n)) noms.add(n.nom); }
        if (noms.isEmpty()) return;
        LinearLayout c = carteDetente(p, "Amélioration");
        int d = noms.size() - 1;
        String l = d == 0 ? noms.get(0) : String.join(", ", noms.subList(0, d)) + " et " + noms.get(d);
        c.addView(Perso.ligneInterrupteur(this, "Reconnaissance améliorée des séries (bêta)", Ecran.actif(this), o -> {
            if (!o) { if (!Ecran.couper()) reglageAndroid(Settings.ACTION_ACCESSIBILITY_SETTINGS); getWindow().getDecorView().postDelayed(this::rafraichirTitres, 400); return; }
            new AlertDialog.Builder(this).setTitle("Reconnaissance améliorée des séries")
                .setMessage("Dans la liste qui s'ouvre, touche « Night Owl : nom des séries », puis active-la. Android l'annonce comme un accès large, car il ne propose rien de plus réduit. " + (noms.contains("Netflix") ? "Netflix est lu hors du lecteur vidéo, car il n'y montre pas ce nom. Les autres ne sont lus que dans leur lecteur. " : "Seul leur lecteur vidéo est lu. ") + "Seuls la série et l'épisode sont retenus, et rien ne l'est quand les titres à reprendre sont désactivés.")
                .setPositiveButton("Ouvrir le réglage", (x, w) -> reglageAndroid(Settings.ACTION_ACCESSIBILITY_SETTINGS)).setNegativeButton("Annuler", null).show();
        }), Ui.lp(this, Ui.M, Ui.W, 0, 6));
        texteDiscord(c, l + (d > 0 ? " ne donnent" : " ne donne") + " pas toujours le nom de la série. Cette amélioration le lit à l'écran, pour trouver plus de noms et d'images. Sans elle, l'historique fonctionne, et tu peux corriger chaque titre toi-même.");
    }

    private boolean toutHistorique;

    private void garnirTitres(LinearLayout p) {
        LinearLayout l = Ui.pile(this, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.texte(this, "Titres à reprendre", 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        l.addView(t);
        TextView b = Ui.texte(this, "Bêta", 15, Ui.FOND, 3);
        b.setBackground(Ui.forme(this, Ui.SOLEIL, 12)); b.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
        l.addView(b, Ui.lp(this, Ui.W, Ui.W, 14, 0));
        p.addView(l);
        p.addView(Ui.texte(this, "L'accueil note ce que tu regardes pour le reprendre plus vite. Certains titres peuvent manquer ou être mal reconnus.", 18, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 8));

        boolean coupe = prive.mode();
        LinearLayout c = Ui.pile(this, true);
        c.setBackground(Ui.forme(this, Ui.CARTE, 24)); c.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 18));
        p.addView(c, Ui.lp(this, Ui.M, Ui.W, 0, 24));
        c.addView(Perso.ligneInterrupteur(this, "Noter ce que je regarde", !coupe, o -> basculerPrive()));
        texteDiscord(c, coupe ? "Rien n'est noté, et « Reprendre », « Ma liste » et « Pour toi » sont cachés. Tes titres sont toujours là." : "Tes titres sont notés sur la tablette, chiffrés. Leur nom sert aussi à chercher leur image en ligne.");
        if (coupe) return;
        if (!Suivi.actif(this)) {
            texteDiscord(c, "Il manque une autorisation : sans elle, seuls les films lancés depuis l'accueil sont notés.");
            c.addView(Ui.bouton(this, "Autoriser", Ui.SOLEIL, Ui.FOND, 48, 17, v -> expliquerSuivi()), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        }
        historique(p);
        reconnaissance(p);
    }

    // ---- L'historique et ses corrections

    private void historique(LinearLayout p) {
        List<Titre> l = visibles(prive.vus);
        LinearLayout c = carteDetente(p, "Historique");
        if (l.isEmpty()) { texteDiscord(c, "Rien pour l'instant. Ce que tu regardes apparaîtra ici."); return; }
        int n = toutHistorique ? l.size() : Math.min(5, l.size());
        for (int i = 0; i < n; i++) c.addView(ligneHistorique(l.get(i)), Ui.lp(this, Ui.M, Ui.W, 0, i == 0 ? 8 : 4));
        LinearLayout b = Ui.pile(this, false);
        if (l.size() > 5) b.addView(Ui.bouton(this, toutHistorique ? "Réduire" : "Voir les " + l.size() + " titres", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { toutHistorique = !toutHistorique; refaireTitres.run(); }), Ui.lp(this, Ui.W, Ui.W, 0, 0));
        b.addView(Ui.bouton(this, "Effacer l'historique", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> new AlertDialog.Builder(this).setTitle("Effacer l'historique ?")
            .setMessage("Les titres de « Reprendre » seront supprimés de la tablette. « Ma liste » et tes corrections restent. C'est définitif.")
            .setPositiveButton("Effacer", (d, w) -> { prive.viderHistorique(); choisi = null; titresChanges(); }).setNegativeButton("Annuler", null).show()), Ui.lp(this, Ui.W, Ui.W, l.size() > 5 ? 10 : 0, 0));
        c.addView(b, Ui.lp(this, Ui.W, Ui.W, 0, 14));
    }

    private void titresChanges() { remplir(true); rafraichirTitres(); }

    private void rafraichirTitres() { if (refaireTitres != null && !isDestroyed()) refaireTitres.run(); }

    private String episode(Titre t) { return t.brut.isEmpty() ? t.episode : prive.numero(t, t.brut, Series.corriger(t, t.brut, this::rafraichirTitres)); }

    private View ligneHistorique(Titre t) {
        LinearLayout l = Ui.pile(this, false);
        l.setGravity(Gravity.CENTER_VERTICAL); l.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP); v.setBackgroundColor(Ui.SURFACE); Ui.arrondir(v, 10);
        Img.charger(v, image(t), false, true);
        l.addView(v, Ui.lp(this, 60, 88, 0, 0));
        LinearLayout x = Ui.pile(this, true);
        x.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        x.addView(Ui.texte(this, t.annee.isEmpty() ? t.titre() : t.titre() + " (" + t.annee + ")", 19, Ui.ENCRE, 2));
        String e = episode(t);
        if (!e.isEmpty()) x.addView(Ui.texte(this, e, 16, Ui.ENCRE, 1), Ui.lp(this, Ui.W, Ui.W, 0, 4));
        x.addView(Ui.texte(this, nom(Plat.de(t.plat)) + ", " + moment(t.vu) + (prive.corrigee(t) ? ", corrigé par toi" : ""), 15, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 4));
        if (t.position > 0) {
            boolean total = t.duree > 0 && t.position <= t.duree;
            x.addView(Ui.texte(this, "Arrêté à " + minutes(t.position) + (total ? " sur " + minutes(t.duree) : ""), 15, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 4));
            if (total) {
                LinearLayout barre = Ui.pile(this, false);
                barre.setBackground(Ui.forme(this, Ui.SURFACE, 2)); barre.setWeightSum(1);
                View fait = new View(this);
                fait.setBackground(Ui.forme(this, Ui.SOLEIL, 2));
                barre.addView(fait, new LinearLayout.LayoutParams(0, Ui.M, (float) t.position / t.duree));
                x.addView(barre, Ui.lp(this, Ui.M, 4, 0, 6));
            }
        }
        l.addView(x, new LinearLayout.LayoutParams(0, Ui.W, 1));
        TextView m = Ui.bouton(this, "Modifier", Ui.SURFACE, Ui.ENCRE, 48, 16, w -> modifier(t));
        m.setContentDescription("Modifier " + t.titre());
        l.addView(m);
        return l;
    }

    private static String minutes(long ms) {
        long m = Math.max(1, Math.round(ms / 60_000.0));
        return m < 60 ? m + " min" : m / 60 + " h" + (m % 60 == 0 ? "" : String.format(Locale.FRANCE, " %02d", m % 60));
    }

    private static String moment(long t) {
        java.time.ZonedDateTime d = java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault());
        long j = java.time.temporal.ChronoUnit.DAYS.between(d.toLocalDate(), java.time.LocalDate.now());
        String h = " à " + d.format(java.time.format.DateTimeFormatter.ofPattern("H:mm"));
        return j <= 0 ? "aujourd'hui" + h : j == 1 ? "hier" + h : "le " + d.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", Locale.FRANCE)) + h;
    }

    private void modifier(Titre t) {
        List<String> n = new ArrayList<>();
        List<Runnable> r = new ArrayList<>();
        n.add(Series.inconnue(t) ? "Donner le nom" : "Changer le nom"); r.add(() -> nommer(t, false));
        if (!Series.inconnue(t)) { n.add("Changer l'image"); r.add(() -> nommer(t, true)); }
        n.add("Changer la saison ou l'épisode"); r.add(() -> modifierEpisode(t));
        if (prive.corrigee(t)) { n.add("Oublier mes corrections"); r.add(() -> { prive.oublierCorrections(t); titresChanges(); dire("Ce titre sera de nouveau reconnu automatiquement."); }); }
        n.add("Retirer de l'historique"); r.add(() -> { prive.retirer(t, false); titresChanges(); });
        n.add("Ne plus jamais noter ce titre"); r.add(() -> { prive.retirer(t, true); titresChanges(); });
        choix(t.titre(), n.toArray(new String[0]), i -> r.get(i).run());
    }

    private void modifierEpisode(Titre t) {
        Series.Episode a = Series.Episode.de(episode(t));
        LinearLayout f = Ui.pile(this, true);
        f.setPadding(Ui.dp(this, 24), Ui.dp(this, 8), Ui.dp(this, 24), 0);
        android.widget.EditText s = champ(f, "Saison", a.saison == 0 ? "" : "" + a.saison, true), e = champ(f, "Épisode", a.numero == 0 ? "" : "" + a.numero, true), n = champ(f, "Titre de l'épisode", a.titre, false);
        android.widget.ScrollView d = new android.widget.ScrollView(this);
        d.addView(f);
        AlertDialog x = new AlertDialog.Builder(this).setTitle(t.titre()).setMessage("Si tu changes le numéro, les autres épisodes de cette saison seront décalés de la même façon.")
            .setView(d).setNegativeButton("Annuler", null).setPositiveButton("Enregistrer", (w, i) -> {
                int ns = nombre(s), ne = nombre(e);
                // Une saison seule ne veut rien dire : l'épisode est alors gardé.
                prive.corrigerEpisode(t, new Series.Episode(ns, ne == 0 && ns > 0 ? a.numero : ne, n.getText().toString()));
                Suivi.maintenant();
                titresChanges();
            }).create();
        Ui.valider(x, n, android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    }

    private android.widget.EditText champ(LinearLayout p, String nom, String valeur, boolean nombre) {
        TextView t = Ui.texte(this, nom, 15, Ui.DOUX, 1);
        p.addView(t, Ui.lp(this, Ui.W, Ui.W, 0, 10));
        android.widget.EditText e = new android.widget.EditText(this);
        e.setSingleLine(); e.setInputType(nombre ? android.text.InputType.TYPE_CLASS_NUMBER : android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (nombre) e.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(4)});
        e.setText(valeur); e.setContentDescription(nom);
        p.addView(e, Ui.lp(this, Ui.M, Ui.W, 0, 0));
        return e;
    }

    private static int nombre(TextView v) { String s = v.getText().toString().trim(); return s.isEmpty() ? 0 : Integer.parseInt(s); }

    void reglageAndroid(String action) {
        try { startActivity(new Intent(action)); } catch (android.content.ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    /** Le logo d'une appli à la place de l'icône d'un accès rapide. */
    private void habillerRond(ImageView v, String appli) {
        if (appli == null) return;
        try { v.setImageBitmap(icone(appli)); } catch (PackageManager.NameNotFoundException e) { return; }
        v.clearColorFilter(); v.setPadding(0, 0, 0, 0); v.setScaleType(ImageView.ScaleType.FIT_XY);
    }

    private ImageView rondIcone(int icone, String nom, boolean allume, View.OnClickListener l) {
        boolean bas = barreBas() && reglages.getBoolean("outilsBas", false);
        float t = bas ? tailleDock() : 48;
        ImageView v = Ui.rond(this, t, nom, l);
        v.setBackgroundColor(allume ? Ui.SOLEIL : Ui.SURFACE);
        v.setImageResource(icone);
        v.setColorFilter(allume ? Ui.FOND : Ui.ENCRE);
        int m = Ui.dp(this, 11);
        v.setPadding(m, m, m, m);
        LinearLayout ou = bas ? outils : ronds;
        ou.addView(v, Ui.lp(this, t, t, bas ? 23 * echelleDock() : ou.getChildCount() == 0 ? 0 : 12, 0));
        return v;
    }

    private void ouvrirAppli(String s) {
        Runnable r = () -> { Intent i = getPackageManager().getLaunchIntentForPackage(s); if (i != null) startActivity(i); };
        if (discretes().contains(s)) avecCode(r); else r.run();
    }

    @SuppressWarnings("deprecation")
    private void avecCode(Runnable r) {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (!k.isDeviceSecure()) {
            new AlertDialog.Builder(this).setTitle("Il faut un code de verrouillage")
                .setMessage("Choisis un code pour la tablette, il protégera aussi les applis discrètes.")
                .setPositiveButton("Choisir un code", (d, w) -> startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)))
                .setNegativeButton("Plus tard", null).show();
            return;
        }
        apresCode = r;
        startActivityForResult(k.createConfirmDeviceCredentialIntent("Applis discrètes", null), CODE);
    }

    @Override protected void onActivityResult(int q, int r, Intent i) {
        super.onActivityResult(q, r, i);
        if (q == ACCUEIL) {
            boolean vue = android.os.SystemClock.elapsedRealtime() - demandeA > 700;
            if (vue) reglages.edit().putBoolean("accueilPropose", true).apply();
            if (r == RESULT_OK) { fermer(); dire("C'est ton accueil par défaut."); }
            // Android refuse sans rien afficher après « Ne plus demander » : on ouvre alors le réglage.
            else if (demandeVoulue && !vue) startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
            return;
        }
        if (q == IMAGE) {
            java.util.function.Consumer<Uri> c = apresImage;
            apresImage = null;
            if (c != null && r == RESULT_OK && i != null && i.getData() != null) c.accept(i.getData());
            return;
        }
        Runnable a = apresCode;
        apresCode = null;
        if (q == CODE && r == RESULT_OK && a != null) a.run();
    }

    /** Le tiroir d'applis, à l'image de celui d'Android : recherche en haut, six colonnes, appui long pour le reste. */
    private void autres(boolean montrerDiscretes) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> l = new ArrayList<>();
        Set<String> d = discretes(), vus = new HashSet<>();
        for (ResolveInfo i : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String s = i.activityInfo.packageName;
            if (!s.equals(getPackageName()) && d.contains(s) == montrerDiscretes && vus.add(s)) l.add(i);
        }
        l.sort((a, b) -> nom(a.activityInfo.packageName, a.loadLabel(pm)).compareToIgnoreCase(nom(b.activityInfo.packageName, b.loadLabel(pm))));
        int large = Math.min(868, getResources().getConfiguration().screenWidthDp), col = Math.max(3, (large - 32) / 130), cote = (large - 32) / col;
        GridLayout g = new GridLayout(this);
        g.setColumnCount(col);
        g.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 48));
        List<View> cases = new ArrayList<>();
        for (ResolveInfo i : l) {
            String s = i.activityInfo.packageName, label = i.loadLabel(pm).toString(), nom = nom(s, label);
            LinearLayout c = Ui.pile(this, true);
            c.setGravity(Gravity.CENTER_HORIZONTAL); c.setFocusable(true); c.setContentDescription(nom);
            c.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x30FFFFFF), null, Ui.forme(this, -1, 24)));
            c.setPadding(0, Ui.dp(this, 32), 0, 0);
            ImageView v = new ImageView(this);
            try { v.setImageBitmap(icone(s)); } catch (PackageManager.NameNotFoundException e) { continue; }
            Ui.arrondir(v, 27.5f);
            c.addView(v, Ui.lp(this, 55, 55, 0, 0));
            TextView t = Ui.texte(this, nom, 14, Ui.ENCRE, 2);
            t.setGravity(Gravity.CENTER); t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
            c.addView(t, Ui.lp(this, cote - 12, Ui.W, 0, 10));
            c.setOnClickListener(x -> { fermer(); if (montrerDiscretes) startActivity(pm.getLaunchIntentForPackage(s)); else ouvrirAppli(s); });
            Glisser.marquer(c, s);
            c.setOnLongClickListener(x -> {
                Glisser.Prise q = new Glisser.Prise();
                q.menu = () -> menuAppli(s, nom, label);
                if (!montrerDiscretes && barreBas() && !listeRonds().contains(s)) {
                    q.zone = "Lâche ici pour épingler " + nom + " à la barre"; q.zoneEnBas = true;
                    q.action = () -> { List<String> r = listeRonds(); r.add(s); garderRonds(r); dire(nom + " est dans la barre du bas."); };
                }
                return glisser.prendre(x, q);
            });
            cases.add(c);
        }
        android.widget.EditText champ = new android.widget.EditText(this);
        java.util.function.Consumer<String> filtrer = q -> {
            g.removeAllViews();
            for (View c : cases) if (sansAccent(c.getContentDescription()).contains(sansAccent(q.trim()))) g.addView(c, new android.view.ViewGroup.LayoutParams(Ui.dp(this, cote), Ui.dp(this, 142)));
        };
        filtrer.accept("");
        champ.setHint(montrerDiscretes ? "Applis discrètes" : "Rechercher dans les applications");
        champ.setHintTextColor(Ui.DOUX); champ.setTextColor(Ui.ENCRE); champ.setTypeface(Ui.police(this, 1)); champ.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 20);
        champ.setSingleLine(); champ.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        champ.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        champ.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        champ.setBackground(Ui.forme(this, Ui.CARTE, 25.5f));
        android.graphics.drawable.Drawable loupe = getDrawable(R.drawable.ic_chercher);
        loupe.setTint(Ui.DOUX);
        champ.setCompoundDrawablesRelativeWithIntrinsicBounds(loupe, null, null, null);
        champ.setCompoundDrawablePadding(Ui.dp(this, 10));
        champ.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { if (s.toString().trim().equals(CODE_SOIREE)) secret(); else filtrer.accept(s.toString()); }
            @Override public void afterTextChanged(android.text.Editable e) { }
        });
        champ.setOnEditorActionListener((v, a, e) -> { if (g.getChildCount() > 0) g.getChildAt(0).performClick(); return true; });
        LinearLayout haut = Ui.pile(this, true);
        haut.setPadding(Ui.dp(this, 19), Ui.dp(this, 8), Ui.dp(this, 19), Ui.dp(this, 14));
        haut.addView(champ, Ui.lp(this, Ui.M, 51, 0, 0));
        montrer(new Feuille(this, haut, g, this::fermer));
    }

    private static String sansAccent(CharSequence s) { return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT); }

    private static final String CODE_SOIREE = "3011";

    /** Écrire le code dans la recherche montre la soirée cachée et l'allume ; l'écrire encore la cache et l'éteint. */
    private void secret() {
        boolean o = !reglages.getBoolean("soireeCachee", false);
        reglages.edit().putBoolean("soireeCachee", o).putBoolean("lundiz", o).apply();
        apercu = false;
        fermer();
        remplir(true);
        dire(o ? "Lundiz est débloqué. À retrouver dans Personnaliser, Grande image." : "Lundiz est de nouveau caché.");
    }

    void applisDiscretes() { avecCode(() -> autres(true)); }
    boolean aDesDiscretes() { return !discretes().isEmpty(); }

    void effacerTout() {
        new AlertDialog.Builder(this).setTitle("Tout effacer ?")
            .setMessage("« Reprendre », « Ma liste » et les titres exclus seront supprimés de la tablette. C'est définitif.")
            .setPositiveButton("Tout effacer", (x, w) -> { prive.toutEffacer(); choisi = null; fermer(); remplir(true); }).setNegativeButton("Annuler", null).show();
    }

    boolean parDefaut() { return getSystemService(RoleManager.class).isRoleHeld(RoleManager.ROLE_HOME); }
    void choisirAccueil() { if (parDefaut()) startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); else demanderAccueil(true); }

    // ---- Discord Rich Presence

    private Runnable refaireDiscord;

    private void discord() {
        LinearLayout p = Ui.pile(this, true);
        p.setPadding(Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 56));
        garnirDiscord(p);
        montrer(new Feuille(this, null, p, this::fermer));
        refaireDiscord = () -> { if (p.isAttachedToWindow()) { p.removeAllViews(); garnirDiscord(p); } };
    }

    private void garnirDiscord(LinearLayout p) {
        TextView t = Ui.texte(this, "Discord Rich Presence", 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        p.addView(t);
        p.addView(Ui.texte(this, "Montre à tes amis Discord ce que tu regardes.", 18, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 8));
        if (!Discord.module() || !Discord.configure(this)) {
            texteDiscord(carteDetente(p, "Indisponible"), "Cette version de l'appli a été construite sans le module de Discord. Le fichier README du projet explique comment l'ajouter.");
            return;
        }
        LinearLayout c = carteDetente(p, "Compte");
        if (!Discord.connecte(this)) {
            texteDiscord(c, "Discord s'ouvre dans ton navigateur et te demande ton accord. L'accueil ne voit pas ton mot de passe. Il garde un accès limité à ta présence et à ta liste d'amis, chiffré sur la tablette. Il ne lit tes amis que si tu le demandes.");
            c.addView(Ui.bouton(this, "Connecter mon compte", Ui.SOLEIL, Ui.FOND, 56, 19, v -> {
                try { Discord.autoriser(this); } catch (android.content.ActivityNotFoundException x) { dire("Aucun navigateur trouvé."); }
            }), Ui.lp(this, Ui.W, Ui.W, 0, 14));
            return;
        }
        boolean active = Presence.active(reglages);
        Presence.Lecture l = Presence.courante();
        texteDiscord(c, !active ? "Compte connecté. Rien n'est montré."
            : prive.mode() ? "Compte connecté. Rien n'est montré tant que les titres à reprendre sont désactivés."
            : l == null ? "Compte connecté. Lance une vidéo pour la montrer."
            : "En ce moment : " + l.nom + (l.details.isEmpty() ? "" : ", " + l.details) + ".");
        c.addView(Perso.ligneInterrupteur(this, "Montrer ce que je regarde", active, o -> reglerDiscord(reglages.edit().putBoolean("discord", o))), Ui.lp(this, Ui.M, Ui.W, 0, 8));
        if (active) c.addView(Perso.ligneInterrupteur(this, "Montrer aussi le titre", reglages.getBoolean("discordTitre", true), o -> reglerDiscord(reglages.edit().putBoolean("discordTitre", o))), Ui.lp(this, Ui.M, Ui.W, 0, 0));
        c.addView(Ui.bouton(this, "Déconnecter", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { reglages.edit().putBoolean("discord", false).remove("discordAmis").remove("discordAmi").apply(); Presence.arreter(this); Discord.oublier(this); }), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        c = carteDetente(p, "Amis");
        texteDiscord(c, "Vois qui est connecté, sans ouvrir Discord.");
        c.addView(Ui.bouton(this, "Voir mes amis", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> amis()), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        if (!active) return;

        if (!Suivi.actif(this)) {
            c = carteDetente(p, "Autorisation");
            texteDiscord(c, "Pour savoir quelle appli joue une vidéo, il faut activer le suivi des lectures.");
            c.addView(Ui.bouton(this, "Activer le suivi", Ui.SOLEIL, Ui.FOND, 48, 17, v -> expliquerSuivi()), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        }

        afficherDiscord(p);

        c = carteDetente(p, "Applis montrées");
        Set<String> sans = new HashSet<>(reglages.getStringSet("discordSans", Collections.emptySet()));
        boolean vide = true;
        for (Plat x : ordre()) {
            String s = x.installe(this);
            // Un site s'ouvre dans le navigateur : Android ne dit pas lequel est en lecture.
            if (s == null || Site.est(s) || discrete(x)) continue;
            vide = false;
            LinearLayout e = Ui.pile(this, false);
            e.setGravity(Gravity.CENTER_VERTICAL);
            e.addView(carre(x, 40, 10));
            boolean oui = !sans.contains(s);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = Ui.dp(this, 14);
            e.addView(Perso.ligneInterrupteur(this, nom(x), oui, o -> { if (o) sans.remove(s); else sans.add(s); reglerDiscord(reglages.edit().putStringSet("discordSans", sans)); }), q);
            c.addView(e, Ui.lp(this, Ui.M, Ui.W, 0, 4));
        }
        texteDiscord(c, vide ? "Aucune appli de streaming installée." : "Les applis discrètes et les titres exclus de « Reprendre » ne sont jamais montrés. Après une pause, la vidéo reste affichée dix minutes.");
    }

    /** L'aperçu et ses réglages : chaque choix se voit tout de suite. */
    private void afficherDiscord(LinearLayout p) {
        LinearLayout c = carteDetente(p, "Affichage");
        Affichage.Brute b = Presence.brute();
        boolean exemple = b == null;
        if (exemple) {
            Plat x = Plat.de("netflix");
            for (Plat y : ordre()) { String s = y.installe(this); if (s != null && !Site.est(s) && !y.ajoutee() && y.suivi && !discrete(y)) { x = y; break; } }
            String s = x.installe(this);
            b = new Affichage.Brute(s == null ? x.paquets[0] : s, x.cle, x.nom, "Dark", "S1 E3 · Passé et présent", Presence.affiche("tt5753856"));
        }
        c.addView(apercuDiscord(b), Ui.lp(this, Ui.M, Ui.W, 0, 12));
        texteDiscord(c, exemple ? "Aperçu avec un exemple. Lance une vidéo pour voir la vraie." : "Aperçu de ce que tu regardes en ce moment.");

        String[] m = new String[3];
        for (int i = 0; i < 3; i++) m[i] = Affichage.modele(reglages, i);
        int style = Arrays.equals(m, Affichage.STYLES[0]) ? 0 : Arrays.equals(m, Affichage.STYLES[1]) ? 1 : -1;
        rangeeDiscord(c, "En titre", new String[] {"La plateforme", "La vidéo"}, style, i -> {
            SharedPreferences.Editor e = reglages.edit();
            for (int k = 0; k < 3; k++) e.putString(Affichage.CLES[k], Affichage.STYLES[i][k]);
            return e;
        });
        String[] noms = {"Titre", "Ligne 1", "Ligne 2"};
        for (int i = 0; i < 3; i++) {
            int k = i;
            LinearLayout l = Ui.pile(this, false);
            l.setGravity(Gravity.CENTER_VERTICAL);
            l.setMinimumHeight(Ui.dp(this, 56)); l.setBackground(Ui.appui(this, Ui.CARTE, 12));
            l.addView(Ui.texte(this, noms[i], 18, Ui.ENCRE, 1), Ui.lp(this, 96, Ui.W, 0, 0));
            TextView t = Ui.texte(this, m[i].isEmpty() ? "Vide" : m[i], 17, Ui.DOUX, 1);
            t.setGravity(Gravity.END);
            l.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
            l.setClickable(true); l.setFocusable(true); l.setContentDescription("Modifier " + noms[i] + " : " + m[i]);
            l.setOnClickListener(v -> ecrireDiscord(k, noms[k], m[k]));
            c.addView(l, Ui.lp(this, Ui.M, Ui.W, 0, i == 0 ? 10 : 0));
        }
        int image = Affichage.image(reglages);
        rangeeDiscord(c, "Grande image", new String[] {"Affiche", "Logo"}, image, i -> reglages.edit().putInt("discordImage", i));
        if (image == Affichage.AFFICHE) texteDiscord(c, "Sans affiche connue, comme sur Twitch ou YouTube, le logo prend sa place. Pour la trouver, le titre est cherché chez Wikidata et Cinemeta.");
        if (image == Affichage.AFFICHE) rangeeDiscord(c, "Badge", new String[] {"Appareil", "Logo", "Aucun"}, Affichage.badge(reglages), i -> reglages.edit().putInt("discordBadge", i));
        else rangeeDiscord(c, "Badge", new String[] {"Appareil", "Aucun"}, Affichage.badge(reglages) == Affichage.AUCUN ? 1 : 0, i -> reglages.edit().putInt("discordBadge", i == 0 ? Affichage.APPAREIL : Affichage.AUCUN));
        rangeeDiscord(c, "Temps", new String[] {"Progression", "Écoulé", "Aucun"}, Affichage.temps(reglages), i -> reglages.edit().putInt("discordTemps", i));
        rangeeDiscord(c, "Sous ton nom, dans les listes", noms, reglages.getInt("discordStatut", 0), i -> reglages.edit().putInt("discordStatut", i));
        c.addView(Ui.bouton(this, "Affichage d'origine", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> {
            SharedPreferences.Editor e = reglages.edit();
            for (String k : Affichage.CLES) e.remove(k);
            reglerDiscord(e.remove("discordImage").remove("discordBadge").remove("discordTemps").remove("discordStatut"));
        }), Ui.lp(this, Ui.W, Ui.W, 0, 18));
    }

    /** La carte telle que Discord la dessine, avec les images de la tablette. */
    private View apercuDiscord(Affichage.Brute b) {
        long t = System.currentTimeMillis();
        int temps = Affichage.temps(reglages);
        Presence.Lecture l = Affichage.composer(this, reglages, b, t, 0);
        boolean affiche = l.image.equals(b.affiche);
        // Le temps de la vraie lecture quand il y en a une, sinon un exemple. En pause, Discord n'en reçoit pas : l'aperçu n'en montre pas non plus.
        Presence.Lecture vraie = Presence.courante();
        boolean minutee = vraie != null && b == Presence.brute();
        if (minutee && temps != Affichage.SANS) temps = vraie.debut == 0 ? Affichage.SANS : temps == Affichage.BARRE && vraie.fin <= vraie.debut ? Affichage.ECOULE : temps;
        long total = minutee && vraie.fin > vraie.debut ? vraie.fin - vraie.debut : 3_000_000, ecoule = minutee && vraie.debut > 0 ? Math.max(0, t - vraie.debut) : 754_000;
        if (temps == Affichage.BARRE) ecoule = Math.min(ecoule, total);
        LinearLayout c = Ui.pile(this, true);
        c.setBackground(Ui.forme(this, 0xFF242429, 16));
        int m = Ui.dp(this, 16);
        c.setPadding(m, m, m, m);
        c.addView(Ui.texte(this, "Regarde " + l.nom, 14, 0xFFC7C8CE, 1));
        LinearLayout r = Ui.pile(this, false);
        r.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout f = new FrameLayout(this);
        ImageView g = logoDiscord(b);
        if (affiche) { g.setScaleType(ImageView.ScaleType.CENTER_CROP); Img.charger(g, b.affiche.replaceAll("^.*/(tt\\d+)/img$", "$1"), false, true); }
        Ui.arrondir(g, 10);
        f.addView(g, Ui.fp(Ui.dp(this, 84), Ui.dp(this, 84), Gravity.TOP | Gravity.START));
        if (!l.badge.isEmpty()) {
            boolean appareil = l.motBadge.equalsIgnoreCase(Affichage.appareil(this));
            ImageView x = appareil ? new ImageView(this) : logoDiscord(b);
            if (appareil) {
                int q = Ui.dp(this, 5);
                x.setImageResource(Affichage.tablette(this) ? R.drawable.ic_tablette : R.drawable.ic_smartphone);
                x.setPadding(q, q, q, q); x.setBackgroundColor(0xFF5865F2);
            }
            Ui.arrondir(x, 15);
            FrameLayout bord = new FrameLayout(this);
            bord.setBackground(Ui.forme(this, 0xFF242429, 18));
            bord.addView(x, Ui.fp(Ui.dp(this, 30), Ui.dp(this, 30), Gravity.CENTER));
            f.addView(bord, Ui.fp(Ui.dp(this, 36), Ui.dp(this, 36), Gravity.BOTTOM | Gravity.END));
        }
        r.addView(f, Ui.lp(this, 92, 92, 0, 0));
        LinearLayout d = Ui.pile(this, true);
        d.addView(ligneApercu(l.nom, 17, 0xFFFFFFFF, 3));
        if (!l.details.isEmpty()) d.addView(ligneApercu(l.details, 15, 0xFFDFE0E2, 1), Ui.lp(this, Ui.M, Ui.W, 0, 4));
        if (!l.etat.isEmpty()) d.addView(ligneApercu(l.etat, 15, 0xFFDFE0E2, 1), Ui.lp(this, Ui.M, Ui.W, 0, 4));
        if (temps == Affichage.ECOULE) d.addView(ligneApercu(temps(ecoule), 14, 0xFF7BC98F, 1), Ui.lp(this, Ui.M, Ui.W, 0, 6));
        if (temps == Affichage.BARRE) {
            LinearLayout z = Ui.pile(this, false);
            z.setGravity(Gravity.CENTER_VERTICAL);
            z.addView(Ui.texte(this, temps(ecoule), 13, 0xFFC7C8CE, 1));
            View fait = new View(this), reste = new View(this);
            fait.setBackground(Ui.forme(this, 0xFFFFFFFF, 2)); reste.setBackground(Ui.forme(this, 0xFF50515A, 2));
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.dp(this, 4), ecoule); q.leftMargin = Ui.dp(this, 8);
            z.addView(fait, q);
            q = new LinearLayout.LayoutParams(0, Ui.dp(this, 4), total - ecoule); q.rightMargin = Ui.dp(this, 8);
            z.addView(reste, q);
            z.addView(Ui.texte(this, temps(total), 13, 0xFFC7C8CE, 1));
            d.addView(z, Ui.lp(this, Ui.M, Ui.W, 0, 8));
        }
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
        q.leftMargin = Ui.dp(this, 12);
        r.addView(d, q);
        c.addView(r, Ui.lp(this, Ui.M, Ui.W, 0, 12));
        return c;
    }

    private static String temps(long ms) {
        long s = ms / 1000;
        return s < 3600 ? String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60) : String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    private TextView ligneApercu(String s, float taille, int couleur, int genre) {
        TextView t = Ui.texte(this, s, taille, couleur, genre);
        t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    private ImageView logoDiscord(Affichage.Brute b) {
        Plat p = Plat.de(b.cle);
        if (p != null) return carre(p, 84, 10);
        ImageView v = new ImageView(this);
        v.setImageResource(R.mipmap.icone);
        return v;
    }

    private void rangeeDiscord(LinearLayout c, String nom, String[] noms, int pris, java.util.function.IntFunction<SharedPreferences.Editor> suite) {
        c.addView(Ui.texte(this, nom, 18, Ui.ENCRE, 1), Ui.lp(this, Ui.W, Ui.W, 0, 18));
        LinearLayout l = Ui.pile(this, false);
        for (int i = 0; i < noms.length; i++) {
            int x = i;
            boolean oui = i == pris;
            TextView t = Ui.bouton(this, noms[i], oui ? Ui.CHOIX : Ui.SURFACE, oui ? Ui.ENCRE_CHOIX : Ui.ENCRE, 48, 16, v -> reglerDiscord(suite.apply(x)));
            t.setPadding(0, 0, 0, 0);
            t.setSelected(oui); t.setContentDescription(nom + " : " + noms[i]);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i == 0 ? 0 : Ui.dp(this, 8);
            l.addView(t, q);
        }
        c.addView(l, Ui.lp(this, Ui.M, Ui.W, 0, 10));
    }

    private void ecrireDiscord(int ligne, String nom, String modele) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setSingleLine(); e.setText(modele); e.setSelection(modele.length());
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout f = Ui.pile(this, true);
        int m = Ui.dp(this, 24);
        f.setPadding(m, Ui.dp(this, 8), m, 0);
        f.addView(e);
        String[] mots = {"{appli}", "{appareil}", "{titre}", "{info}"}, clairs = {"Appli", "Appareil", "Titre", "Épisode"};
        LinearLayout l = Ui.pile(this, false);
        for (int i = 0; i < mots.length; i++) {
            String s = mots[i];
            TextView t = Ui.bouton(this, clairs[i], Ui.SURFACE, Ui.ENCRE, 48, 15, v -> { int a = Math.max(0, e.getSelectionStart()), b = Math.max(a, e.getSelectionEnd()); e.getText().replace(a, b, s); });
            t.setPadding(0, 0, 0, 0); t.setContentDescription("Insérer " + clairs[i]);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i == 0 ? 0 : Ui.dp(this, 6);
            l.addView(t, q);
        }
        f.addView(l, Ui.lp(this, Ui.M, Ui.W, 0, 8));
        Ui.valider(new AlertDialog.Builder(this).setTitle(nom).setMessage("Écris ton texte et insère ce qui change tout seul. {info} est l'épisode, ou la chaîne sur Twitch et YouTube.").setView(f)
            .setPositiveButton("Enregistrer", (d, w) -> reglerDiscord(reglages.edit().putString(Affichage.CLES[ligne], e.getText().toString().trim())))
            .setNeutralButton("D'origine", (d, w) -> reglerDiscord(reglages.edit().remove(Affichage.CLES[ligne])))
            .setNegativeButton("Annuler", null).create(), e, android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    }

    private void texteDiscord(LinearLayout c, String s) { c.addView(Ui.texte(this, s, 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 12)); }

    private void reglerDiscord(SharedPreferences.Editor e) {
        e.apply();
        if (!Presence.active(reglages)) Presence.arreter(this);
        Suivi.maintenant();
        remplirRonds();
        if (refaireDiscord != null) refaireDiscord.run();
    }

    // ---- Amis Discord : les voir, rien de plus

    private Runnable refaireAmis;
    private Ami.Portrait portraitAmi;
    private FrameLayout pileAmis;
    private android.widget.PopupWindow bulle;
    private android.graphics.Rect ancreBulle;
    private boolean horsLigne;

    private boolean amisVoulus() { return reglages.getBoolean("discordAmis", false) && Discord.connecte(this); }

    /** Seulement pendant que l'accueil est affiché, et jamais en mode privé : la connexion te montre en ligne. */
    private void suivreAmis() { Discord.suivreAmis(this, amisVoulus() && !prive.mode(), 0); }

    /** Le bouton rapide : la photo de l'ami choisi et son statut. Le toucher ouvre la liste. */
    private void poserAmi() {
        boolean bas = barreBas() && reglages.getBoolean("outilsBas", false);
        float t = bas ? tailleDock() : 48;
        portraitAmi = new Ami.Portrait(this, t, Ui.FOND);
        portraitAmi.setFocusable(true);
        portraitAmi.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x40FFFFFF), null, Ui.forme(this, -1, t / 2)));
        portraitAmi.setOnClickListener(v -> amis());
        LinearLayout ou = bas ? outils : ronds;
        ou.addView(portraitAmi, Ui.lp(this, t, t, bas ? 23 * echelleDock() : ou.getChildCount() == 0 ? 0 : 12, 0));
        montrerAmi();
    }

    private void montrerAmi() {
        if (portraitAmi == null) return;
        Ami a = amisVoulus() && !prive.mode() ? Discord.ami(reglages.getString("discordAmi", "")) : null;
        portraitAmi.montrer(a, a == null ? Ami.INCONNU : Discord.statut(a));
        portraitAmi.setContentDescription(a == null ? "Un ami Discord" : a.nom + ", " + Ami.mot(Discord.statut(a)) + " sur Discord");
    }

    /** Le bouton double : autant de photos d'amis connectés que possible sur deux cases. Le toucher ouvre la bulle. */
    private void poserPile() {
        boolean bas = barreBas() && reglages.getBoolean("outilsBas", false);
        float t = bas ? tailleDock() : 48, trou = bas ? 23 * echelleDock() : 12;
        pileAmis = new FrameLayout(this);
        pileAmis.setBackground(Ui.appui(this, Ui.SURFACE, t / 2));
        pileAmis.setFocusable(true);
        pileAmis.setOnClickListener(v -> bulleAmis());
        LinearLayout ou = bas ? outils : ronds;
        ou.addView(pileAmis, Ui.lp(this, 2 * t + trou, t, ou.getChildCount() == 0 && !bas ? 0 : trou, 0));
        garnirPile();
    }

    /** Les amis connectés, ou rien tant que Discord n'a pas répondu. */
    private List<Ami> connectes() {
        List<Ami> l = new ArrayList<>();
        if (amisVoulus() && !prive.mode() && Discord.enLigne()) for (Ami a : Discord.liste()) if (a.connecte()) l.add(a);
        return l;
    }

    private static String nombre(int n) { return n == 0 ? "Personne n'est connecté" : n + (n == 1 ? " connecté" : " connectés"); }

    private void garnirPile() {
        if (pileAmis == null) return;
        pileAmis.removeAllViews();
        List<Ami> l = connectes();
        boolean bas = barreBas() && reglages.getBoolean("outilsBas", false);
        float t = bas ? tailleDock() : 48, large = 2 * t + (bas ? 23 * echelleDock() : 12);
        float p = t * .84f, marge = (t - p) / 2, place = large - 2 * marge - p;
        pileAmis.setContentDescription("Amis Discord" + (amisVoulus() && !prive.mode() && Discord.enLigne() ? ", " + nombre(l.size()) : ""));
        if (l.isEmpty()) {
            ImageView v = new ImageView(this);
            v.setImageResource(R.drawable.ic_amis); v.setColorFilter(Ui.DOUX);
            pileAmis.addView(v, Ui.fp(Ui.dp(this, t * .54f), Ui.dp(this, t * .54f), Gravity.CENTER));
            return;
        }
        // Chaque photo garde environ sa moitié droite visible, celle qui porte le badge.
        int n = Math.min(l.size(), 1 + (int) (place / (p * .48f)));
        float pas = n == 1 ? 0 : Math.min(p + 2, place / (n - 1)), debut = marge + (place - pas * (n - 1)) / 2;
        int bord = Ui.dp(this, 1.5f);
        for (int i = n - 1; i >= 0; i--) { // la première se pose en dernier, au-dessus
            Ami.Portrait v = new Ami.Portrait(this, p - 3, Ui.SURFACE);
            v.setPadding(bord, bord, bord, bord); v.setBackground(Ui.forme(this, Ui.SURFACE, p / 2));
            v.montrer(l.get(i), l.get(i).statut);
            FrameLayout.LayoutParams q = Ui.fp(Ui.dp(this, p), Ui.dp(this, p), Gravity.CENTER_VERTICAL | Gravity.LEFT);
            q.leftMargin = Ui.dp(this, debut + pas * i);
            pileAmis.addView(v, q);
        }
    }

    /** Une bulle ancrée au bouton, façon infobulle riche de Material : elle se ferme en touchant ailleurs. */
    private void bulleAmis() {
        if (!amisVoulus() || prive.mode()) { amis(); return; }
        fermerBulle();
        int[] o = new int[2];
        pileAmis.getLocationInWindow(o);
        ancreBulle = new android.graphics.Rect(o[0], o[1], o[0] + pileAmis.getWidth(), o[1] + pileAmis.getHeight());
        android.widget.PopupWindow b = new android.widget.PopupWindow(this);
        b.setBackgroundDrawable(Ui.forme(this, Ui.CARTE, 16));
        b.setElevation(Ui.dp(this, 6));
        b.setFocusable(true); b.setOutsideTouchable(true);
        b.setAnimationStyle(android.R.style.Animation_Dialog);
        b.setOnDismissListener(() -> { if (bulle == b) bulle = null; });
        b.setContentView(new android.widget.ScrollView(this)); // Android ignore un nouveau contenu une fois la bulle montrée : seul le sien change
        bulle = b;
        garnirBulle();
        WindowInsetsController c = b.getContentView().getWindowInsetsController(); // la fenêtre de la bulle ne doit pas ramener la barre d'état
        if (c != null) { c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); c.hide(WindowInsets.Type.statusBars()); }
    }

    private void fermerBulle() { if (bulle != null) bulle.dismiss(); }

    private void garnirBulle() {
        if (bulle == null) return;
        if (!amisVoulus() || prive.mode()) { fermerBulle(); return; }
        List<Ami> la = connectes();
        LinearLayout p = Ui.pile(this, true);
        p.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 8));
        TextView t = Ui.texte(this, Discord.enLigne() ? nombre(la.size()) : "Connexion à Discord…", 18, Ui.ENCRE, 3);
        t.setAccessibilityHeading(true);
        p.addView(t);
        for (Ami a : la) p.addView(ligneBulle(a), Ui.lp(this, Ui.M, Ui.W, 0, 12));
        p.addView(Ui.bouton(this, "Tous mes amis", Ui.CARTE, Ui.SOLEIL, 48, 16, v -> { fermerBulle(); amis(); }), Ui.lp(this, Ui.W, Ui.W, -14, 6));
        android.widget.ScrollView d = (android.widget.ScrollView) bulle.getContentView();
        d.removeAllViews(); d.addView(p);

        // Sous le bouton s'il y a la place, sinon au-dessus.
        int large = Ui.dp(this, 320), ecart = Ui.dp(this, 8), bord = Ui.dp(this, 16);
        android.graphics.Insets s = racine.getRootWindowInsets() == null ? android.graphics.Insets.NONE : racine.getRootWindowInsets().getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        d.measure(View.MeasureSpec.makeMeasureSpec(large, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        View fenetre = racine.getRootView();
        int dessous = fenetre.getHeight() - s.bottom - bord - ancreBulle.bottom - ecart, dessus = ancreBulle.top - ecart - s.top - bord;
        boolean enBas = d.getMeasuredHeight() <= dessous || dessous >= dessus;
        int haut = Math.min(d.getMeasuredHeight(), enBas ? dessous : dessus);
        int x = Math.max(s.left + bord, Math.min(ancreBulle.centerX() - large / 2, fenetre.getWidth() - s.right - bord - large));
        int y = enBas ? ancreBulle.bottom + ecart : ancreBulle.top - ecart - haut;
        if (bulle.isShowing()) bulle.update(x, y, large, haut);
        else { bulle.setWidth(large); bulle.setHeight(haut); bulle.showAtLocation(racine, Gravity.TOP | Gravity.LEFT, x, y); }
    }

    private View ligneBulle(Ami a) {
        LinearLayout l = Ui.pile(this, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        Ami.Portrait v = new Ami.Portrait(this, 44, Ui.CARTE);
        v.montrer(a, a.statut);
        l.addView(v, Ui.lp(this, 44, 44, 0, 0));
        LinearLayout d = Ui.pile(this, true);
        String sous = Ami.mot(a.statut) + (a.pseudo.isEmpty() || a.pseudo.equalsIgnoreCase(a.nom) ? "" : " · " + a.pseudo);
        TextView n = Ui.texte(this, a.nom, 17, Ui.ENCRE, 2), m = Ui.texte(this, sous, 15, Ui.DOUX, 1);
        n.setSingleLine(); n.setEllipsize(TextUtils.TruncateAt.END);
        m.setSingleLine(); m.setEllipsize(TextUtils.TruncateAt.END);
        d.addView(n); d.addView(m, Ui.lp(this, Ui.W, Ui.W, 0, 3));
        if (!a.regarde.isEmpty()) {
            TextView r = Ui.texte(this, "Regarde " + a.regarde, 15, Ui.ENCRE, 1);
            r.setMaxLines(2); r.setEllipsize(TextUtils.TruncateAt.END);
            d.addView(r, Ui.lp(this, Ui.W, Ui.W, 0, 3));
        }
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
        q.leftMargin = Ui.dp(this, 12);
        l.addView(d, q);
        l.setFocusable(true);
        l.setContentDescription(a.nom + ", " + sous + (a.regarde.isEmpty() ? "" : ", regarde " + a.regarde));
        return l;
    }

    private void amis() {
        horsLigne = false;
        LinearLayout p = Ui.pile(this, true);
        p.setPadding(Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 56));
        garnirAmis(p);
        montrer(new Feuille(this, null, p, this::fermer));
        refaireAmis = () -> { if (p.isAttachedToWindow()) { p.removeAllViews(); garnirAmis(p); } };
    }

    private void garnirAmis(LinearLayout p) {
        TextView t = Ui.texte(this, "Amis Discord", 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        p.addView(t);
        if (!Discord.module() || !Discord.configure(this) || !Discord.connecte(this)) {
            LinearLayout c = carteDetente(p, "Compte");
            texteDiscord(c, "Connecte d'abord ton compte Discord.");
            c.addView(Ui.bouton(this, "Ouvrir les réglages Discord", Ui.SOLEIL, Ui.FOND, 48, 17, v -> discord()), Ui.lp(this, Ui.W, Ui.W, 0, 12));
            return;
        }
        boolean voulus = amisVoulus(), prets = voulus && !prive.mode() && Discord.enLigne();
        List<Ami> la = new ArrayList<>(), partis = new ArrayList<>();
        if (prets) for (Ami a : Discord.liste()) (a.connecte() ? la : partis).add(a);
        p.addView(Ui.texte(this, !voulus ? "Vois qui est connecté, sans ouvrir Discord."
            : prive.mode() ? "Masqués tant que les titres à reprendre sont désactivés."
            : !prets ? "Connexion à Discord…"
            : la.isEmpty() ? "Personne n'est connecté." : la.size() + (la.size() == 1 ? " connecté" : " connectés"), 18, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 8));
        if (!la.isEmpty()) {
            LinearLayout c = carteDetente(p, "Connectés");
            for (Ami a : la) c.addView(ligneAmi(a), Ui.lp(this, Ui.M, Ui.W, 0, 6));
        }
        if (!la.isEmpty() || !partis.isEmpty()) p.addView(Ui.texte(this, "Touche un ami pour garder sa photo et son statut dans les accès rapides.", 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 16, 12));
        if (!partis.isEmpty()) {
            LinearLayout c = carteDetente(p, "Hors ligne");
            if (horsLigne) for (Ami a : partis) c.addView(ligneAmi(a), Ui.lp(this, Ui.M, Ui.W, 0, 6));
            else c.addView(Ui.bouton(this, "Afficher les " + partis.size() + " autres", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> { horsLigne = true; if (refaireAmis != null) refaireAmis.run(); }), Ui.lp(this, Ui.W, Ui.W, 0, 10));
        }
        LinearLayout c = carteDetente(p, "Réglage");
        c.addView(Perso.ligneInterrupteur(this, "Voir mes amis", voulus, o -> {
            SharedPreferences.Editor e = reglages.edit().putBoolean("discordAmis", o);
            if (o) ajouterAcces(e, "amis");
            e.apply();
            suivreAmis(); remplirRonds();
            if (refaireAmis != null) refaireAmis.run();
        }), Ui.lp(this, Ui.M, Ui.W, 0, 8));
        if (voulus) c.addView(Perso.ligneInterrupteur(this, "Photos empilées dans les accès rapides", accesChoisis().contains("pile"), o -> {
            SharedPreferences.Editor e = reglages.edit();
            if (o) ajouterAcces(e, "pile"); else { List<String> l = accesChoisis(); l.remove("pile"); e.putString("acces", String.join(",", l)); }
            e.apply();
            remplirRonds();
        }), Ui.lp(this, Ui.M, Ui.W, 0, 0));
        texteDiscord(c, "Discord te montre en ligne tant que l'accueil est affiché, et une minute après. La liste reste en mémoire, rien n'est écrit sur la tablette à part l'identifiant de l'ami choisi.");
    }

    private View ligneAmi(Ami a) {
        boolean pris = a.id.equals(reglages.getString("discordAmi", ""));
        LinearLayout l = Ui.pile(this, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(this, 64));
        l.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        l.setBackground(Ui.appui(this, pris ? Ui.CHOIX : Ui.CARTE, 18));
        // Des centaines d'amis hors ligne : leurs photos ne valent pas autant de téléchargements.
        Ami.Portrait v = new Ami.Portrait(this, 48, pris ? Ui.CHOIX : Ui.CARTE);
        v.montrer(a.connecte() || pris ? a : null, a.statut);
        l.addView(v, Ui.lp(this, 48, 48, 0, 0));
        LinearLayout d = Ui.pile(this, true);
        TextView n = Ui.texte(this, a.nom, 18, pris ? Ui.ENCRE_CHOIX : Ui.ENCRE, 2);
        n.setSingleLine(); n.setEllipsize(TextUtils.TruncateAt.END);
        d.addView(n);
        d.addView(Ui.texte(this, Ami.mot(a.statut) + (pris ? ", dans les accès rapides" : ""), 15, pris ? Ui.ENCRE_CHOIX : Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 3));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
        q.leftMargin = Ui.dp(this, 14);
        l.addView(d, q);
        l.setFocusable(true); l.setSelected(pris);
        l.setContentDescription(a.nom + ", " + Ami.mot(a.statut) + (pris ? ". Retirer des accès rapides" : ". Mettre dans les accès rapides"));
        l.setOnClickListener(x -> {
            SharedPreferences.Editor e = reglages.edit();
            if (pris) { List<String> c = accesChoisis(); c.remove("ami"); e.remove("discordAmi").putString("acces", String.join(",", c)); }
            else ajouterAcces(e.putString("discordAmi", a.id), "ami");
            e.apply();
            remplirRonds();
            if (refaireAmis != null) refaireAmis.run();
        });
        return l;
    }

    private void ajouterAcces(SharedPreferences.Editor e, String c) {
        List<String> l = accesChoisis();
        if (l.contains(c)) return;
        l.add(Math.max(0, l.indexOf("regler")), c);
        e.putString("acces", String.join(",", l));
    }

    // ---- Mode détente

    private void detente() {
        LinearLayout p = Ui.pile(this, true);
        p.setPadding(Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 56));
        Runnable[] refaire = new Runnable[1];
        refaire[0] = () -> { if (p.isAttachedToWindow()) { p.removeAllViews(); garnirDetente(p, refaire[0]); } };
        garnirDetente(p, refaire[0]);
        montrer(new Feuille(this, null, p, this::fermer));
        Detente.change = () -> { refaire[0].run(); remplirRonds(); };
    }

    /** Pour voir le bouton « Arrêter » dans les notifications. Refuser n'empêche pas le son. */
    private void prevenirSon() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 9);
    }

    private void garnirDetente(LinearLayout p, Runnable refaire) {
        LinearLayout e = Ui.pile(this, false);
        e.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.texte(this, "Détente", 32, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        boolean joue = Detente.joue();
        e.addView(Ui.bouton(this, joue ? "Arrêter" : "Lancer", Ui.SOLEIL, Ui.FOND, 56, 19, v -> { if (joue) Detente.arreter(this); else { prevenirSon(); Detente.jouer(this); } refaire.run(); }));
        p.addView(e, Ui.lp(this, Ui.M, Ui.W, 0, 0));

        LinearLayout c = carteDetente(p, "Son");
        int pris = reglages.getInt("detenteSon", 0);
        LinearLayout l = null;
        for (int i = 0; i < Bruit.NOMS.length; i++) {
            int k = i;
            if (i % 4 == 0) c.addView(l = Ui.pile(this, false), Ui.lp(this, Ui.M, Ui.W, 0, 12));
            TextView b = Ui.bouton(this, Bruit.NOMS[i], i == pris ? Ui.CHOIX : Ui.SURFACE, i == pris ? Ui.ENCRE_CHOIX : Ui.ENCRE, 64, 18, v -> {
                reglages.edit().putInt("detenteSon", k).apply();
                if (Detente.joue()) Detente.relire(); else Detente.jouer(this);
                refaire.run();
            });
            b.setBackground(Ui.appui(this, i == pris ? Ui.CHOIX : Ui.SURFACE, 20));
            b.setPadding(0, 0, 0, 0); b.setSelected(i == pris);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i % 4 == 0 ? 0 : Ui.dp(this, 10);
            l.addView(b, q);
        }
        TextView vol = Ui.texte(this, "", 18, Ui.ENCRE, 1);
        c.addView(vol, Ui.lp(this, Ui.W, Ui.W, 0, 20));
        c.addView(curseur("Volume du son", 100, reglages.getInt("detenteVolume", 40), x -> { vol.setText("Volume : " + x + " %"); reglages.edit().putInt("detenteVolume", x).apply(); Detente.relire(); }), Ui.lp(this, Ui.M, 48, 0, 4));
        c.addView(coche("Continuer pendant une vidéo", "detenteAvecVideo", refaire), Ui.lp(this, Ui.M, Ui.W, 0, 6));

        c = carteDetente(p, "Arrêt automatique");
        LinearLayout m = Ui.pile(this, false);
        int[] min = {0, 15, 30, 60, 120};
        String[] noms = {"Jamais", "15 min", "30 min", "1 h", "2 h"};
        for (int i = 0; i < min.length; i++) {
            int x = min[i];
            TextView b = Ui.bouton(this, noms[i], Ui.SURFACE, Ui.ENCRE, 52, 18, v -> { Detente.fin = x == 0 ? 0 : System.currentTimeMillis() + x * 60_000L; if (!Detente.joue()) Detente.jouer(this); refaire.run(); });
            b.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
            q.leftMargin = i == 0 ? 0 : Ui.dp(this, 10);
            m.addView(b, q);
        }
        c.addView(m, Ui.lp(this, Ui.M, Ui.W, 0, 12));
        c.addView(Ui.texte(this, Detente.fin == 0 ? "Le son continue jusqu'à ce que tu l'arrêtes." : "Arrêt en douceur à " + new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(Detente.fin)) + ".", 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 12));

        c = carteDetente(p, "Acouphène");
        boolean filtre = reglages.getBoolean("detenteFiltre", false);
        c.addView(coche("Retirer ma fréquence du son", "detenteFiltre", refaire), Ui.lp(this, Ui.M, Ui.W, 0, 0));
        if (filtre) {
            TextView hz = Ui.texte(this, "", 18, Ui.ENCRE, 1);
            c.addView(hz, Ui.lp(this, Ui.W, Ui.W, 0, 14));
            // L'oreille compte en octaves : le curseur aussi, de 500 Hz à 14 kHz.
            double a = Math.log(500), b = Math.log(14000);
            int depart = (int) Math.round((Math.log(reglages.getInt("detenteHertz", 6000)) - a) / (b - a) * 400);
            c.addView(curseur("Fréquence de l'acouphène", 400, depart, x -> {
                int f = (int) Math.round(Math.exp(a + (b - a) * x / 400) / 10) * 10;
                hz.setText("Fréquence : " + String.format(Locale.FRANCE, "%,d", f) + " Hz");
                reglages.edit().putInt("detenteHertz", f).apply(); Detente.relire();
            }), Ui.lp(this, Ui.M, 48, 0, 4));
            boolean test = Detente.teste();
            c.addView(Ui.bouton(this, test ? "Revenir à l'ambiance" : "Écouter la note", Ui.SURFACE, Ui.ENCRE, 52, 18, v -> { Detente.tester(this, !Detente.teste()); refaire.run(); }), Ui.lp(this, Ui.W, Ui.W, 0, 10));
            c.addView(Ui.texte(this, "Écoute la note et bouge le curseur jusqu'à ce qu'elle ressemble à ton acouphène.", 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        }
        c.addView(Ui.texte(this, "Un son doux peut gêner moins qu'un silence, mais ce n'est pas un traitement. Garde un volume bas. Si l'acouphène est récent, d'un seul côté ou avec une baisse d'audition, consulte vite un médecin.", 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 14));

        c = carteDetente(p, "Plus de sons");
        String noice = "com.github.ashutoshgngwr.noice";
        Intent n = getPackageManager().getLaunchIntentForPackage(noice);
        c.addView(Ui.texte(this, "Noice est une appli libre avec beaucoup d'ambiances enregistrées à mélanger.", 16, Ui.DOUX, 1), Ui.lp(this, Ui.W, Ui.W, 0, 12));
        c.addView(Ui.bouton(this, n != null ? "Ouvrir Noice" : "Voir Noice sur F-Droid", Ui.SURFACE, Ui.ENCRE, 52, 18, v -> {
            try { startActivity(n != null ? n : new Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/" + noice + "/"))); }
            catch (android.content.ActivityNotFoundException x) { dire("Aucun navigateur trouvé."); }
        }), Ui.lp(this, Ui.W, Ui.W, 0, 12));
    }

    private LinearLayout carteDetente(LinearLayout p, String nom) {
        TextView t = Ui.texte(this, nom, 17, Ui.SOLEIL, 2);
        t.setPadding(Ui.dp(this, 16), 0, 0, 0); t.setAccessibilityHeading(true);
        p.addView(t, Ui.lp(this, Ui.W, Ui.W, 0, 24));
        LinearLayout c = Ui.pile(this, true);
        c.setBackground(Ui.forme(this, Ui.CARTE, 24));
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 18));
        p.addView(c, Ui.lp(this, Ui.M, Ui.W, 0, 10));
        return c;
    }

    private View coche(String nom, String cle, Runnable refaire) {
        return Perso.ligneInterrupteur(this, nom, reglages.getBoolean(cle, false), o -> { reglages.edit().putBoolean(cle, o).apply(); if (cle.equals("detenteFiltre") && !o) Detente.tester(this, false); Detente.relire(); refaire.run(); });
    }

    private View curseur(String nom, int max, int valeur, java.util.function.IntConsumer suite) {
        android.widget.SeekBar s = new android.widget.SeekBar(this);
        s.setMax(max); s.setProgress(valeur); s.setContentDescription(nom);
        android.content.res.ColorStateList k = android.content.res.ColorStateList.valueOf(Ui.SOLEIL);
        s.setProgressTintList(k); s.setThumbTintList(k); s.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.DOUX));
        s.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar b, int x, boolean u) { suite.accept(x); }
            @Override public void onStartTrackingTouch(android.widget.SeekBar b) { b.getParent().requestDisallowInterceptTouchEvent(true); }
            @Override public void onStopTrackingTouch(android.widget.SeekBar b) { }
        });
        suite.accept(valeur);
        return s;
    }

    void expliquerSuivi() {
        List<String> lues = new ArrayList<>();
        for (Plat p : ordre()) if (p.suivi && p.installe(this) != null && !discrete(p)) lues.add(nom(p));
        new AlertDialog.Builder(this).setTitle("Suivre le titre en cours")
            .setMessage("Android demande un accès aux notifications, plus large que nécessaire. L'accueil lit seulement le titre en cours dans ces applis : " + String.join(", ", lues) + ". Tor, le navigateur et les autres applis sont ignorés, et rien n'est noté en mode privé. Si tu allumes Discord Rich Presence, il lit aussi le titre en cours dans tes autres plateformes, comme Twitch, pour le montrer sur Discord.")
            .setPositiveButton("Ouvrir le réglage", (x, w) -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
            .setNegativeButton("Annuler", null).show();
    }

    private void menuAppli(String s, String nom, String label) {
        List<String> r = listeRonds();
        Set<String> d = discretes();
        boolean rond = r.contains(s), discrete = d.contains(s);
        choix(nom, new String[] {"Changer le nom ou l'icône", rond ? "Retirer de la barre du bas" : "Épingler à la barre du bas",
            discrete ? "Ne plus la rendre discrète" : "Rendre discrète (cachée, demande le code)", "Infos et désinstallation"}, i -> {
            if (i == 0) { habiller(s, label); return; }
            if (i == 1) { if (rond) r.remove(s); else r.add(s); garderRonds(r); }
            else if (i == 2) {
                if (!discrete && !getSystemService(KeyguardManager.class).isDeviceSecure()) { avecCode(() -> { }); return; }
                if (discrete) d.remove(s); else d.add(s);
                reglages.edit().putStringSet("discretes", d).apply();
            } else { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + s))); return; }
            fermer();
            remplir(true);
        });
    }

    private void menuTitre(Titre t, boolean reprise) {
        List<String> n = new ArrayList<>();
        n.add(prive.dansListe(t.id) ? "Retirer de ma liste" : "Ajouter à ma liste");
        if (reprise) { n.add("Retirer de Reprendre"); n.add("Ne plus jamais noter ce titre"); }
        if (prive.mode()) return;
        if (reprise) n.add(Series.inconnue(t) ? "Nommer la série" : "Modifier les infos");
        choix(t.titre(), n.toArray(new String[0]), i -> {
            if (reprise && i == 3) { if (Series.inconnue(t)) nommer(t, false); else modifier(t); return; }
            if (i == 0) prive.basculerListe(t); else prive.retirer(t, i == 2);
            remplir(true);
        });
    }

    /** Cherche le bon titre par son nom. Avec image, seule l'image change. Le choix est retenu quand le titre revient (voir Prive.corriger). */
    private void nommer(Titre t, boolean image) {
        boolean inconnue = Series.inconnue(t);
        android.widget.EditText e = new android.widget.EditText(this);
        e.setSingleLine(); e.setHint("Nom"); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (!inconnue) { e.setText(t.titre()); e.selectAll(); }
        FrameLayout f = new FrameLayout(this);
        f.setPadding(Ui.dp(this, 24), Ui.dp(this, 8), Ui.dp(this, 24), 0); f.addView(e);
        AlertDialog a = new AlertDialog.Builder(this).setTitle(inconnue ? "Quelle est cette série ?" : image ? "Changer l'image" : "Changer le nom")
            .setMessage(inconnue ? nom(Plat.de(t.plat)) + " ne transmet que l'épisode" + (t.episode.isEmpty() ? "" : " (" + t.episode + ")") + ". Écris le nom une fois : la série sera ensuite reconnue à son image."
                : image ? "Cherche le titre dont tu veux l'image. Le nom ne change pas." : "Ta correction sera reprise chaque fois que ce titre reviendra.")
            .setView(f).setNegativeButton("Annuler", null).setPositiveButton("Chercher", (d, w) -> {
                String s = e.getText().toString().trim();
                if (s.isEmpty()) return;
                Affiches.chercher(s, true, l -> { if (!isDestroyed()) choisirSerie(t, s, l, image); });
            }).create();
        Ui.valider(a, e, android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    }

    private void choisirSerie(Titre t, String s, List<Titre> l, boolean image) {
        if (l == null) dire(image ? "Recherche impossible sans connexion." : "Recherche impossible sans connexion. Tu peux garder le nom écrit.");
        else if (image && l.isEmpty()) dire("Aucun titre trouvé.");
        List<Titre> r = l == null ? new ArrayList<>() : l;
        if (image && r.isEmpty()) return;
        List<String> n = new ArrayList<>();
        for (Titre x : r) n.add(x.nom + (x.annee.isEmpty() ? "" : " (" + x.annee + ")") + (x.serie ? "" : ", film"));
        if (!image) n.add("Garder « " + s + " » sans choisir de titre");
        choix(image ? "Choisis l'image" : "Choisis le bon titre", n.toArray(new String[0]), i -> {
            Titre x = i < r.size() ? r.get(i) : new Titre();
            if (i == r.size()) { x.nom = s; x.id = "local:" + t.plat + ":" + Affiches.normal(s); x.serie = t.serie; }
            if (image) { x.nom = t.titre(); x.annee = t.annee; }
            x.plat = t.plat;
            prive.corriger(t, x);
            Suivi.maintenant();
            if (choisi != null && choisi.id.equals(t.id)) { choisiMain = false; choisi = null; }
            titresChanges();
        });
    }

    private interface Choix { void fait(int i); }

    private void choix(String nom, String[] l, Choix c) {
        new AlertDialog.Builder(this).setTitle(nom).setItems(l, (d, i) -> c.fait(i)).setNegativeButton("Annuler", null).show();
    }

    // ---- Fin de soirée et minuteur

    private void soiree(boolean apresEpisode) {
        int creme = 0xFFF0D9C0, doux = 0xFFCDA98A, brun = 0xFF2E1F16, nuit = 0xFF140D09;
        Titre t = prive.mode() || prive.vus.isEmpty() ? null : prive.vus.get(0);
        LinearLayout p = Ui.pile(this, true);
        p.setBackgroundColor(nuit); p.setGravity(Gravity.CENTER_VERTICAL);
        p.setPadding(Ui.dp(this, 96), 0, Ui.dp(this, 96), 0);
        boolean suite = apresEpisode && t != null;
        TextView g = Ui.texte(this, suite ? "Un dernier épisode ?" : "Tu t'endors devant ?", 80, creme, 0);
        g.setLetterSpacing(-.02f); g.setAccessibilityHeading(true);
        p.addView(g);
        String quoi = "Il est " + new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date()) + "." + (suite ? " Tu regardais " + t.titre() + "." : " Choisis quand couper la vidéo.");
        p.addView(Ui.texte(this, quoi, 24, doux, 1), Ui.lp(this, Ui.W, Ui.W, 0, 18));
        LinearLayout a = Ui.pile(this, false);
        if (suite) a.addView(Ui.bouton(this, "Continuer sur " + Plat.de(t.plat).nom, 0xFFD9834A, nuit, 80, 23, v -> { fermer(); lancer(t); }));
        a.addView(Ui.bouton(this, "J'arrête pour ce soir", brun, creme, 80, 23, v -> { Minuteur.regler(this, 0); fermer(); veille(); }), Ui.lp(this, Ui.W, Ui.W, suite ? 16 : 0, 0));
        p.addView(a, Ui.lp(this, Ui.W, Ui.W, 0, 48));
        TextView q = Ui.texte(this, "Mettre la vidéo en pause", 22, creme, 3);
        p.addView(q, Ui.lp(this, Ui.W, Ui.W, 0, 52));
        LinearLayout m = Ui.pile(this, false);
        TextView note = Ui.texte(this, "", 18, doux, 1);
        int[] min = {-1, 15, 30, 60, 120, 0};
        String[] noms = {"Choisir l'heure", "Dans 15 min", "Dans 30 min", "Dans 1 h", "Dans 2 h", "Pas de pause"};
        Runnable dire = () -> {
            long f = Minuteur.fin(this);
            note.setText(f == 0 ? "Pas de minuteur en cours." : "Pause à " + new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date(f)) + ", puis l'écran s'éteint tout seul.");
        };
        for (int i = 0; i < min.length; i++) {
            int x = min[i];
            m.addView(Ui.bouton(this, noms[i], brun, creme, 52, 18, v -> { Runnable fait = () -> {
                for (int k = 0; k < m.getChildCount(); k++) {
                    TextView b = (TextView) m.getChildAt(k);
                    b.setBackground(Ui.appui(this, b == v ? creme : brun, 26)); b.setTextColor(b == v ? nuit : creme);
                }
                dire.run(); remplirRonds(); actualiserEtat();
                };
                if (x >= 0) { Minuteur.regler(this, x); fait.run(); return; }
                long f = Minuteur.fin(this);
                java.util.Calendar d = java.util.Calendar.getInstance();
                if (f > 0) d.setTimeInMillis(f); else d.add(java.util.Calendar.MINUTE, 30);
                new android.app.TimePickerDialog(this, (z, h, n) -> { Minuteur.regler(this, h, n); fait.run(); }, d.get(java.util.Calendar.HOUR_OF_DAY), d.get(java.util.Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(this)).show();
            }), Ui.lp(this, Ui.W, Ui.W, i == 0 ? 0 : 12, 0));
        }
        p.addView(m, Ui.lp(this, Ui.W, Ui.W, 0, 16));
        dire.run();
        p.addView(note, Ui.lp(this, Ui.W, Ui.W, 0, 16));
        FrameLayout c = new FrameLayout(this);
        c.setBackgroundColor(nuit);
        c.addView(p, Ui.fp(Ui.M, Ui.M, 0));
        FrameLayout.LayoutParams f = Ui.fp(Ui.W, Ui.W, Gravity.TOP | Gravity.END);
        f.setMargins(0, Ui.dp(this, 28), Ui.dp(this, 48), 0);
        c.addView(Ui.bouton(this, "Fermer", brun, creme, 48, 18, v -> fermer()), f);
        montrer(c);
    }

    private void montrer(View v) {
        fermer(!(v instanceof Horloge));
        v.setClickable(true);
        calque = v;
        racine.getChildAt(0).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        racine.addView(v, Ui.fp(Ui.M, Ui.M, 0));
        // L'horloge couvre tout : rien ne doit s'animer dessous de la nuit.
        if (v instanceof Horloge) racine.getChildAt(0).setVisibility(View.INVISIBLE);
        WindowInsetsController c = getWindow().getInsetsController();
        if (c != null && v instanceof Horloge) c.hide(WindowInsets.Type.navigationBars());
    }

    private void fermer() { fermer(true); }

    private void fermer(boolean rallumer) {
        if (rallumer) luminosite(-1f);
        if (calque == null) return;
        View parti = calque;
        Detente.change = null;
        refaireDiscord = null; refaireTitres = null; refaireAmis = null;
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(racine.getWindowToken(), 0);
        if (parti instanceof Feuille) ((Feuille) parti).sortir(() -> racine.removeView(parti)); else racine.removeView(parti);
        WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) c.show(WindowInsets.Type.navigationBars());
        calque = null;
        racine.getChildAt(0).setVisibility(View.VISIBLE);
        racine.getChildAt(0).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }
}
