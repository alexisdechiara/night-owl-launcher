package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Le nom et l'icône choisis pour une appli. Ils valent partout dans l'accueil et ne touchent pas l'appli elle-même. */
final class Apparence extends ScrollView {
    private static final int COTE = 288;

    static String nom(SharedPreferences r, String paquet, String defaut) { return r.getString("nom." + paquet, defaut); }

    private static File fichier(Context c, String paquet) { return new File(new File(c.getFilesDir(), "icones"), paquet + ".png"); }

    static Bitmap icone(Context c, String paquet) {
        File f = fichier(c, paquet);
        return f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    static void oublier(Context c, String paquet) { fichier(c, paquet).delete(); }

    private final Home home;
    private final String paquet, defaut;
    private final Bitmap origine;
    private final EditText champ;
    private final ImageView apercu;
    private final TextView note;
    private final LinearLayout corps;
    /** Toutes les icônes proposées ; une seule porte le contour de sélection. */
    private final List<ImageView> vignettes = new ArrayList<>();
    private LinearLayout web;
    private TextView etat;
    private int recherche;
    private Bitmap choisie;
    private boolean remise;

    /** origine : l'icône de l'appli elle-même. Quand un pack est actif, c'est la sienne que l'on retrouve en annulant un choix. */
    Apparence(Home h, String paquet, String defaut, Bitmap origine) {
        super(h);
        home = h; this.paquet = paquet; this.defaut = defaut;
        Bitmap duPack = Pack.icone(h, paquet);
        this.origine = duPack != null ? duPack : origine;
        SharedPreferences r = Prive.de(h).reglages();
        setBackgroundColor(Ui.FOND);
        LinearLayout p = Ui.pile(h, true);
        p.setPadding(Ui.dp(h, 48), Ui.dp(h, 28), Ui.dp(h, 48), Ui.dp(h, 40));
        LinearLayout e = Ui.pile(h, false);
        e.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.texte(h, Mots.de(R.string.nom_et_icone), 38, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        e.addView(Ui.bouton(h, Mots.de(R.string.annuler), Ui.SURFACE, Ui.ENCRE, 48, 18, v -> fin()));
        e.addView(Ui.bouton(h, Mots.de(R.string.enregistrer), Ui.SOLEIL, Ui.FOND, 48, 18, v -> enregistrer()), Ui.lp(h, Ui.W, Ui.W, 12, 0));
        p.addView(e);

        note = Ui.texte(h, Mots.de(R.string.apparence_aide), 17, Ui.DOUX, 1);
        LinearLayout l = Ui.pile(h, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        apercu = new ImageView(h);
        apercu.setScaleType(ImageView.ScaleType.FIT_XY);
        apercu.setContentDescription(Mots.de(R.string.icone_choisie));
        Bitmap b = icone(h, paquet);
        apercu.setImageBitmap(b != null ? b : this.origine);
        Ui.arrondir(apercu, 24);
        l.addView(apercu, Ui.lp(h, 112, 112, 0, 0));
        champ = new EditText(h);
        champ.setSingleLine(); champ.setText(nom(r, paquet, defaut)); champ.setHint(defaut);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champ.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        champ.setTextColor(Ui.ENCRE); champ.setHintTextColor(Ui.DOUX); champ.setTypeface(Ui.police(h, 3));
        champ.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 24);
        champ.setContentDescription(Mots.de(R.string.nom_affiche));
        champ.setBackground(Ui.forme(h, Ui.SURFACE, 16));
        champ.setPadding(Ui.dp(h, 20), 0, Ui.dp(h, 20), 0);
        champ.setOnEditorActionListener((v, a, k) -> { if (a != EditorInfo.IME_ACTION_DONE) return false; clavier(); return true; });
        LinearLayout d = Ui.pile(h, true);
        d.addView(champ, Ui.lp(h, Ui.M, 60, 0, 0));
        LinearLayout a = Ui.pile(h, false);
        a.addView(Ui.bouton(h, Mots.de(R.string.image_tablette), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> h.choisirImage(this::lire)));
        a.addView(Ui.bouton(h, duPack != null ? Mots.de(R.string.remettre_pack) : Mots.de(R.string.remettre_original), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> {
            choisie = null; remise = true; champ.setText(defaut); apercu.setImageBitmap(this.origine); note.setText(""); entourer(null);
        }), Ui.lp(h, Ui.W, Ui.W, 12, 0));
        android.widget.HorizontalScrollView s = new android.widget.HorizontalScrollView(h);
        s.setHorizontalScrollBarEnabled(false);
        s.addView(a);
        d.addView(s, Ui.lp(h, Ui.M, Ui.W, 0, 14));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.W, 1);
        q.leftMargin = Ui.dp(h, 24);
        l.addView(d, q);
        p.addView(l, Ui.lp(h, Ui.M, Ui.W, 0, 28));

        p.addView(note, Ui.lp(h, Ui.W, Ui.W, 0, 26));
        corps = Ui.pile(h, true);
        p.addView(corps, Ui.lp(h, Ui.M, Ui.W, 0, 0));
        if (duPack != null && origine != null) vignette(section(corps, Mots.de(R.string.icone_appli)), origine, Mots.de(R.string.icone_appli));
        packs();
        web();
        addView(p);
    }

    // ---- Icônes proposées

    /** Un titre et une rangée qui défile. */
    private LinearLayout section(LinearLayout corps, String titre) {
        TextView t = Ui.texte(home, titre, 20, Ui.ENCRE, 2);
        t.setAccessibilityHeading(true);
        corps.addView(t, Ui.lp(home, Ui.W, Ui.W, 0, 28));
        LinearLayout l = Ui.pile(home, false);
        android.widget.HorizontalScrollView s = new android.widget.HorizontalScrollView(home);
        s.setHorizontalScrollBarEnabled(false);
        s.addView(l);
        corps.addView(s, Ui.lp(home, Ui.M, Ui.W, 0, 14));
        return l;
    }

    private void vignette(LinearLayout l, Bitmap b, String nom) {
        ImageView v = new ImageView(home);
        v.setScaleType(ImageView.ScaleType.FIT_XY);
        v.setImageBitmap(b); v.setContentDescription(nom + " " + (l.getChildCount() + 1)); v.setFocusable(true);
        Ui.arrondir(v, 18);
        v.setOnClickListener(x -> { montrer(b); entourer(v); });
        vignettes.add(v);
        l.addView(v, Ui.lp(home, 84, 84, l.getChildCount() == 0 ? 0 : 14, 0));
    }

    private void entourer(ImageView pris) {
        for (ImageView v : vignettes) {
            v.setSelected(v == pris);
            GradientDrawable g = null;
            if (v == pris) { g = new GradientDrawable(); g.setCornerRadius(Ui.dp(home, 18)); g.setStroke(Ui.dp(home, 4), Ui.SOLEIL); }
            v.setForeground(g);
        }
    }

    /** Chaque pack installé montre ce qu'il a pour cette appli, qu'il soit choisi ou non. */
    private void packs() {
        LinearLayout place = Ui.pile(home, true);
        corps.addView(place, Ui.lp(home, Ui.M, Ui.W, 0, 0));
        java.util.Set<String> discretes = new java.util.HashSet<>(Prive.de(home).reglages().getStringSet("discretes", java.util.Collections.emptySet()));
        new Thread(() -> Pack.installes(home).forEach((s, n) -> {
            if (discretes.contains(s)) return;
            List<Bitmap> l;
            try { l = new Pack(home, s).propositions(home, paquet, defaut); } catch (android.content.pm.PackageManager.NameNotFoundException e) { return; }
            if (!l.isEmpty()) home.runOnUiThread(() -> { LinearLayout r = section(place, n); for (Bitmap b : l) vignette(r, b, n); });
        })).start();
    }

    /** Une plateforme connue ou une adresse déjà gardée est cherchée d'office ; le reste attend un toucher. */
    private void web() {
        web = section(corps, Mots.de(R.string.sur_le_web));
        etat = Ui.texte(home, "", 17, Ui.DOUX, 1);
        corps.addView(etat, Ui.lp(home, Ui.W, Ui.W, 0, 0));
        corps.addView(Ui.bouton(home, Mots.de(R.string.chercher_site), Ui.SURFACE, Ui.ENCRE, 48, 17, v -> demander()), Ui.lp(home, Ui.W, Ui.W, 0, 14));
        String a = adresse();
        if (a.isEmpty()) etat.setText(Mots.de(R.string.chercher_site_aide)); else chercher(a);
    }

    private String adresse() { return Prive.de(home).reglages().getString("adresse." + paquet, IconeSite.adresse(Plat.duPaquet(paquet))); }

    /** Le nom de paquet reprend souvent l'adresse à l'envers : com.spotify.music donne spotify.com. Proposé, jamais visité d'office. */
    private String supposee() {
        String[] m = paquet.split("\\.");
        return Site.est(paquet) || m.length < 3 || m[1].matches("google|android|github|gitlab") ? "" : m[1] + "." + m[0];
    }

    private void demander() {
        EditText e = new EditText(home);
        String a = adresse();
        e.setSingleLine(); e.setHint(Mots.de(R.string.adresse_site)); e.setText(a.isEmpty() ? supposee() : a.replaceFirst("(?i)^https?://", "")); e.setSelectAllOnFocus(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        android.widget.FrameLayout f = new android.widget.FrameLayout(home);
        f.setPadding(Ui.dp(home, 20), Ui.dp(home, 8), Ui.dp(home, 20), 0);
        f.addView(e);
        Ui.valider(new android.app.AlertDialog.Builder(home).setTitle(Mots.de(R.string.chercher_site)).setView(f)
            .setMessage(Mots.de(R.string.chercher_site_texte))
            .setPositiveButton(Mots.de(R.string.chercher), (d, w) -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) chercher(s); })
            .setNegativeButton(Mots.de(R.string.annuler), null).create(), e, EditorInfo.IME_ACTION_SEARCH);
    }

