package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Rect;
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
    private Bitmap choisie;
    private boolean remise;

    /** origine : l'icône de l'appli, avant tout changement. */
    Apparence(Home h, String paquet, String defaut, Bitmap origine) {
        super(h);
        home = h; this.paquet = paquet; this.defaut = defaut; this.origine = origine;
        SharedPreferences r = Prive.de(h).reglages();
        setBackgroundColor(Ui.FOND);
        LinearLayout p = Ui.pile(h, true);
        p.setPadding(Ui.dp(h, 48), Ui.dp(h, 28), Ui.dp(h, 48), Ui.dp(h, 40));
        LinearLayout e = Ui.pile(h, false);
        e.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.texte(h, "Nom et icône", 38, Ui.ENCRE, 0);
        t.setAccessibilityHeading(true);
        e.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        e.addView(Ui.bouton(h, "Annuler", Ui.SURFACE, Ui.ENCRE, 48, 18, v -> fin()));
        e.addView(Ui.bouton(h, "Enregistrer", Ui.SOLEIL, Ui.FOND, 48, 18, v -> enregistrer()), Ui.lp(h, Ui.W, Ui.W, 12, 0));
        p.addView(e);

        note = Ui.texte(h, "Écris le nom voulu, par exemple Reddit, puis choisis une image de la tablette si tu veux changer son icône.", 17, Ui.DOUX, 1);
        LinearLayout l = Ui.pile(h, false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        apercu = new ImageView(h);
        apercu.setScaleType(ImageView.ScaleType.FIT_XY);
        apercu.setContentDescription("Icône choisie");
        Bitmap b = icone(h, paquet);
        apercu.setImageBitmap(b != null ? b : origine);
        Ui.arrondir(apercu, 24);
        l.addView(apercu, Ui.lp(h, 112, 112, 0, 0));
        champ = new EditText(h);
        champ.setSingleLine(); champ.setText(nom(r, paquet, defaut)); champ.setHint(defaut);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champ.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        champ.setTextColor(Ui.ENCRE); champ.setHintTextColor(Ui.DOUX); champ.setTypeface(Ui.police(h, 3));
        champ.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 24);
        champ.setContentDescription("Nom affiché");
        champ.setBackground(Ui.forme(h, Ui.SURFACE, 16));
        champ.setPadding(Ui.dp(h, 20), 0, Ui.dp(h, 20), 0);
        champ.setOnEditorActionListener((v, a, k) -> { if (a != EditorInfo.IME_ACTION_DONE) return false; clavier(); return true; });
        LinearLayout d = Ui.pile(h, true);
        d.addView(champ, Ui.lp(h, Ui.M, 60, 0, 0));
        LinearLayout a = Ui.pile(h, false);
        a.addView(Ui.bouton(h, "Image de la tablette", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> h.choisirImage(this::lire)));
        a.addView(Ui.bouton(h, "Remettre l'original", Ui.SURFACE, Ui.ENCRE, 48, 17, v -> {
            choisie = null; remise = true; champ.setText(defaut); apercu.setImageBitmap(origine); note.setText("");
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
        addView(p);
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
            home.runOnUiThread(() -> { if (r != null) montrer(r); else note.setText("Cette image ne s'ouvre pas. Choisis-en une autre."); });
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
            catch (IOException x) { f.delete(); note.setText("L'icône n'a pas pu être enregistrée."); return; }
        } else if (remise) f.delete();
        clavier();
        home.apparenceChangee();
    }
}
