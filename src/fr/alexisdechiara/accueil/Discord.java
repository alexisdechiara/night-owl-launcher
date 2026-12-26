package fr.alexisdechiara.accueil;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Base64;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.json.JSONObject;

/**
 * Le compte Discord, l'envoi de la présence et la lecture de la liste d'amis. La connexion passe par le navigateur (OAuth2 avec PKCE) : l'accueil ne voit jamais
 * le mot de passe et reçoit un jeton limité à la présence et aux amis, gardé chiffré. L'envoi passe par le Social SDK de Discord, qui n'est
 * pas dans le dépôt : sans lui, l'appli se construit quand même et module() répond faux (voir construire.sh).
 */
final class Discord {
    private static final String API = "https://discord.com/api/v10/oauth2/", DROITS = "openid sdk.social_layer_presence";
    private static final long JOUR = 24 * 3600_000L, RESSAI = 60_000;
    /** Ce que renvoie pomper(). */
    static final int FERMEE = 0, EN_COURS = 1, PRETE = 2;
    private static final ExecutorService FIL = Executors.newSingleThreadExecutor();
    private static final Handler UI = new Handler(Looper.getMainLooper());

    // ---- Le module natif (jni/discord.cpp), toujours appelé sur le fil principal

    private static Boolean module;
    private static boolean lance;

    /** Vrai si l'appli a été construite avec le SDK de Discord. */
    static boolean module() {
        if (module == null) try { Class.forName("com.discord.socialsdk.DiscordSocialSdkInit"); System.loadLibrary("discord_partner_sdk"); System.loadLibrary("nightowl_discord"); module = true; }
        catch (ClassNotFoundException | LinkageError e) { module = false; }
        return module;
    }

    /** Le SDK demande un écran de l'appli avant tout autre appel. */
    static void preparer(Activity a) {
        if (lance || !module() || !connecte(a)) return;
        try { Class.forName("com.discord.socialsdk.DiscordSocialSdkInit").getMethod("setEngineActivity", Activity.class).invoke(null, a); lance = true; }
        catch (ReflectiveOperationException e) { Log.w("Accueil", "module Discord", e); }
    }

    private static native void connecter(long application, byte[] jeton);
    private static native void publier(byte[] nom, byte[] details, byte[] etat, byte[] image, byte[] badge, byte[] motBadge, int statut, long debut, long fin);
    private static native void quitter();
    /** Ne montre plus rien, sans se déconnecter. */
    private static native void effacer();
    /** Les amis, à lire avec Ami.lire(), ou null si rien n'a changé depuis le dernier appel. */
    private static native byte[] amis();
    /** Fait avancer le SDK et renvoie l'état de la connexion. */
    private static native int pomper();

    // ---- Le compte

    private static String schema(Context c) { return c.getString(R.string.discord_schema); }
    private static String application(Context c) { return schema(c).substring("discord-".length()); }
    private static String retour(Context c) { return schema(c) + ":/authorize/callback"; }
    static boolean configure(Context c) { return !application(c).equals("0"); }

    private static AtomicFile fichier(Context c) { return new AtomicFile(new File(c.getFilesDir(), "discord.bin")); }
    static boolean connecte(Context c) { return fichier(c).getBaseFile().exists(); }

