package fr.alexisdechiara.accueil;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Certaines plateformes ne transmettent pas le nom de la série : il est lu dans leur lecteur vidéo, quand elles l'affichent.
 * Le lecteur de Netflix ne le montre jamais : il est lu juste avant, sur la fiche de la série ou le bouton « Regarder … ».
 * Android ne laisse voir que les applis de res/xml/ecran.xml. Rien n'est lu en mode privé.
 * Seuls le nom de la série et l'épisode sont retenus, en mémoire : c'est Suivi qui décide de les noter.
 */
public final class Ecran extends AccessibilityService {
    /** Les plateformes lues, à garder d'accord avec res/xml/ecran.xml. */
    static final List<String> PLATEFORMES = Arrays.asList("netflix", "crunchyroll", "prime");
    private static final String NETFLIX = "com.netflix.mediaclient";
    /** Le temps laissé au lecteur pour finir de s'afficher. Pendant une vidéo, il limite aussi le nombre de lectures. */
    private static final int DELAI = 700;
    private static final Pattern EPISODE = Pattern.compile("S\\.?\\s*(\\d+)\\s*:?\\s*[EÉ]p?\\.?\\s*(\\d+)\\b\\s*(.*)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);

    private static final Pattern REGARDER = Pattern.compile("(?:Regarder|Watch|Play)\\s+(.+?)(,\\s*(?:il reste\\s.*|\\d+\\s.*(?:remaining|left)))?", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    /** Le temps laissé à Netflix pour transmettre la nouvelle lecture à la place de la précédente. */
    private static final long CHARGEMENT = 3000;

    static final class Lu {
        final String plat, serie, episode;
        Lu(String plat, String serie, String episode) { this.plat = plat; this.serie = serie; this.episode = episode; }
        @Override public boolean equals(Object o) { return o instanceof Lu && plat.equals(((Lu) o).plat) && serie.equals(((Lu) o).serie) && episode.equals(((Lu) o).episode); }
        @Override public int hashCode() { return (plat + serie + episode).hashCode(); }
    }

    /** Sur le fil principal seulement. */
    private static Lu lu;
    /** Netflix : la dernière série vue avant le lecteur, le titre annoncé par sa dernière fenêtre, puis l'image à laquelle ce nom a été donné. */
    private static String annonce = "", fenetre = "", donnee = "";
    /** Vrai si le nom vient d'une fiche, faux s'il vient d'un bouton de l'accueil de Netflix. */
    private static boolean deFiche;
    /** Vrai si le nom vient de la tuile touchée sur l'accueil du launcher. */
    private static boolean deTuile;
    /** Le film ouvert depuis le launcher, et quand : son lecteur doit suivre de près. */
    private static Titre lance;
    private static long lanceA;
    private static final long LANCEMENT = 30_000;
    /** Quand le lecteur de Netflix s'est ouvert, 0 s'il est fermé. */
    private static long ouvert;
    private final Handler h = new Handler(Looper.getMainLooper());
    /** Le paquet dont le lecteur vidéo est ouvert, sinon vide. */
    private String lecteur = "";
    /** Vrai si ce lecteur a été vu en mode privé : il ne sera pas lu après. */
    private boolean discret;
    private final Runnable fiche = () -> { if (!lecteur.equals(NETFLIX) && !cachee(NETFLIX)) fiche(getRootInActiveWindow()); };
    private final Runnable lire = () -> lire(getRootInActiveWindow());

    private static Ecran ici;
    @Override protected void onServiceConnected() { ici = this; }
    /** Se retire des services d'accessibilité, sans passer par les réglages d'Android. */
    static boolean couper() { if (ici == null) return false; ici.disableSelf(); return true; }

    static boolean actif(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName n = new ComponentName(c, Ecran.class);
        for (String x : s.split(":")) if (n.equals(ComponentName.unflattenFromString(x))) return true;
        return false;
    }

    /** Ce qui a été lu pour cette lecture, ou null. Un titre transmis par l'appli doit être celui de l'épisode lu : sinon elle est passée au suivant. */
    static Lu pour(Plat p, String titre) {
        if (lu == null || !lu.plat.equals(p.cle)) return null;
        return titre.isEmpty() || Suivi.normal(lu.episode).endsWith(Suivi.normal(titre)) ? lu : null;
    }

    static void oublier() { lu = null; }

    /** Le nom de la série de cette lecture Netflix, ou vide. Il ne vaut que pour la première image vue : l'enchaînement peut passer à une autre série. */
    static String serie(String id) {
        if (ouvert == 0 || annonce.isEmpty() || SystemClock.elapsedRealtime() - ouvert < CHARGEMENT || !donnee.isEmpty() && !donnee.equals(id)) return "";
        donnee = id;
        return annonce;
    }

    private static void annoncer(String serie, boolean fiche) { annonce = serie; deFiche = fiche; deTuile = false; donnee = ""; }

    /** Une tuile du launcher vient d'ouvrir ce titre : son nom est déjà connu, l'écran n'a pas besoin de le dire. Null si l'appli s'ouvre sans titre. */
    static void lancer(Titre t) {
        boolean sur = t != null && !Series.inconnue(t);
        lance = sur && !t.serie ? t : null; lanceA = SystemClock.elapsedRealtime();
        if (!sur || !t.serie || !t.plat.equals("netflix")) return;
        ouvert = 0;
        annoncer(t.titre(), true);
        deTuile = true;
    }

    /** Un film dont la plateforme ne transmet rien, comme sur Prime Video : son lecteur s'ouvre juste après la tuile. */
    private void film(String paquet) {
        Plat p = Plat.duPaquet(paquet);
        Titre t = lance;
        lance = null;
        if (t == null || p == null || !p.cle.equals(t.plat) || SystemClock.elapsedRealtime() - lanceA > LANCEMENT || cachee(paquet)) return;
        lu = new Lu(p.cle, "", t.titre());
        Suivi.maintenant();
    }

    /** Netflix brouille le nom de ses activités (« o.mRK ») : Android dit alors si c'en est une. */
    private boolean activite(String paquet, String classe) {
        if (classe.endsWith("Activity")) return true;
        try { getPackageManager().getActivityInfo(new ComponentName(paquet, classe), 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private static boolean estLecteur(String activite) { return activite.endsWith(".WatchScreenActivity") || activite.endsWith(".PlayerActivity"); }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        String paquet = String.valueOf(e.getPackageName()), classe = String.valueOf(e.getClassName());
        // Les autres fenêtres (menus, dialogues) ne disent pas que le lecteur est fermé.
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && activite(paquet, classe)) {
            boolean oui = estLecteur(classe);
            if (!oui || !paquet.equals(lecteur)) { discret = false; oublier(); }
            lecteur = oui ? paquet : "";
            if (oui && !paquet.equals(NETFLIX)) film(paquet);
            if (paquet.equals(NETFLIX)) {
                fenetre = e.getText().isEmpty() ? "" : String.valueOf(e.getText().get(0)).trim();
                if (oui && ouvert == 0) { ouvert = SystemClock.elapsedRealtime(); h.postDelayed(Suivi::maintenant, CHARGEMENT + 1000); }
                if (!oui && ouvert != 0) { ouvert = 0; annoncer("", false); }
            }
        }
        if (paquet.equals(NETFLIX)) {
            if (cachee(paquet)) { annoncer("", false); return; }
            if (lecteur.equals(NETFLIX)) return;
            if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED) toucher(e);
            if (!h.hasCallbacks(fiche)) h.postDelayed(fiche, DELAI);
            return;
        }
        if (!paquet.equals(lecteur)) return;
        if (Prive.de(this).mode()) { discret = true; oublier(); }
        if (!discret && !h.hasCallbacks(lire)) h.postDelayed(lire, DELAI);
    }

    private void lire(AccessibilityNodeInfo r) {
        Plat p = Plat.duPaquet(lecteur);
        if (p == null || discret || cachee(lecteur)) return;
        if (r == null || !lecteur.contentEquals(String.valueOf(r.getPackageName()))) return;
        Lu n = p.cle.equals("crunchyroll") ? crunchyroll(r) : p.cle.equals("prime") ? prime(r) : null;
        if (n == null || n.equals(lu)) return;
        lu = n;
        Suivi.maintenant();
    }

    private boolean cachee(String paquet) {
        Prive prive = Prive.de(this);
        return prive.mode() || prive.reglages().getStringSet("discretes", Collections.emptySet()).contains(paquet);
    }

    /** « Regarder Ranma1/2, il reste 24 minutes » sur l'accueil de Netflix lance la lecture sans passer par la fiche. Une fiche nomme plutôt l'épisode, sans le temps restant. */
    private void toucher(AccessibilityEvent e) {
        CharSequence d = e.getContentDescription();
        AccessibilityNodeInfo n = d == null ? e.getSource() : null;
        if (n != null) d = n.getContentDescription();
        Matcher m = REGARDER.matcher(d == null ? "" : d.toString().trim());
        if (m.matches() && (!deFiche || m.group(2) != null)) annoncer(m.group(1), false);
    }

    /** Une fiche annonce son titre à l'ouverture et le répète dans l'en-tête de la page, en texte et en description. Les onglets (« Accueil », « Rechercher ») ont aussi un en-tête, mais sans description et avec le même mot dans la barre du bas. */
    private static void fiche(AccessibilityNodeInfo r) {
        if (r == null || !NETFLIX.contentEquals(String.valueOf(r.getPackageName()))) return;
        List<AccessibilityNodeInfo> l = new ArrayList<>();
        textes(r, l);
        boolean accueil = false;
        for (AccessibilityNodeInfo n : l) {
            if (n.isHeading() && !texte(n).isEmpty() && texte(n).equals(description(n)) && Affiches.meme(texte(n), fenetre) && !onglet(l, texte(n))) {
                if (!deFiche || !texte(n).equals(annonce)) annoncer(texte(n), true);
                return;
            }
            // Ouverte par une tuile, une fiche ne s'annonce pas toujours, et son bouton peut aussi dire « Regarder ».
            Matcher m = REGARDER.matcher(description(n));
            accueil |= m.matches() && (!deTuile || m.group(2) != null);
        }
        // Revenu à l'accueil de Netflix : la dernière fiche ne dit plus rien de ce qui sera lancé.
        if (accueil && deFiche) annoncer("", false);
    }

    /** Vrai si l'onglet choisi porte ce nom. */
    private static boolean onglet(List<AccessibilityNodeInfo> l, String nom) {
        for (AccessibilityNodeInfo n : l) {
            AccessibilityNodeInfo p = texte(n).equals(nom) || description(n).equals(nom) ? n.getParent() : null;
            if (p != null && p.isSelected()) return true;
        }
        return false;
    }

    /** En plein écran « title » est la série, mais à côté de la page de l'épisode c'est l'épisode suivant : « show_title » passe donc d'abord. */
    static Lu crunchyroll(AccessibilityNodeInfo r) {
        String s = parId(r, "show_title"), e = parId(r, "asset_title");
        if (s.isEmpty() && e.isEmpty()) { s = parId(r, "title"); e = parId(r, "subtitle"); }
        return s.isEmpty() || e.isEmpty() ? null : new Lu("crunchyroll", s, e);
    }

    private static String parId(AccessibilityNodeInfo r, String id) {
        for (AccessibilityNodeInfo n : r.findAccessibilityNodeInfosByViewId("com.crunchyroll.crunchyroid:id/" + id)) if (n.isVisibleToUser() && !texte(n).isEmpty()) return texte(n);
        return "";
    }

    /** Prime Video ne nomme pas ses textes : la série est celui qui est posé juste au-dessus de « S. 3 Ép. 1 … ». */
    static Lu prime(AccessibilityNodeInfo r) {
        List<AccessibilityNodeInfo> l = new ArrayList<>();
        textes(r, l);
        for (AccessibilityNodeInfo e : l) {
            Matcher m = EPISODE.matcher(texte(e));
            if (!m.matches()) continue;
            Rect a = new Rect(), b = new Rect();
            e.getBoundsInScreen(a);
            String serie = "";
            int ecart = Integer.MAX_VALUE;
            for (AccessibilityNodeInfo n : l) {
                n.getBoundsInScreen(b);
                int x = a.centerY() - b.centerY();
                if (n == e || texte(n).isEmpty() || x <= 0 || x >= ecart || b.right <= a.left || b.left >= a.right) continue;
                ecart = x; serie = texte(n);
            }
            if (!serie.isEmpty()) return new Lu("prime", serie, "S" + m.group(1) + " : E" + m.group(2) + (m.group(3).isEmpty() ? "" : " - " + m.group(3)));
        }
        return null;
    }

    private static void textes(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> l) {
        if (n == null || !n.isVisibleToUser()) return;
        if (!texte(n).isEmpty() || !description(n).isEmpty()) l.add(n);
        for (int i = 0; i < n.getChildCount(); i++) textes(n.getChild(i), l);
    }

    private static String texte(AccessibilityNodeInfo n) { return n.getText() == null ? "" : n.getText().toString().trim(); }

    private static String description(AccessibilityNodeInfo n) { return n.getContentDescription() == null ? "" : n.getContentDescription().toString().trim(); }

    @Override public boolean onUnbind(Intent i) { ici = null; h.removeCallbacksAndMessages(null); oublier(); annoncer("", false); ouvert = 0; return super.onUnbind(i); }
    @Override public void onInterrupt() { }
}
