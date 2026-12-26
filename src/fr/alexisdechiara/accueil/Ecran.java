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

    private static final Pattern FICHE = Pattern.compile("(?:Saison|Season)\\s+\\d+,\\s*[eé]pisode\\s+\\d+,\\s*(.+)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);
    private static final Pattern REGARDER = Pattern.compile("(?:Regarder|Watch|Play)\\s+(.+?)(?:,\\s*(?:il reste\\s.*|\\d+\\s.*(?:remaining|left)))?", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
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
    /** Netflix : la dernière série vue avant le lecteur et l'épisode que sa fiche propose, puis l'image à laquelle ce nom a été donné. */
    private static String annonce = "", propose = "", donnee = "";
    /** Quand le lecteur de Netflix s'est ouvert, 0 s'il est fermé. */
    private static long ouvert;
    private final Handler h = new Handler(Looper.getMainLooper());
    /** Le paquet dont le lecteur vidéo est ouvert, sinon vide. */
    private String lecteur = "";
    /** Vrai si ce lecteur a été vu en mode privé : il ne sera pas lu après. */
    private boolean discret;
    private final Runnable fiche = () -> { if (!lecteur.equals(NETFLIX) && !cachee(NETFLIX)) fiche(getRootInActiveWindow()); };
    private final Runnable lire = () -> lire(getRootInActiveWindow());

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

    private static void annoncer(String serie, String episode) { annonce = serie; propose = episode; donnee = ""; }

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
            if (paquet.equals(NETFLIX)) {
                if (oui && ouvert == 0) { ouvert = SystemClock.elapsedRealtime(); h.postDelayed(Suivi::maintenant, CHARGEMENT + 1000); }
                if (!oui && ouvert != 0) { ouvert = 0; annoncer("", ""); }
            }
        }
        if (paquet.equals(NETFLIX)) {
            if (cachee(paquet)) { annoncer("", ""); return; }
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

    /** « Regarder Ranma1/2, il reste 24 minutes » sur l'accueil de Netflix lance la lecture sans passer par la fiche. Sur la fiche, le même bouton nomme l'épisode. */
    private void toucher(AccessibilityEvent e) {
        CharSequence d = e.getContentDescription();
        AccessibilityNodeInfo n = d == null ? e.getSource() : null;
        if (n != null) d = n.getContentDescription();
        Matcher m = REGARDER.matcher(d == null ? "" : d.toString().trim());
        if (m.matches() && !Affiches.meme(m.group(1), propose)) annoncer(m.group(1), "");
    }

    /** La fiche se reconnaît à « Saison 3, épisode 28, … ». Le nom est au-dessus : le plus grand des textes que Netflix décrit mot pour mot. */
    private static void fiche(AccessibilityNodeInfo r) {
        if (r == null || !NETFLIX.contentEquals(String.valueOf(r.getPackageName()))) return;
        List<AccessibilityNodeInfo> l = new ArrayList<>();
        textes(r, l);
        String episode = "", serie = "";
        Rect a = new Rect(), b = new Rect();
        boolean accueil = false;
        for (AccessibilityNodeInfo n : l) {
            Matcher m = FICHE.matcher(description(n));
            if (m.matches() && episode.isEmpty()) { episode = m.group(1); n.getBoundsInScreen(a); }
            accueil |= REGARDER.matcher(description(n)).matches();
        }
        if (episode.isEmpty()) { if (accueil && !propose.isEmpty()) annoncer("", ""); return; }
        int taille = 0;
        for (AccessibilityNodeInfo n : l) {
            n.getBoundsInScreen(b);
            if (b.bottom > a.top || texte(n).isEmpty() || !texte(n).equals(description(n)) || b.height() <= taille) continue;
            taille = b.height(); serie = texte(n);
        }
        if (!serie.equals(annonce) || !episode.equals(propose)) annoncer(serie, serie.isEmpty() ? "" : episode);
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

    @Override public boolean onUnbind(Intent i) { h.removeCallbacksAndMessages(null); oublier(); annoncer("", ""); ouvert = 0; return super.onUnbind(i); }
    @Override public void onInterrupt() { }
}