    /** Une recherche plus récente remplace celle-ci. L'adresse qui a donné des icônes est gardée pour la prochaine fois. */
    private void chercher(String saisie) {
        String adresse = "https://" + saisie.replaceFirst("(?i)^https?://", "");
        int n = ++recherche;
        for (int i = 0; i < web.getChildCount(); i++) vignettes.remove(web.getChildAt(i));
        web.removeAllViews();
        etat.setText(Mots.de(R.string.recherche_en_cours));
        new Thread(() -> {
            List<Bitmap> l = habiller(IconeSite.toutes(adresse));
            home.runOnUiThread(() -> {
                if (n != recherche) return;
                if (!l.isEmpty()) Prive.de(home).reglages().edit().putString("adresse." + paquet, adresse).apply();
                for (Bitmap b : l) vignette(web, b, Mots.de(R.string.icone_site));
                etat.setText(l.isEmpty() ? Mots.de(R.string.icones_aucune, adresse.substring(8)) : Mots.de(R.string.icones_trouvees, adresse.substring(8)));
            });
        }).start();
    }

    private List<Bitmap> habiller(List<Bitmap> l) {
        List<Bitmap> r = new ArrayList<>();
        for (Bitmap b : l) {
            Bitmap x = Site.dessiner(new android.graphics.drawable.BitmapDrawable(home.getResources(), b));
            if (r.stream().noneMatch(x::sameAs)) r.add(x);
        }
        return r;
    }

