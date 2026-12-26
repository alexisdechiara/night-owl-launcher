package fr.alexisdechiara.accueil;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.IBinder;
import android.util.Log;

/** Joue les sons du mode détente, même écran éteint, jusqu'à l'arrêt ou la fin du minuteur. */
public final class Detente extends Service {
    private static final String ARRET = "arret", CANAL = "detente";
    private static volatile Detente ici;
    private static volatile boolean demande;
    /** Fin en millisecondes, ou zéro. Son test : la note de l'acouphène, seule. */
    static volatile long fin;
    private static volatile long testJusqua;
    static Runnable change;
    /** Lancé seulement pour entendre la note : tout s'arrête avec elle. */
    private static volatile boolean pourTest;
    /** Un autre son court a pris la place : on se tait sans s'arrêter. */
    private volatile boolean silence;
    /** Casque débranché : la nuit, le son ne doit pas passer sur les haut-parleurs. */
    private final android.content.BroadcastReceiver debranche = new android.content.BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { arreter(c); }
    };

    private volatile boolean tourne;
    private volatile int son;
    private volatile float volume, frequence;
    private volatile boolean filtre;
    private AudioFocusRequest priorite;
    private Thread fil;

    static boolean joue() { return demande; }
    static boolean teste() { return testJusqua > System.currentTimeMillis(); }

    static void jouer(Context c) { demande = true; pourTest = false; c.startForegroundService(new Intent(c, Detente.class)); }
    static void arreter(Context c) { demande = false; pourTest = false; testJusqua = 0; fin = 0; c.stopService(new Intent(c, Detente.class)); prevenir(); }

    /** La note seule, doucement, vingt secondes au plus, pour la comparer à l'acouphène. */
    static void tester(Context c, boolean oui) {
        testJusqua = oui ? System.currentTimeMillis() + 20_000 : 0;
        if (oui && !demande) { jouer(c); pourTest = true; }
        else if (!oui && pourTest) arreter(c);
    }

    /** Relit les réglages pendant la lecture. */
    static void relire() { Detente d = ici; if (d != null) d.lire(); }

    private static void prevenir() { if (change != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> { if (change != null) change.run(); }); }

    private void lire() {
        SharedPreferences r = Prive.de(this).reglages();
        son = r.getInt("detenteSon", 0); volume = r.getInt("detenteVolume", 40) / 100f;
        filtre = r.getBoolean("detenteFiltre", false); frequence = r.getInt("detenteHertz", 6000);
        AudioManager a = getSystemService(AudioManager.class);
        boolean avec = r.getBoolean("detenteAvecVideo", false);
        if (avec && priorite != null) { a.abandonAudioFocusRequest(priorite); priorite = null; }
        if (!avec && priorite == null) {
            // Une vidéo ou un minuteur qui prend le son arrête l'ambiance.
            priorite = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributs())
                .setOnAudioFocusChangeListener(e -> { if (e == AudioManager.AUDIOFOCUS_LOSS) arreter(this); else silence = e == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT; }).build();
            a.requestAudioFocus(priorite);
        }
    }

    private static AudioAttributes attributs() { return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(); }

    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i != null && ARRET.equals(i.getAction())) { arreter(this); return START_NOT_STICKY; }
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CANAL, Mots.de(R.string.mode_detente), NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 3, new Intent(this, Detente.class).setAction(ARRET), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent ouvrir = PendingIntent.getActivity(this, 4, new Intent(this, Home.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CANAL).setSmallIcon(R.drawable.ic_detente).setContentTitle(Mots.de(R.string.mode_detente)).setContentText(Mots.de(R.string.detente_en_cours))
            .setContentIntent(ouvrir).setOngoing(true).addAction(new Notification.Action.Builder(null, Mots.de(R.string.arreter), stop).build()).build();
        startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        if (ici == null) registerReceiver(debranche, new android.content.IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        ici = this;
        lire();
        if (fil == null) { tourne = true; fil = new Thread(this::boucle, "detente"); fil.start(); }
        prevenir();
        return START_NOT_STICKY;
    }

    private void boucle() {
        AudioTrack p = null;
        try {
            AudioFormat f = new AudioFormat.Builder().setSampleRate(Bruit.HZ).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build();
            p = new AudioTrack.Builder().setAudioAttributes(attributs()).setAudioFormat(f).setBufferSizeInBytes(Bruit.HZ).setTransferMode(AudioTrack.MODE_STREAM).build();
            p.play();
            Bruit g = new Bruit(1, 0), d = new Bruit(2, .35);
            short[] s = new short[2 * 2048];
            int actuel = son;
            double gain = 0, note = 0, phase = 0, bas = 0;
            while (tourne || gain > .001) {
                long reste = fin == 0 ? Long.MAX_VALUE : fin - System.currentTimeMillis();
                if (reste <= 0 && tourne) { arreter(this); }
                boolean test = teste();
                if (!test && testJusqua != 0 && tourne) { testJusqua = 0; if (pourTest) arreter(this); else prevenir(); }
                // Le son monte et descend doucement, y compris quand on en change ; il s'éteint sur les trente dernières secondes.
                double but = !tourne || test || pourTest || silence || actuel != son ? 0 : volume * volume * 1.6 * Math.min(1, Math.max(0, reste / 30_000.0)), hz = filtre ? frequence : 0;
                for (int i = 0; i < s.length; i += 2) {
                    gain += (but - gain) * .00018; note += ((test && tourne ? .06 * Math.max(.25, volume) : 0) - note) * .0006;
                    phase += 2 * Math.PI * frequence / Bruit.HZ;
                    if (phase > 2 * Math.PI) phase -= 2 * Math.PI;
                    double t = note * Math.sin(phase);
                    s[i] = court(g.suivant(actuel, hz) * gain + t); s[i + 1] = court(d.suivant(actuel, hz) * gain + t);
                }
                if (actuel != son && gain < .004) actuel = son;
                if (p.write(s, 0, s.length) < 0) break;
            }
        } catch (RuntimeException e) { Log.w("Accueil", "détente", e); }
        finally { if (p != null) p.release(); }
    }

    private static short court(double v) { return (short) (32767 * Math.max(-1, Math.min(1, v))); }

    @Override public void onDestroy() {
        if (ici != null) unregisterReceiver(debranche);
        tourne = false; ici = null; demande = false;
        if (priorite != null) getSystemService(AudioManager.class).abandonAudioFocusRequest(priorite);
        prevenir();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
