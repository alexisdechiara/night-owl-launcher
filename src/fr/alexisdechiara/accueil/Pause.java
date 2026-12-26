package fr.alexisdechiara.accueil;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Quelques secondes au premier plan à la fin du minuteur : Android 15 ne laisse pas prendre le son autrement. */
public final class Pause extends Service {
    @Override public int onStartCommand(Intent i, int f, int id) {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("minuteur", Mots.de(R.string.minuteur_sommeil), NotificationManager.IMPORTANCE_LOW));
        startForeground(8, new Notification.Builder(this, "minuteur").setSmallIcon(R.drawable.ic_lune).setContentTitle(Mots.de(R.string.bonne_nuit)).setContentText(Mots.de(R.string.video_en_pause)).build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        Minuteur.pause(this);
        new Handler(Looper.getMainLooper()).postDelayed(this::stopSelf, 3000);
        return START_NOT_STICKY;
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
