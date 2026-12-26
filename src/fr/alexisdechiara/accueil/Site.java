package fr.alexisdechiara.accueil;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Process;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Un site installé depuis un navigateur (« Ajouter à l'écran d'accueil »), rangé avec les plateformes.
 * Sa clé remplace le nom de paquet partout dans l'accueil ; le navigateur garde le site, l'accueil ne garde que son nom et son icône.
 */
final class Site {
    private static final String TETE = "site_";

    private Site() { }

    static boolean est(String s) { return s.startsWith(TETE); }

    private static LauncherApps lanceur(Context c) { return c.getSystemService(LauncherApps.class); }
    private static File fichier(Context c, String cle) { return new File(new File(c.getFilesDir(), "sites"), cle + ".png"); }
    /** Le paquet du navigateur, l'identifiant du raccourci, puis son nom. */
    private static String[] fiche(SharedPreferences r, String cle) { return r.getString(cle, "\n\n").split("\n", 3); }

    static String nom(SharedPreferences r, String cle) { return fiche(r, cle)[2]; }

    static boolean present(Context c, String cle) {
        String s = fiche(Prive.de(c).reglages(), cle)[0];
        if (s.isEmpty()) return false;
        try { return c.getPackageManager().getApplicationInfo(s, 0).enabled; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    static Bitmap icone(Context c, String cle) { return BitmapFactory.decodeFile(fichier(c, cle).getPath()); }

    static boolean ouvrir(Context c, String cle) {
        String[] f = fiche(Prive.de(c).reglages(), cle);
        try { lanceur(c).startShortcut(f[0], f[1], null, null, Process.myUserHandle()); return true; }
        catch (android.content.ActivityNotFoundException | SecurityException | IllegalStateException e) { Log.w("Accueil", "site : " + e.getMessage()); return false; }
    }

    /** Accepte la demande du navigateur. Renvoie la clé du site, ou null si elle n'est plus valable. */
    static String ajouter(Context c, LauncherApps.PinItemRequest q, String nom, Bitmap icone) {
        ShortcutInfo i = q.getShortcutInfo();
        if (i == null || !q.isValid()) return null;
        String cle = TETE + Integer.toHexString((i.getPackage() + "\n" + i.getId()).hashCode());
        File f = fichier(c, cle);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { icone.compress(Bitmap.CompressFormat.PNG, 100, o); }
        catch (IOException e) { return null; }
        if (!q.accept()) { f.delete(); return null; }
        SharedPreferences r = Prive.de(c).reglages();
        r.edit().putString(cle, i.getPackage() + "\n" + i.getId() + "\n" + (nom.isEmpty() ? etiquette(i) : nom)).apply();
        return cle;
    }

    static Bitmap dessiner(Drawable d) {
        int n = 432, s = 288;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        boolean large = d instanceof AdaptiveIconDrawable;
        Drawable[] l = large ? new Drawable[] {((AdaptiveIconDrawable) d).getBackground(), ((AdaptiveIconDrawable) d).getForeground()} : new Drawable[] {d};
        for (Drawable x : l) if (x != null) { x.setBounds(0, 0, n, n); x.draw(k); }
        int[] p = new int[n * n];
        b.getPixels(p, 0, n, 0, 0, n, n);
        return Bitmap.createBitmap(Favicon.habiller(p, n, s, large), s, s, Bitmap.Config.ARGB_8888);
    }

    /** Les navigateurs donnent souvent le titre entier de la page : seul son début sert de nom. */
    static String etiquette(ShortcutInfo i) {
        CharSequence s = i.getShortLabel() != null ? i.getShortLabel() : i.getLongLabel();
        String t = s == null ? "" : s.toString().replace('\n', ' ').trim(), court = t.split("\\s+[-–—|·:]\\s+")[0].trim();
        return !court.isEmpty() ? court : t.isEmpty() ? "Web app" : t;
    }

    /** Oublie le site : le navigateur peut alors libérer son raccourci. */
    static void retirer(Context c, String cle) {
        SharedPreferences r = Prive.de(c).reglages();
        String[] f = fiche(r, cle);
        r.edit().remove(cle).remove("nom." + cle).remove("adresse." + cle).apply();
        fichier(c, cle).delete();
        Apparence.oublier(c, cle);
        List<String> l = new ArrayList<>();
        for (Object v : r.getAll().entrySet().stream().filter(e -> est(e.getKey())).map(java.util.Map.Entry::getValue).toArray()) {
            String[] x = v.toString().split("\n", 3);
            if (x[0].equals(f[0])) l.add(x[1]);
        }
        try { lanceur(c).pinShortcuts(f[0], l, Process.myUserHandle()); } catch (SecurityException | IllegalStateException e) { Log.w("Accueil", "site : " + e.getMessage()); }
    }
}