    private static String hasard() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return base64(b);
    }

    private static String base64(byte[] b) { return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP); }

    static String defi(String secret) {
        try { return base64(MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.US_ASCII))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    /** Ouvre la page d'autorisation de Discord. Le retour arrive dans Home, qui appelle revenir(). */
    static void autoriser(Context c) {
        String secret = hasard(), etat = hasard();
        // Retenus sur le disque : Android peut fermer l'accueil pendant que le navigateur est devant.
        Prive.de(c).reglages().edit().putString("discordSecret", secret).putString("discordEtat", etat).apply();
        c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.com/oauth2/authorize").buildUpon()
            .appendQueryParameter("response_type", "code").appendQueryParameter("client_id", application(c))
            .appendQueryParameter("redirect_uri", retour(c)).appendQueryParameter("scope", DROITS).appendQueryParameter("state", etat)
            .appendQueryParameter("code_challenge", defi(secret)).appendQueryParameter("code_challenge_method", "S256").build()));
    }

    static boolean estRetour(Context c, Uri u) { return u != null && configure(c) && schema(c).equals(u.getScheme()); }

    /** suite reçoit null si le compte est connecté, sinon ce qu'il faut dire. */
    static void revenir(Context c, Uri u, Consumer<String> suite) {
        android.content.SharedPreferences r = Prive.de(c).reglages();
        String secret = r.getString("discordSecret", ""), etat = r.getString("discordEtat", ""), code = u.getQueryParameter("code");
        // N'importe quelle appli peut ouvrir ce lien : sans l'état attendu, il est ignoré et la demande en cours reste valable.
        if (etat.isEmpty() || !etat.equals(u.getQueryParameter("state"))) return;
        r.edit().remove("discordSecret").remove("discordEtat").apply();
        if (code == null) { suite.accept("Connexion à Discord annulée."); return; }
        Context a = c.getApplicationContext();
        FIL.execute(() -> {
            String erreur = null;
            try { garder(a, demander("token", "grant_type", "authorization_code", "client_id", application(a), "code", code, "redirect_uri", retour(a), "code_verifier", secret)); }
            catch (Refus e) { Log.w("Accueil", "Discord : " + e.getMessage()); erreur = "Discord a refusé la connexion (" + e.getMessage() + ")."; }
            catch (Exception e) { Log.w("Accueil", "Discord", e); erreur = "Discord est injoignable. Vérifie le Wi-Fi."; }
            String x = erreur;
            UI.post(() -> suite.accept(x));
        });
    }

    /** Oublie le compte ici, et demande à Discord d'annuler le jeton. */
    static void oublier(Context c) {
        Context a = c.getApplicationContext();
        amisVoulus = false; liste = Collections.emptyList();
        fermer();
        FIL.execute(() -> {
            JSONObject j = null;
            try { j = lire(a); } catch (Exception e) { /* illisible : il reste à le supprimer */ }
            fichier(a).delete();
            UI.post(() -> { if (change != null) change.run(); });
            if (j != null) try { demander("token/revoke", "client_id", application(a), "token", j.optString("relais"), "token_type_hint", "refresh_token"); }
            catch (Exception e) { Log.w("Accueil", "Discord : jeton non annulé", e); }
        });
    }

    private static JSONObject lire(Context c) throws Exception { return new JSONObject(new String(Prive.dechiffrer(fichier(c).readFully()), StandardCharsets.UTF_8)); }

    private static JSONObject garder(Context c, JSONObject recu) throws Exception {
        JSONObject j = new JSONObject().put("acces", recu.getString("access_token")).put("relais", recu.getString("refresh_token"))
            .put("fin", System.currentTimeMillis() + recu.getLong("expires_in") * 1000);
        byte[] d = Prive.chiffrer(j.toString().getBytes(StandardCharsets.UTF_8));
        AtomicFile f = fichier(c);
        FileOutputStream s = f.startWrite();
        try { s.write(d); f.finishWrite(s); } catch (IOException e) { f.failWrite(s); throw e; }
        return j;
    }

    /** Un jeton encore valable, renouvelé un jour avant sa fin. Hors du fil principal. */
    private static String jeton(Context c, boolean neuf) throws Exception {
        JSONObject j = lire(c);
        if (neuf || j.getLong("fin") - System.currentTimeMillis() < JOUR)
            j = garder(c, demander("token", "grant_type", "refresh_token", "client_id", application(c), "refresh_token", j.getString("relais")));
        return j.getString("acces");
    }

    /** Discord a répondu non, à la différence d'une panne de réseau. */
    static final class Refus extends IOException { Refus(String m) { super(m); } }

    private static JSONObject demander(String chemin, String... champs) throws Exception {
        Uri.Builder b = new Uri.Builder();
        for (int i = 0; i < champs.length; i += 2) b.appendQueryParameter(champs[i], champs[i + 1]);
        HttpURLConnection h = (HttpURLConnection) new URL(API + chemin).openConnection();
        try {
            h.setConnectTimeout(12000); h.setReadTimeout(20000); h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            h.getOutputStream().write(b.build().getEncodedQuery().getBytes(StandardCharsets.UTF_8));
            int code = h.getResponseCode();
            String t = "";
            try (InputStream i = code < 400 ? h.getInputStream() : h.getErrorStream()) { if (i != null) t = new String(Catalogue.octets(i), StandardCharsets.UTF_8); }
            if (code == 400 || code == 401) throw new Refus(erreur(t));
            if (code != 200) throw new IOException("code " + code);
            return t.trim().isEmpty() ? new JSONObject() : new JSONObject(t);
        } finally { h.disconnect(); }
    }

    private static String erreur(String t) { try { return new JSONObject(t).optString("error", "refus"); } catch (org.json.JSONException e) { return "refus"; } }

    // ---- La connexion, ouverte pour montrer une vidéo ou pour voir ses amis

    /** Prévient l'accueil que le compte ou la connexion a changé. */
    static Runnable change;
    private static Presence.Lecture voulue, envoyee;
    private static boolean ouverte, demandee;
    private static int etat = FERMEE;
    private static long essai;
    private static int echecs;
    private static Context contexte;
    private static final Runnable TOUR = Discord::tour;

    static boolean enLigne() { return etat == PRETE; }

    /** Prévient l'accueil que la liste d'amis a changé. */
    static Runnable amisChange;
    private static boolean amisVoulus;
    private static List<Ami> liste = Collections.emptyList();
    private static final Runnable LACHER = () -> { amisVoulus = false; ajuster(); };

    /** Les amis, connectés d'abord. Vide avant la première connexion. */
    static List<Ami> liste() { return liste; }
    static Ami ami(String id) { for (Ami a : liste) if (a.id.equals(id)) return a; return null; }
    /** Le statut à montrer : hors connexion, le dernier reçu n'est peut-être plus vrai. */
    static int statut(Ami a) { return enLigne() ? a.statut : Ami.INCONNU; }

    /** Ce que Discord doit montrer, ou null pour rien. La connexion montre aussi le compte en ligne : elle se ferme dès qu'elle ne sert plus. */
    static void montrer(Context c, Presence.Lecture l) {
        contexte = c.getApplicationContext();
        voulue = l;
        ajuster();
    }

    /** Tient la liste d'amis à jour, ou arrête après delai : un aller-retour dans une appli ne doit pas couper puis rouvrir la connexion. */
    static void suivreAmis(Context c, boolean oui, long delai) {
        contexte = c.getApplicationContext();
        UI.removeCallbacks(LACHER);
        if (!oui) { if (amisVoulus) { if (delai > 0) UI.postDelayed(LACHER, delai); else LACHER.run(); } return; }
        if (amisVoulus && ouverte) return;
        amisVoulus = true;
        ajuster();
    }

    private static boolean utile() { return voulue != null || amisVoulus; }

    private static void ajuster() {
        if (!utile() || !connecte(contexte)) { fermer(); return; }
        if (!lance) return; // l'accueil n'a pas encore été affiché depuis le démarrage
        UI.removeCallbacks(TOUR);
        UI.post(TOUR);
    }

    private static void fermer() {
        UI.removeCallbacks(TOUR);
        if (ouverte) quitter();
        ouverte = false; envoyee = null; echecs = 0; essai = 0; etat(FERMEE);
    }

    private static void etat(int e) { if (e == etat) return; etat = e; if (change != null) change.run(); }

    private static void relireAmis() {
        byte[] b = amis();
        if (b == null) return;
        List<Ami> l = Ami.lire(b);
        if (l.equals(liste)) return;
        liste = l;
        if (amisChange != null) amisChange.run();
    }

    private static void tour() {
        if (!utile()) return;
        UI.postDelayed(TOUR, 1000);
        if (ouverte) etat(pomper());
        if (etat == PRETE) {
            echecs = 0;
            if (amisVoulus) relireAmis();
            if (Objects.equals(voulue, envoyee)) return;
            envoyee = voulue;
            if (voulue == null) effacer();
            else publier(octets(voulue.nom), octets(voulue.details), octets(voulue.etat), octets(voulue.image), octets(voulue.badge), octets(voulue.motBadge), voulue.statut, voulue.debut, voulue.fin);
            if (change != null) change.run();
            return;
        }
        envoyee = null;
        long t = SystemClock.elapsedRealtime();
        // Une connexion en cours a une minute pour aboutir. Ensuite l'attente double, jusqu'à une demi-heure.
        if (demandee || essai > 0 && t - essai < Math.min(RESSAI << Math.min(echecs, 5), 30 * 60_000L)) return;
        boolean neuf = echecs == 1; // le jeton a pu être annulé avant sa date
        essai = t; echecs++; demandee = true;
        Context c = contexte;
        FIL.execute(() -> {
            String j = null; boolean refus = false;
            try { j = jeton(c, neuf); }
            catch (Refus | javax.crypto.AEADBadTagException | java.security.UnrecoverableKeyException e) { refus = true; Log.w("Accueil", "Discord : compte à reconnecter", e); fichier(c).delete(); }
            catch (Exception e) { Log.w("Accueil", "Discord : pas de jeton", e); }
            String x = j; boolean perdu = refus;
            UI.post(() -> {
                demandee = false;
                if (perdu) { fermer(); if (change != null) change.run(); return; }
                if (x == null || !utile() || !connecte(c)) return;
                if (ouverte) quitter();
                ouverte = true;
                connecter(Long.parseUnsignedLong(application(c)), octets(x));
            });
        });
    }

    /** En octets : les chaînes de JNI abîment les emojis. */
    private static byte[] octets(String s) { return s.getBytes(StandardCharsets.UTF_8); }
}
