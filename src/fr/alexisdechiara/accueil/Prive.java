package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Ce que l'accueil retient de toi : « Reprendre », « Ma liste » et les titres à ne jamais noter.
 * Chiffré avec une clé qui ne sort pas de la tablette. Si le chiffrement échoue, rien n'est écrit.
 */
final class Prive {
    private static Prive seul;
    private static final String CLE = "accueil-prive";
    private final AtomicFile fichier;
    private final SharedPreferences reglages;
    final List<Titre> vus = new ArrayList<>(), liste = new ArrayList<>();
    final Semaine semaine = new Semaine();
    private final Set<String> jamais = new HashSet<>();
    /** « plateforme:empreinte de l'image » vers la série que tu as nommée (voir Series). */
    private final Map<String, Titre> series = new LinkedHashMap<>();
    /** Tes corrections de nom ou d'image : « plateforme:identifiant » ou « plateforme=nom » détecté, vers le bon titre. */
    private final Map<String, Titre> corriges = new LinkedHashMap<>();
    /** Tes corrections d'épisode : « titre|épisode transmis » vers le bon épisode, et « titre#saison » vers « saison,décalage » pour les suivants. */
    private final Map<String, String> numeros = new LinkedHashMap<>();
    private static final int HISTORIQUE = 60, CORRECTIONS = 400;
    private long ecrit;
    long dernierLancement;

    static synchronized Prive de(Context c) {
        if (seul == null) seul = new Prive(c.getApplicationContext());
        return seul;
    }

    private Prive(Context c) {
        fichier = new AtomicFile(new File(c.getFilesDir(), "prive.bin"));
        reglages = c.getSharedPreferences("reglages", Context.MODE_PRIVATE);
        Ui.regler(c, reglages);
        Plat.migrer(reglages);
        Plat.charger(c, reglages);
        illisible = !relire();
    }

    /** Vrai tant que le fichier existe sans avoir pu être lu : il ne faut alors surtout pas l'écraser. */
    private boolean illisible;

    /** Ajoute ce que contient le fichier. Faux si la lecture a échoué et mérite un autre essai. */
    private boolean relire() {
        if (!fichier.getBaseFile().exists()) return true;
        try { lire(new JSONObject(new String(dechiffrer(fichier.readFully()), StandardCharsets.UTF_8))); return true; }
        catch (javax.crypto.AEADBadTagException | java.security.UnrecoverableKeyException | android.security.keystore.KeyPermanentlyInvalidatedException e) {
            // La clé a disparu : le contenu est perdu, on le met de côté et on repart de zéro.
            Log.w("Accueil", "historique perdu", e);
            return fichier.getBaseFile().renameTo(new File(fichier.getBaseFile().getPath() + ".perdu"));
        } catch (Exception e) { Log.w("Accueil", "historique illisible", e); return false; }
    }

    SharedPreferences reglages() { return reglages; }
    boolean mode() { return reglages.getBoolean("prive", false); }
    void mode(boolean oui) { reglages.edit().putBoolean("prive", oui).apply(); }

    private void lire(JSONObject o) throws Exception {
        JSONArray a = o.getJSONArray("vus"), b = o.getJSONArray("liste"), j = o.getJSONArray("jamais");
        for (int i = 0; i < a.length(); i++) { Titre t = Titre.de(a.getJSONObject(i)); if (place(vus, t.id) < 0) vus.add(t); }
        for (int i = 0; i < b.length(); i++) { Titre t = Titre.de(b.getJSONObject(i)); if (place(liste, t.id) < 0) liste.add(t); }
        for (int i = 0; i < j.length(); i++) jamais.add(j.getString(i));
        JSONObject s = o.optJSONObject("series");
        if (s != null) for (Iterator<String> i = s.keys(); i.hasNext();) { String k = i.next(); series.putIfAbsent(k, Titre.de(s.getJSONObject(k))); }
        JSONObject c = o.optJSONObject("corriges"), e = o.optJSONObject("numeros");
        if (c != null) for (Iterator<String> i = c.keys(); i.hasNext();) { String k = i.next(); corriges.putIfAbsent(k, Titre.de(c.getJSONObject(k))); }
        if (e != null) for (Iterator<String> i = e.keys(); i.hasNext();) { String k = i.next(); numeros.putIfAbsent(k, e.getString(k)); }
        semaine.lire(o.optJSONArray("semaine"));
        dernierLancement = Math.max(dernierLancement, o.optLong("dernier"));
    }