    private void clavier() {
        champ.clearFocus();
        home.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(), 0);
    }

    private void fin() { clavier(); home.quitterPerso(); }

    private void montrer(Bitmap b) { choisie = b; remise = false; apercu.setImageBitmap(b); }

    private void lire(Uri u) {
        new Thread(() -> {
            Bitmap b = null;
            try {
                b = carre(ImageDecoder.decodeBitmap(ImageDecoder.createSource(home.getContentResolver(), u), (d, i, s) -> {
                    d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    d.setTargetSampleSize(Math.max(1, Math.min(i.getSize().getWidth(), i.getSize().getHeight()) / COTE));
                }));
            } catch (IOException | RuntimeException e) { Log.w("Accueil", "icône : " + e.getMessage()); }
            Bitmap r = b;
            home.runOnUiThread(() -> { if (r != null) { montrer(r); entourer(null); } else note.setText(Mots.de(R.string.image_illisible)); });
        }).start();
    }

    /** Le carré du milieu, à la taille gardée. */
    private static Bitmap carre(Bitmap b) {
        if (b == null) return null;
        int c = Math.min(b.getWidth(), b.getHeight()), x = (b.getWidth() - c) / 2, y = (b.getHeight() - c) / 2;
        Bitmap r = Bitmap.createBitmap(COTE, COTE, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(r);
        k.drawColor(Ui.SURFACE);
        k.drawBitmap(b, new Rect(x, y, x + c, y + c), new Rect(0, 0, COTE, COTE), new Paint(Paint.FILTER_BITMAP_FLAG));
        return r;
    }

    private void enregistrer() {
        String s = champ.getText().toString().trim();
        SharedPreferences.Editor e = Prive.de(home).reglages().edit();
        if (s.isEmpty() || s.equals(defaut)) e.remove("nom." + paquet); else e.putString("nom." + paquet, s);
        e.apply();
        File f = fichier(home, paquet);
        if (choisie != null) {
            f.getParentFile().mkdirs();
            try (FileOutputStream o = new FileOutputStream(f)) { choisie.compress(Bitmap.CompressFormat.PNG, 100, o); }
            catch (IOException x) { f.delete(); note.setText(Mots.de(R.string.icone_non_enregistree)); return; }
        } else if (remise) f.delete();
        clavier();
        home.apparenceChangee();
    }
}
