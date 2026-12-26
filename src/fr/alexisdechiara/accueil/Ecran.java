package fr.alexisdechiara.accueil;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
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
 * Android ne laisse voir que les applis de res/xml/ecran.xml. Rien n'est lu en mode privé, ni hors du lecteur.
 * Seuls le nom de la série et l'épisode sont retenus, en mémoire : c'est Suivi qui décide de les noter.
 */
public final class Ecran extends AccessibilityService {
    /** Les plateformes lues, à garder d'accord avec res/xml/ecran.xml. */
    static final List<String> PLATEFORMES = Arrays.asList("crunchyroll", "prime");
    /** Le temps laissé au lecteur pour finir de s'afficher. Pendant une vidéo, il limite aussi le nombre de lectures. */
    private static final int DELAI = 700;
    private static final Pattern EPISODE = Pattern.compile("S\\.?\\s*(\\d+)\\s*:?\\s*[EÉ]p?\\.?\\s*(\\d+)\\b\\s*(.*)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);

    static final class Lu {
        final String plat, serie, episode;
        Lu(String plat, String serie, String episode) { this.plat = plat; this.serie = serie; this.episode = episode; }
        @Override public boolean equals(Object o) { return o instanceof Lu && plat.equals(((Lu) o).plat) && serie.equals(((Lu) o).serie) && episode.equals(((Lu) o).episode); }
        @Override public int hashCode() { return (plat + serie + episode).hashCode(); }
    }

    /** Sur le fil principal seulement. */
    private static Lu lu;
    private final Handler h = new Handler(Looper.getMainLooper());
    /** Le paquet dont le lecteur vidéo est ouvert, sinon vide. */
    private String lecteur = "";
    /** Vrai si ce lecteur a été vu en mode privé : il ne sera pas lu après. */
    private boolean discret;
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

    private static boolean estLecteur(String activite) { return activite.endsWith(".WatchScreenActivity") || activite.endsWith(".PlayerActivity"); }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        String paquet = String.valueOf(e.getPackageName()), classe = String.valueOf(e.getClassName());
        // Les autres fenêtres (menus, dialogues) ne disent pas que le lecteur est fermé.
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && classe.endsWith("Activity")) {
            boolean oui = estLecteur(classe);
            if (!oui || !paquet.equals(lecteur)) { discret = false; oublier(); }
            lecteur = oui ? paquet : "";
        }
        if (!paquet.equals(lecteur)) return;
        if (Prive.de(this).mode()) { discret = true; oublier(); }
        if (!discret && !h.hasCallbacks(lire)) h.postDelayed(lire, DELAI);
    }

    private void lire(AccessibilityNodeInfo r) {
        Prive prive = Prive.de(this);
        Plat p = Plat.duPaquet(lecteur);
        if (p == null || discret || prive.mode() || prive.reglages().getStringSet("discretes", Collections.emptySet()).contains(lecteur)) return;
        if (r == null || !lecteur.contentEquals(String.valueOf(r.getPackageName()))) return;
        Lu n = p.cle.equals("crunchyroll") ? crunchyroll(r) : p.cle.equals("prime") ? prime(r) : null;
        if (n == null || n.equals(lu)) return;
        lu = n;
        Suivi.maintenant();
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
                if (n == e || x <= 0 || x >= ecart || b.right <= a.left || b.left >= a.right) continue;
                ecart = x; serie = texte(n);
            }
            if (!serie.isEmpty()) return new Lu("prime", serie, "S" + m.group(1) + " : E" + m.group(2) + (m.group(3).isEmpty() ? "" : " - " + m.group(3)));
        }
        return null;
    }

    private static void textes(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> l) {
        if (n == null || !n.isVisibleToUser()) return;
        if (!texte(n).isEmpty()) l.add(n);
        for (int i = 0; i < n.getChildCount(); i++) textes(n.getChild(i), l);
    }

    private static String texte(AccessibilityNodeInfo n) { return n.getText() == null ? "" : n.getText().toString().trim(); }

    @Override public boolean onUnbind(Intent i) { h.removeCallbacks(lire); oublier(); return super.onUnbind(i); }
    @Override public void onInterrupt() { }
}