    private void ecrire() {
        if (illisible && !relire()) return;
        illisible = false;
        FileOutputStream s = null;
        try {
            JSONArray a = new JSONArray(), b = new JSONArray(), j = new JSONArray();
            for (Titre t : vus) a.put(t.json());
            for (Titre t : liste) b.put(t.json());
            for (String x : jamais) j.put(x);
            JSONObject n = new JSONObject();
            for (Map.Entry<String, Titre> e : series.entrySet()) n.put(e.getKey(), e.getValue().json());
            JSONObject c = new JSONObject();
            for (Map.Entry<String, Titre> e : corriges.entrySet()) c.put(e.getKey(), e.getValue().json());
            byte[] d = chiffrer(new JSONObject().put("vus", a).put("liste", b).put("jamais", j).put("series", n).put("corriges", c).put("numeros", new JSONObject(numeros)).put("semaine", semaine.json()).put("dernier", dernierLancement)
                .toString().getBytes(StandardCharsets.UTF_8));
            s = fichier.startWrite();
            s.write(d);
            fichier.finishWrite(s);
            ecrit = System.currentTimeMillis();
            List<String> ids = new ArrayList<>();
            for (Titre t : vus) ids.add(t.id);
            for (Titre t : liste) ids.add(t.id);
            Series.menage(dossier(), ids);
        } catch (Exception e) {
            if (s != null) fichier.failWrite(s);
            Log.w("Accueil", "historique non enregistré", e);
        }
    }

    private static SecretKey cle(boolean creer) throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        SecretKey k = (SecretKey) ks.getKey(CLE, null);
        if (k != null) return k;
        if (!creer) throw new java.security.UnrecoverableKeyException("clé absente");
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(CLE, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }

