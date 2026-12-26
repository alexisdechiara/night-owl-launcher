package fr.alexisdechiara.accueil;

import android.accessibilityservice.AccessibilityService;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;

/**
 * À l'heure choisie, demande par-dessus la vidéo si quelqu'un regarde encore. Sans réponse en une minute, met en pause et en veille.
 * Le service d'accessibilité est le seul moyen pour une appli de se montrer par-dessus une autre et d'éteindre l'écran.
 * Il ne reçoit aucun évènement et ne lit pas l'écran (voir res/xml/nuit.xml).
 */
public final class Nuit extends AccessibilityService {
    private static final int DELAI = 60;
    private static Nuit ici;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final AlarmManager.OnAlarmListener alarme = this::sonner;
    private long prevue;
    private View question;
    private TextView compte;
    private int reste;

    static boolean actif(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName n = new ComponentName(c, Nuit.class);
        for (String x : s.split(":")) if (n.equals(ComponentName.unflattenFromString(x))) return true;
        return false;
    }

    /** À appeler quand un réglage change. */
    static void replanifier() { if (ici != null) ici.planifier(); }

    /** Montre la question tout de suite. Renvoie false si le service n'est pas en marche. */
    static boolean essayer() {
        if (ici == null) return false;
        ici.demander();
        return true;
    }

    private final BroadcastReceiver ecoute = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) retirer(); else planifier();
        }
    };

    @Override protected void onServiceConnected() {
        ici = this;
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(ecoute, f);
        planifier();
    }

    @Override public boolean onUnbind(Intent i) {
        if (ici == this) {
            ici = null;
            retirer();
            getSystemService(AlarmManager.class).cancel(alarme);
            unregisterReceiver(ecoute);
        }
        return super.onUnbind(i);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    private SharedPreferences reglages() { return Prive.de(this).reglages(); }

    private void planifier() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, reglages().getInt("nuitHeure", 0));
        c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) c.add(Calendar.DATE, 1);
        armer(c.getTimeInMillis());
    }

    private void armer(long quand) {
        AlarmManager a = getSystemService(AlarmManager.class);
        a.cancel(alarme);
        if (!reglages().getBoolean("veilleNuit", false)) return;
        prevue = quand;
        a.setExact(AlarmManager.RTC_WAKEUP, quand, "nuit", alarme, h);
    }

    private void sonner() {
        long retard = System.currentTimeMillis() - prevue;
        planifier();
        // Une tablette endormie peut recevoir l'alarme bien plus tard : on ne demande rien au réveil.
        if (retard < 5 * 60_000L && getSystemService(PowerManager.class).isInteractive()
            && !getSystemService(KeyguardManager.class).isKeyguardLocked()) demander();
    }

    private void demander() {
        if (question != null) return;
        FrameLayout fond = new FrameLayout(this);
        fond.setBackgroundColor(0xB3000000);
        LinearLayout carte = Ui.pile(this, true);
        carte.setGravity(Gravity.CENTER_HORIZONTAL);
        carte.setPadding(Ui.dp(this, 48), Ui.dp(this, 40), Ui.dp(this, 48), Ui.dp(this, 40));
        carte.setBackground(Ui.forme(this, Ui.CARTE, 28));
        TextView t = Ui.texte(this, "Tu regardes encore ?", 34, Ui.ENCRE, 0);
        t.setGravity(Gravity.CENTER);
        carte.addView(t);
        compte = Ui.texte(this, "", 18, Ui.DOUX, 1);
        compte.setGravity(Gravity.CENTER);
        carte.addView(compte, Ui.lp(this, Ui.W, Ui.W, 0, 12));
        TextView oui = Ui.bouton(this, "Oui, je continue", Ui.SOLEIL, Ui.FOND, 88, 24, v -> continuer());
        carte.addView(oui, Ui.lp(this, Ui.M, Ui.W, 0, 28));
        carte.addView(Ui.bouton(this, "Mettre en veille", Ui.SURFACE, Ui.ENCRE, 72, 20, v -> dormir()), Ui.lp(this, Ui.M, Ui.W, 0, 14));
        fond.addView(carte, Ui.fp(Ui.dp(this, 520), Ui.W, Gravity.CENTER));
        // Dans le noir, toucher n'importe où suffit pour répondre oui.
        fond.setOnClickListener(v -> continuer());
        WindowManager.LayoutParams l = new WindowManager.LayoutParams(Ui.M, Ui.M, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Sans prendre la main sur le clavier : la vidéo ne se met pas en pause derrière.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.TRANSLUCENT);
        l.setTitle("Tu regardes encore ?");
        try { getSystemService(WindowManager.class).addView(fond, l); }
        catch (RuntimeException e) { Log.w("Accueil", "question de nuit", e); return; }
        question = fond;
        reste = DELAI;
        decompter.run();
    }

    private final Runnable decompter = new Runnable() {
        @Override public void run() {
            if (question == null) return;
            if (reste <= 0) { dormir(); return; }
            compte.setText("Sans réponse, pause et veille dans " + reste + " s.\nTouche l'écran n'importe où pour continuer.");
            reste--;
            h.postDelayed(this, 1000);
        }
    };

    private void continuer() {
        retirer();
        int m = reglages().getInt("nuitEncore", 0);
        if (m > 0) armer(System.currentTimeMillis() + m * 60_000L);
    }

    private void dormir() {
        retirer();
        Minuteur.pause(this);
        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    private void retirer() {
        h.removeCallbacks(decompter);
        if (question == null) return;
        getSystemService(WindowManager.class).removeView(question);
        question = null;
    }
}
