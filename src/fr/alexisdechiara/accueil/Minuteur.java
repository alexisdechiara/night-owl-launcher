package fr.alexisdechiara.accueil;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;

/** Met la vidéo en pause à l'heure dite ; l'écran s'éteint ensuite tout seul. */
public final class Minuteur extends BroadcastReceiver {
    private static PendingIntent intention(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, Minuteur.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void regler(Context c, int minutes) { jusqua(c, minutes == 0 ? 0 : System.currentTimeMillis() + minutes * 60_000L); }

    /** La prochaine fois qu'il sera cette heure : aujourd'hui, sinon demain. */
    static void regler(Context c, int heure, int minute) {
        java.time.ZonedDateTime m = java.time.ZonedDateTime.now(), f = m.withHour(heure).withMinute(minute).withSecond(0).withNano(0);
        if (!f.isAfter(m)) f = f.plusDays(1);
        jusqua(c, f.toInstant().toEpochMilli());
    }

    private static void jusqua(Context c, long fin) {
        AlarmManager a = c.getSystemService(AlarmManager.class);
        a.cancel(intention(c));
        Prive.de(c).reglages().edit().putLong("minuteur", fin).putLong("minuteurDebut", System.currentTimeMillis()).apply();
        if (fin > 0) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fin, intention(c));
    }

    static long fin(Context c) {
        long f = Prive.de(c).reglages().getLong("minuteur", 0);
        return f > System.currentTimeMillis() ? f : 0;
    }

    /** Ce qui reste sur ce qui était prévu, de 1 à 0. Plein si le départ est inconnu. */
    static float part(Context c) {
        long f = fin(c), d = Prive.de(c).reglages().getLong("minuteurDebut", 0), t = System.currentTimeMillis();
        return f == 0 ? 0 : d <= 0 || d > t ? 1 : (float) (f - t) / (f - d);
    }

    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) {
            // Android oublie les alarmes au redémarrage.
            long f = fin(c);
            if (f > 0) c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, f, intention(c));
            return;
        }
        // Depuis Android 15, seul un service au premier plan peut prendre le son à une autre appli.
        try { c.startForegroundService(new Intent(c, Pause.class)); } catch (RuntimeException e) { pause(c); }
        Prive.de(c).reglages().edit().putLong("minuteur", 0).apply();
    }

    static void pause(Context c) {
        AudioManager a = c.getSystemService(AudioManager.class);
        long t = SystemClock.uptimeMillis();
        a.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
        a.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
        Suivi.pause();
        a.requestAudioFocus(new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).build());
    }
}
