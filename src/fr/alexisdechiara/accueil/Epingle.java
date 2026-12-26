package fr.alexisdechiara.accueil;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherApps;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Ce qu'Android ouvre quand un navigateur demande à poser un site sur l'accueil : rien n'est ajouté sans un « Ajouter ». */
public final class Epingle extends Activity {
    private LinearLayout icones;
    private Bitmap choisie;
    private String adresse = "";
    private boolean touchee;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LauncherApps l = getSystemService(LauncherApps.class);
        LauncherApps.PinItemRequest q = l.getPinItemRequest(getIntent());
        if (q == null || q.getShortcutInfo() == null || !q.isValid()) { finish(); return; }
        Drawable d = null;
        try { d = l.getShortcutIconDrawable(q.getShortcutInfo(), 640); } catch (SecurityException | IllegalStateException e) { /* celle du système suffira */ }
        LinearLayout f = Ui.pile(this, true);
        f.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), 0);
        icones = Ui.pile(this, false);
        f.addView(icones);
        proposer(Site.dessiner(d == null ? getPackageManager().getDefaultActivityIcon() : d), "Icône du navigateur");
        EditText e = new EditText(this);
        e.setSingleLine(); e.setHint("Nom"); e.setText(Site.etiquette(q.getShortcutInfo())); e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(40)});
        f.addView(e, Ui.lp(this, Ui.M, Ui.W, 0, 12));
        AlertDialog a = new AlertDialog.Builder(this).setTitle("Ajouter cette web app ?").setView(f)
            .setMessage("Elle rejoindra tes plateformes sur l'accueil et s'ouvrira d'un toucher, sans tendances ni recommandations.")
            .setPositiveButton("Ajouter", (x, w) -> {
                String cle = Site.ajouter(this, q, e.getText().toString().trim(), choisie);
                if (cle == null) { Toast.makeText(this, "L'ajout n'a pas abouti. Recommence depuis le navigateur.", Toast.LENGTH_LONG).show(); return; }
                // Pour reproposer les icônes du site au moment d'en changer.
                if (!adresse.isEmpty()) Prive.de(this).reglages().edit().putString("adresse." + cle, adresse).apply();
                startActivity(new Intent(this, Home.class).putExtra("site", cle));
            })
            .setNegativeButton("Annuler", null).setOnDismissListener(x -> finish()).create();
        Ui.valider(a, e, android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        chercher();
    }

    /** Le navigateur ne dit pas l'adresse du site ; on la connaît si elle vient d'être tapée dans l'accueil. */
    private void chercher() {
        SharedPreferences r = Prive.de(this).reglages();
        String u = r.getString("siteAdresse", "");
        boolean frais = Math.abs(System.currentTimeMillis() - r.getLong("siteQuand", 0)) < 15 * 60_000L;
        r.edit().remove("siteAdresse").remove("siteQuand").apply();
        if (u.isEmpty() || !frais) return;
        adresse = u;
        new Thread(() -> {
            Bitmap i = IconeSite.chercher(u);
            if (i == null) return;
            Bitmap p = Site.dessiner(new BitmapDrawable(getResources(), i));
            runOnUiThread(() -> { if (!isDestroyed()) proposer(p, "Icône du site"); });
        }).start();
    }

    /** L'icône du site, quand elle existe, est prise d'office ; un toucher choisit l'autre. */
    private void proposer(Bitmap b, String nom) {
        ImageView v = new ImageView(this);
        v.setImageBitmap(b); v.setContentDescription(nom); v.setFocusable(true);
        Ui.arrondir(v, 16);
        v.setOnClickListener(x -> { touchee = true; choisir(v, b); });
        icones.addView(v, Ui.lp(this, 72, 72, icones.getChildCount() == 0 ? 0 : 16, 0));
        if (!touchee) choisir(v, b);
    }

    private void choisir(View v, Bitmap b) {
        choisie = b;
        for (int i = 0; i < icones.getChildCount(); i++) { View x = icones.getChildAt(i); x.setSelected(x == v); x.setAlpha(x == v ? 1 : .35f); }
    }
}
