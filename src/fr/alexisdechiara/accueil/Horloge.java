package fr.alexisdechiara.accueil;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** L'horloge façon Nest Hub. Elle ne montre que des tendances, jamais ce qui a été regardé. */
final class Horloge extends FrameLayout {
    interface Hote { void toucher(Titre t); void lumineux(boolean oui); }
    private static final long METEO = 30 * 60_000L;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Hote hote;
    private final Context c = getContext();
    private TextView heure, date, titre, source;
    private ImageView vignette;
    private boolean nuit;
    private Titre idee;
    private List<Titre> idees = new ArrayList<>();
    private int tours;
    private volatile String meteo = "";
    private volatile long meteoLe;
    private final Runnable minute = new Runnable() {
        @Override public void run() { actualiser(); h.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000 + 50); }
    };

    Horloge(Context c, Hote hote) {
        super(c);
        this.hote = hote;
        android.content.SharedPreferences r = Prive.de(c).reglages();
        java.util.Set<String> sans = r.getStringSet("masquees", Collections.emptySet()), discretes = r.getStringSet("discretes", Collections.emptySet());
        // Seulement ce qui peut s'ouvrir : une appli absente, masquée ou discrète ne propose rien.
        for (Titre t : Catalogue.de(c).tous()) { Plat p = Plat.de(t.plat); String s = p == null ? null : p.installe(c); if (s != null && !sans.contains(p.cle) && !discretes.contains(s)) idees.add(t); }
        Collections.shuffle(idees);
        construire();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(minute); }
    @Override protected void onDetachedFromWindow() { removeCallbacks(minute); h.removeCallbacks(minute); super.onDetachedFromWindow(); }

    private boolean estNuit() { return Prive.de(c).nuit(); }

    private void construire() {
        removeAllViews();
        nuit = estNuit();
        hote.lumineux(!nuit);
        setBackgroundColor(nuit ? 0xFF000000 : 0xFF17324A);
        setOnClickListener(v -> hote.toucher(null));
        int encre = nuit ? 0xFFB0623A : Ui.ENCRE;
        LinearLayout bloc = Ui.pile(c, true);
        heure = Ui.texte(c, "", nuit ? 280 : 188, encre, 0);
        heure.setLetterSpacing(-.035f); heure.setMaxLines(1);
        heure.setText(new SimpleDateFormat("HH:mm", Locale.FRANCE).format(new Date()));
        date = Ui.texte(c, "", 26, encre, 2);
        bloc.addView(heure, Ui.lp(c, Ui.W, Ui.W, 0, 0));
        bloc.addView(date, Ui.lp(c, Ui.W, Ui.W, 6, 8));
        if (nuit) {
            bloc.setGravity(Gravity.CENTER_HORIZONTAL);
            addView(bloc, Ui.fp(Ui.W, Ui.W, Gravity.CENTER));
            return;
        }
        ImageView p = new ImageView(c);
        p.setScaleType(ImageView.ScaleType.CENTER_CROP);
        p.setImageResource(R.drawable.paysage);
        addView(p, 0, Ui.fp(Ui.M, Ui.M, 0));
        FrameLayout.LayoutParams g = Ui.fp(Ui.W, Ui.W, Gravity.BOTTOM | Gravity.START);
        g.setMargins(Ui.dp(c, 58), 0, 0, Ui.dp(c, 56));
        addView(bloc, g);
        if (idees.isEmpty()) return;
        LinearLayout carte = Ui.pile(c, false);
        carte.setGravity(Gravity.CENTER_VERTICAL);
        carte.setBackground(Ui.forme(c, Ui.ENCRE, 24));
        int m = Ui.dp(c, 16);
        carte.setPadding(m, m, m, m);
        vignette = new ImageView(c);
        vignette.setScaleType(ImageView.ScaleType.CENTER_CROP);
        vignette.setBackgroundColor(Ui.SURFACE);
        Ui.arrondir(vignette, 14);
        carte.addView(vignette, Ui.lp(c, 150, 96, 0, 0));
        LinearLayout t = Ui.pile(c, true);
        titre = Ui.texte(c, "", 24, 0xFF13283A, 0);
        titre.setMaxLines(2); titre.setEllipsize(android.text.TextUtils.TruncateAt.END);
        source = Ui.texte(c, "", 16, 0xFF40525F, 1);
        t.addView(Ui.texte(c, "Une idée pour ce soir", 16, 0xFF40525F, 2));
        t.addView(titre, Ui.lp(c, Ui.W, Ui.W, 0, 5));
        t.addView(source, Ui.lp(c, Ui.W, Ui.W, 0, 5));
        carte.addView(t, new LinearLayout.LayoutParams(0, Ui.W, 1));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).leftMargin = Ui.dp(c, 18);
        carte.setOnClickListener(v -> hote.toucher(idee));
        FrameLayout.LayoutParams d = Ui.fp(Ui.dp(c, 430), Ui.W, Gravity.BOTTOM | Gravity.END);
        d.setMargins(0, 0, Ui.dp(c, 56), Ui.dp(c, 56));
        addView(carte, d);
        tours = 0;
    }

    private void actualiser() {
        if (nuit != estNuit()) construire();
        Date n = new Date();
        heure.setText(new SimpleDateFormat("HH:mm", Locale.FRANCE).format(n));
        String d = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(n);
        d = Character.toUpperCase(d.charAt(0)) + d.substring(1);
        date.setText(nuit || meteo.isEmpty() ? d : d + "   " + meteo);
        if (!nuit && !idees.isEmpty() && tours++ % 5 == 0) {
            idee = idees.get(tours / 5 % idees.size());
            titre.setText(idee.titre());
            source.setText(Plat.de(idee.plat).nom + Home.duree(idee, ", "));
            Img.charger(vignette, idee.id, false);
        }
        if (!nuit && Prive.de(c).reglages().getBoolean("meteo", true) && System.currentTimeMillis() - meteoLe > METEO) {
            meteoLe = System.currentTimeMillis();
            new Thread(this::lireMeteo).start();
        }
    }

    private void lireMeteo() {
        try {
            android.content.SharedPreferences r = Prive.de(c).reglages();
            JSONObject o = new JSONObject(Catalogue.lire("https://api.open-meteo.com/v1/forecast?latitude=" + r.getString("ville.lat", "48.86") + "&longitude=" + r.getString("ville.lon", "2.35") + "&current=temperature_2m,weather_code", null)).getJSONObject("current");
            meteo = Math.round(o.getDouble("temperature_2m")) + "° à " + r.getString("ville", "Paris") + ", " + ciel(o.getInt("weather_code"));
            h.post(() -> { if (isAttachedToWindow()) { tours = Math.max(tours, 1); actualiser(); } });
        } catch (Exception e) { Log.w("Accueil", "météo : " + e.getMessage()); }
    }

    private static String ciel(int n) {
        if (n == 0) return "ciel clair";
        if (n <= 2) return "quelques nuages";
        if (n == 3) return "couvert";
        if (n <= 48) return "brouillard";
        if (n <= 57) return "bruine";
        if (n <= 67) return "pluie";
        if (n <= 77) return "neige";
        if (n <= 82) return "averses";
        if (n <= 86) return "averses de neige";
        return "orage";
    }
}