    static byte[] chiffrer(byte[] clair) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, cle(true));
        byte[] iv = c.getIV(), d = c.doFinal(clair), r = new byte[1 + iv.length + d.length];
        r[0] = (byte) iv.length;
        System.arraycopy(iv, 0, r, 1, iv.length);
        System.arraycopy(d, 0, r, 1 + iv.length, d.length);
        return r;
    }

    static byte[] dechiffrer(byte[] r) throws Exception {
        int n = r[0];
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, cle(false), new GCMParameterSpec(128, Arrays.copyOfRange(r, 1, 1 + n)));
        return c.doFinal(r, 1 + n, r.length - 1 - n);
    }

    private static int place(List<Titre> l, String id) {
        for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(id)) return i;
        return -1;
    }

    /** Note un titre ouvert. Sans effet en mode privé, hors des plateformes suivies, ou si le titre est exclu. */
    synchronized void noter(Titre t, String episode) { noter(t, episode, "", 0, 0); }

    /** brut est l'épisode tel qu'il a été transmis, episode ce qu'il faut montrer. */
    synchronized void noter(Titre t, String episode, String brut, long position, long duree) {
        Plat p = Plat.de(t.plat);
        if (mode() || p == null || !p.suivi || jamais.contains(t.id)) return;
        Titre n = Titre.de(t.json());
        int i = place(vus, t.id);
        n.brut = brut; n.position = position; n.duree = duree;
        if (i >= 0) {
            Titre a = vus.remove(i);
            n.episode = a.episode;
            if (n.lie < a.lie) n.lier(a.lecture, a.page, a.lie);
            // Ouvert depuis l'accueil : on ne sait encore rien de plus que la dernière fois.
            if (episode == null || episode.isEmpty()) { n.brut = a.brut; if (duree == 0) { n.position = a.position; n.duree = a.duree; } }
            // Avant, un film Crunchyroll était noté avec son propre nom comme épisode.
            if (Suivi.normal(n.episode).equals(Suivi.normal(t.titre()))) n.episode = "";
        }
        if (episode != null && !episode.isEmpty()) n.episode = episode;
        n.vu = System.currentTimeMillis();
        // Avant, l'épisode Netflix était pris pour le nom de la série.
        vus.removeIf(x -> x.plat.equals(n.plat) && x.id.startsWith("local:") && Series.episode(x.nom) && x.nom.equals(episode));
        vus.add(0, n);
        while (vus.size() > HISTORIQUE) vus.remove(vus.size() - 1);
        dernierLancement = n.vu;
        ecrire();
    }

    /** Garde le lien direct trouvé avec le titre, dans l'historique et dans la liste. */
    synchronized void lier(Titre t) {
        if (mode()) return;
        boolean change = false;
        for (List<Titre> l : Arrays.asList(vus, liste)) for (Titre x : l)
            if (x.id.equals(t.id) && x.plat.equals(t.plat)) { x.lier(t.lecture, t.page, t.lie); change = true; }
        if (change) ecrire();
    }

    /** Où en est la lecture. Écrit au plus une fois par minute. */
    synchronized void avancer(Titre t, long position, long duree) {
        int i = mode() ? -1 : place(vus, t.id);
        if (i < 0 || position <= 0) return;
        vus.get(i).position = position; vus.get(i).duree = duree; vus.get(i).vu = System.currentTimeMillis();
        if (System.currentTimeMillis() - ecrit > 55_000) ecrire();
    }

    /** Ajoute du temps regardé à la soirée en cours. Écrit au plus une fois par minute. */
    synchronized void regarde(Titre t, long ms) {
        if (mode() || jamais.contains(t.id)) return;
        semaine.ajouter(Semaine.soir(java.time.LocalDateTime.now()), t.id, t.titre(), t.plat, ms);
        if (System.currentTimeMillis() - ecrit > 55_000) ecrire();
    }

    // ---- Tes corrections, qui passent avant ce que l'accueil détecte

    private static String parNom(String plat, String nom) { return plat + "=" + Affiches.normal(nom); }

    /** Le titre détecté, remplacé par ta correction s'il y en a une. */
    synchronized Titre corrige(Titre t) {
        Titre c = corriges.get(t.plat + ":" + t.id);
        if (c == null && !Series.inconnue(t)) c = corriges.get(parNom(t.plat, t.nom));
        return c == null ? t : Titre.de(c.json());
    }

    /** L'épisode à montrer : ta correction, sinon auto. */
    synchronized String numero(Titre t, String brut, String auto) {
        String k = t.plat + ":" + t.id, s = numeros.get(k + "|" + brut);
        if (s != null) return s;
        Series.Episode e = Series.Episode.de(brut);
        s = e.numero == 0 ? null : numeros.get(k + "#" + e.saison);
        if (s == null) return auto;
        String[] r = s.split(",");
        int n = e.numero + Integer.parseInt(r[1]);
        return n < 1 ? auto : new Series.Episode(Integer.parseInt(r[0]), n, e.titre).toString();
    }

    /** Retient cet épisode. Si le numéro change, les suivants de la même saison sont décalés d'autant. */
    synchronized void corrigerEpisode(Titre t, Series.Episode bon) {
        int i = place(vus, t.id);
        if (i < 0) return;
        Titre x = vus.get(i);
        String k = x.plat + ":" + x.id, brut = x.brut.isEmpty() ? x.episode : x.brut;
        Series.Episode avant = Series.Episode.de(brut), vu = Series.Episode.de(x.episode);
        if (!brut.isEmpty()) numeros.put(k + "|" + brut, bon.toString());
        if (avant.numero > 0 && bon.numero > 0 && !bon.memeNumero(vu)) numeros.put(k + "#" + avant.saison, bon.saison + "," + (bon.numero - avant.numero));
        while (numeros.size() > CORRECTIONS) numeros.remove(numeros.keySet().iterator().next());
        x.episode = bon.toString();
        ecrire();
    }

    synchronized boolean corrigee(Titre t) {
        for (Titre c : corriges.values()) if (c.id.equals(t.id) && c.plat.equals(t.plat)) return true;
        for (String k : numeros.keySet()) if (deTitre(k, t)) return true;
        return false;
    }

    private static boolean deTitre(String cle, Titre t) { String k = t.plat + ":" + t.id; return cle.startsWith(k + "|") || cle.startsWith(k + "#"); }

    synchronized void oublierCorrections(Titre t) {
        corriges.values().removeIf(c -> c.id.equals(t.id) && c.plat.equals(t.plat));
        series.values().removeIf(c -> c.id.equals(t.id) && c.plat.equals(t.plat));
        numeros.keySet().removeIf(k -> deTitre(k, t));
        ecrire();
    }

    /** Vide l'historique et le temps regardé. « Ma liste », les titres exclus et tes corrections restent. */
    synchronized void viderHistorique() { vus.clear(); semaine.vider(); ecrire(); }

    /** Une correction faite à la main : elle vaut aussi quand la même chose sera détectée de nouveau. */
    synchronized void corriger(Titre ancien, Titre nom) {
        for (Map.Entry<String, Titre> e : corriges.entrySet()) if (e.getValue().id.equals(ancien.id) && e.getValue().plat.equals(ancien.plat)) e.setValue(nom);
        corriges.put(ancien.plat + ":" + ancien.id, nom);
        if (!Series.inconnue(ancien)) corriges.put(parNom(ancien.plat, ancien.nom), nom);
        // Revenir au nom d'origine n'est plus une correction.
        corriges.entrySet().removeIf(e -> e.getKey().equals(nom.plat + ":" + nom.id) && e.getValue().nom.equals(ancien.nom));
        while (corriges.size() > CORRECTIONS) corriges.remove(corriges.keySet().iterator().next());
        Map<String, String> suivis = new LinkedHashMap<>();
        for (Iterator<Map.Entry<String, String>> i = numeros.entrySet().iterator(); i.hasNext();) {
            Map.Entry<String, String> e = i.next();
            if (deTitre(e.getKey(), ancien)) { suivis.put(nom.plat + ":" + nom.id + e.getKey().substring((ancien.plat + ":" + ancien.id).length()), e.getValue()); i.remove(); }
        }
        numeros.putAll(suivis);
        nommer(ancien, nom);
    }

    /** Retire de « Reprendre » une entrée remplacée par une autre. */
    synchronized void oublier(String id, String remplacant) {
        int i = id.equals(remplacant) ? -1 : place(vus, id);
        if (i < 0) return;
        Titre a = vus.remove(i);
        int j = place(vus, remplacant);
        if (j >= 0) semaine.renommer(id, a.plat, remplacant, vus.get(j).titre());
        ecrire();
    }

    File dossier() { return fichier.getBaseFile().getParentFile(); }

    /** La série reconnue à son image, ou une série sans nom si tu ne l'as pas encore dite. */
    synchronized Titre serie(Plat p, String empreinte) {
        for (Map.Entry<String, Titre> e : series.entrySet())
            if (e.getKey().startsWith(p.cle + ":") && Series.proches(e.getKey().substring(p.cle.length() + 1), empreinte)) return Titre.de(e.getValue().json());
        for (List<Titre> l : Arrays.asList(vus, liste)) for (Titre t : l)
            if (t.plat.equals(p.cle) && Series.inconnue(t) && Series.proches(Series.empreinteDe(t.id), empreinte)) return Titre.de(t.json());
        return Series.nouvelle(p, empreinte);
    }

    /** Donne son nom à une série, ou le corrige. Ce qui était noté sous l'ancien nom suit. */
    synchronized void nommer(Titre ancien, Titre nom) {
        if (Series.inconnue(ancien)) series.put(ancien.plat + ":" + Series.empreinteDe(ancien.id), nom);
        for (Map.Entry<String, Titre> e : series.entrySet()) if (e.getValue().id.equals(ancien.id) && e.getValue().plat.equals(ancien.plat)) e.setValue(nom);
        semaine.renommer(ancien.id, ancien.plat, nom.id, nom.titre());
        for (List<Titre> l : Arrays.asList(vus, liste)) {
            int i = place(l, ancien.id);
            if (i < 0) continue;
            Titre n = Titre.de(nom.json());
            n.episode = l.get(i).episode; n.vu = l.get(i).vu; n.brut = l.get(i).brut; n.position = l.get(i).position; n.duree = l.get(i).duree;
            l.set(i, n);
            for (int k = l.size() - 1; k >= 0; k--) if (k != i && l.get(k).id.equals(n.id)) { l.remove(k); if (k < i) i--; }
        }
        ecrire();
    }

    synchronized boolean exclu(String id) { return jamais.contains(id); }

    synchronized boolean dansListe(String id) { return place(liste, id) >= 0; }

    synchronized void basculerListe(Titre t) {
        int i = place(liste, t.id);
        if (i >= 0) liste.remove(i); else liste.add(0, Titre.de(t.json()));
        ecrire();
    }

    synchronized void retirer(Titre t, boolean pourToujours) {
        int i = place(vus, t.id);
        if (i >= 0) vus.remove(i);
        semaine.retirer(t.id, t.plat);
        if (pourToujours) jamais.add(t.id);
        ecrire();
    }

    synchronized void toutEffacer() {
        vus.clear(); semaine.vider(); liste.clear(); jamais.clear(); series.clear(); corriges.clear(); numeros.clear(); Series.menage(dossier(), new ArrayList<>()); dernierLancement = 0; illisible = false;
        fichier.delete();
        new File(fichier.getBaseFile().getPath() + ".perdu").delete();
    }

    /** L'heure de début de nuit choisie, commune au filtre, à l'horloge et à la proposition d'arrêter. */
    int heureNuit() { return reglages.getInt("nuit", 23); }

    /** Vrai de l'heure choisie (minuit compris) jusqu'à 7 h. */
    boolean nuit() {
        int x = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), d = heureNuit();
        return x < 7 || d > 0 && x >= d;
    }

    /** Sans heure choisie, la proposition d'arrêter garde son horaire d'origine, 22 h 30. */
    boolean tard() {
        Calendar c = Calendar.getInstance();
        int m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        int debut = !reglages.contains("nuit") ? 22 * 60 + 30 : heureNuit() == 0 ? 24 * 60 : heureNuit() * 60;
        return m >= debut || m < 5 * 60;
    }
}
