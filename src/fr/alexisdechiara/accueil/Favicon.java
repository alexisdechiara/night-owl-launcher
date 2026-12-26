package fr.alexisdechiara.accueil;

/**
 * Prépare l'icône d'un site pour qu'elle supporte toutes les découpes (rond, arrondi, carré).
 * Un site fournit n'importe quoi : un dessin sans fond, une tuile aux coins déjà arrondis, un petit logo perdu dans du blanc.
 * Le fond est prolongé jusqu'aux bords et le logo ramené dans le cercle que toutes les découpes gardent.
 */
final class Favicon {
    private static final int BLANC = 0xFFFFFFFF, SOMBRE = 0xFF202124, SANS = 1;

    private Favicon() { }

    /** Image carrée de n pixels de côté, en ARGB. « large » : le bord sera rogné d'un sixième, comme une icône adaptative. */
    static int[] habiller(int[] source, int n, int sortie, boolean large) {
        int[] s = source.clone();
        int fond = 0; // 0 : transparent
        int[] b = {0, 0, n, n};
        for (int tour = 0; tour < 3; tour++) {
            int bord = bord(s, n, b);
            if (bord == SANS) { // le dessin va jusqu'aux bords
                if (tour == 0 && large) { int m = n / 6; b = new int[] {m, m, n - m, n - m}; }
                return composer(s, n, b, sortie, moyenne(s, n, b), 1);
            }
            fond = bord;
            int[] c = cadre(s, n, b, fond);
            if (c == null) return composer(s, n, b, sortie, fond == 0 ? BLANC : fond, 1);
            boolean[] dehors = dehors(s, n, c, fond);
            if (!tuile(s, n, c, dehors)) return logo(s, n, c, sortie, fond);
            // Une tuile posée sur un fond : ses coins prennent sa propre couleur, et elle devient l'icône entière.
            int k = moyenne(s, n, c);
            for (int y = c[1]; y < c[3]; y++) for (int x = c[0]; x < c[2]; x++) if (dehors[y * n + x]) s[y * n + x] = k;
            lisser(s, n, c, dehors, k);
            int e = Math.max(2, n / 72); // le bord flou de la tuile
            b = new int[] {c[0] + e, c[1] + e, c[2] - e, c[3] - e};
            if (!uni(s, n, b, k)) return composer(s, n, b, sortie, k, 1);
        }
        return composer(s, n, b, sortie, fond == 0 ? BLANC : fond, 1);
    }

    private static int[] logo(int[] s, int n, int[] c, int sortie, int fond) {
        int f = fond != 0 ? fond : clair(s, n, c) ? SOMBRE : BLANC;
        double w = c[2] - c[0], h = c[3] - c[1];
        // Le logo tient dans un cercle de 84 % du côté, sans dépasser 68 % en largeur ou en hauteur.
        double part = Math.min(.84 * Math.max(w, h) / Math.hypot(w, h), .68);
        return composer(s, n, c, sortie, f, part);
    }

    /** La couleur du tour si elle est unie, 0 si le tour est transparent, SANS sinon. */
    private static int bord(int[] s, int n, int[] b) {
        int vides = 0, total = 0, ref = 0, memes = 0;
        int[] coins = {s[b[1] * n + b[0]], s[b[1] * n + b[2] - 1], s[(b[3] - 1) * n + b[0]], s[(b[3] - 1) * n + b[2] - 1]};
        for (int c : coins) if (c >>> 24 > 250) { ref = c; break; }
        for (int i = 0; i < 2 * (b[2] - b[0]) + 2 * (b[3] - b[1]); i++) {
            int p = tour(s, n, b, i); total++;
            if (p >>> 24 < 24) vides++; else if (ref != 0 && proche(p, ref)) memes++;
        }
        boolean coinsVides = true, coinsUnis = ref != 0;
        for (int c : coins) { coinsVides &= c >>> 24 < 24; coinsUnis &= c >>> 24 > 250 && proche(c, ref); }
        if (coinsVides || vides > total * .9) return 0;
        return coinsUnis && memes > total * .7 ? ref | 0xFF000000 : SANS;
    }

    private static int tour(int[] s, int n, int[] b, int i) {
        int w = b[2] - b[0], h = b[3] - b[1];
        if (i < w) return s[b[1] * n + b[0] + i];
        if (i < 2 * w) return s[(b[3] - 1) * n + b[0] + i - w];
        if (i < 2 * w + h) return s[(b[1] + i - 2 * w) * n + b[0]];
        return s[(b[1] + i - 2 * w - h) * n + b[2] - 1];
    }

    private static boolean duFond(int p, int fond) { return fond == 0 ? p >>> 24 < 24 : p >>> 24 < 24 || proche(p, fond); }

    private static boolean proche(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) < 36;
    }

    private static int[] cadre(int[] s, int n, int[] b, int fond) {
        int x0 = n, y0 = n, x1 = -1, y1 = -1;
        for (int y = b[1]; y < b[3]; y++) for (int x = b[0]; x < b[2]; x++) if (!duFond(s[y * n + x], fond)) {
            x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
        }
        return x1 - x0 < 4 || y1 - y0 < 4 ? null : new int[] {x0, y0, x1 + 1, y1 + 1};
    }

    /** Ce que l'on atteint depuis le bord du cadre sans quitter le fond. */
    private static boolean[] dehors(int[] s, int n, int[] c, int fond) {
        boolean[] v = new boolean[s.length];
        int[] pile = new int[s.length]; int t = 0;
        for (int y = c[1]; y < c[3]; y++) for (int x = c[0]; x < c[2]; x++)
            if ((x == c[0] || y == c[1] || x == c[2] - 1 || y == c[3] - 1) && duFond(s[y * n + x], fond)) { v[y * n + x] = true; pile[t++] = y * n + x; }
        while (t > 0) {
            int i = pile[--t], x = i % n, y = i / n;
            int[] vx = {x - 1, x + 1, x, x}, vy = {y, y, y - 1, y + 1};
            for (int k = 0; k < 4; k++) if (vx[k] >= c[0] && vx[k] < c[2] && vy[k] >= c[1] && vy[k] < c[3]) {
                int j = vy[k] * n + vx[k];
                if (!v[j] && duFond(s[j], fond)) { v[j] = true; pile[t++] = j; }
            }
        }
        return v;
    }

    /** Un carré, un carré arrondi ou un disque plein : à peu près carré, seuls les coins manquent, et le tour est opaque sur une bonne épaisseur. */
    private static boolean tuile(int[] s, int n, int[] c, boolean[] dehors) {
        int w = c[2] - c[0], h = c[3] - c[1], vides = 0;
        if (Math.max(w, h) > Math.min(w, h) * 1.08) return false;
        for (int y = c[1]; y < c[3]; y++) for (int x = c[0]; x < c[2]; x++) if (dehors[y * n + x]) vides++;
        if (vides > w * h * .235) return false;
        int[] ref = new int[2]; int ecarts = 0, essais = 0;
        for (int a = 0; a < 48; a++) for (int e = 0; e < 2; e++) {
            double r = e == 0 ? .465 : .40, t = Math.PI * a / 24;
            int p = s[(int) (c[1] + h * (.5 + r * Math.sin(t))) * n + (int) (c[0] + w * (.5 + r * Math.cos(t)))];
            if (p >>> 24 < 200) return false;
            if (e == 0) ref[0] = p; else { essais++; if (!proche(p, ref[0])) ecarts++; }
        }
        return ecarts < essais * .35;
    }

    /** Les pixels à demi transparents ou mélangés à l'ancien fond, tout contre les coins remplis, suivent la couleur de la tuile. */
    private static void lisser(int[] s, int n, int[] c, boolean[] dehors, int k) {
        int e = Math.max(2, n / 96);
        for (int y = c[1]; y < c[3]; y++) for (int x = c[0]; x < c[2]; x++) if (!dehors[y * n + x]) {
            boolean pres = false;
            for (int j = -e; j <= e && !pres; j++) for (int i = -e; i <= e && !pres; i++) {
                int u = x + i, v = y + j;
                pres = u >= c[0] && u < c[2] && v >= c[1] && v < c[3] && dehors[v * n + u];
            }
            if (pres) s[y * n + x] = k;
        }
    }

    private static boolean uni(int[] s, int n, int[] c, int k) {
        int t = 2 * (c[2] - c[0]) + 2 * (c[3] - c[1]), oui = 0;
        for (int i = 0; i < t; i++) if (proche(tour(s, n, c, i), k)) oui++;
        return oui > t * .97;
    }

    /** La couleur du tour, un peu à l'intérieur pour éviter les coins et les bords flous. */
    private static int moyenne(int[] s, int n, int[] c) {
        long r = 0, v = 0, b = 0; int q = 0;
        for (int a = 0; a < 72; a++) {
            double t = Math.PI * a / 36;
            int p = s[(int) (c[1] + (c[3] - c[1]) * (.5 + .465 * Math.sin(t))) * n + (int) (c[0] + (c[2] - c[0]) * (.5 + .465 * Math.cos(t)))];
            if (p >>> 24 > 200) { r += p >> 16 & 255; v += p >> 8 & 255; b += p & 255; q++; }
        }
        return q == 0 ? BLANC : 0xFF000000 | (int) (r / q) << 16 | (int) (v / q) << 8 | (int) (b / q);
    }

    private static boolean clair(int[] s, int n, int[] c) {
        double l = 0, q = 0;
        for (int y = c[1]; y < c[3]; y++) for (int x = c[0]; x < c[2]; x++) {
            int p = s[y * n + x]; double a = p >>> 24;
            l += a * (.299 * (p >> 16 & 255) + .587 * (p >> 8 & 255) + .114 * (p & 255)); q += a;
        }
        return q > 0 && l / q > 190;
    }

    /** Le cadre c, centré sur le fond ; son plus grand côté occupe « part » de la sortie. */
    private static int[] composer(int[] s, int n, int[] c, int sortie, int fond, double part) {
        int[] r = new int[sortie * sortie];
        double w = c[2] - c[0], h = c[3] - c[1], e = Math.max(w, h) / (sortie * part), cx = c[0] + w / 2, cy = c[1] + h / 2;
        int f = Math.max(1, (int) Math.ceil(e * 2));
        for (int y = 0; y < sortie; y++) for (int x = 0; x < sortie; x++) {
            double ar = 0, vr = 0, br = 0, aa = 0;
            for (int j = 0; j < f; j++) for (int i = 0; i < f; i++) {
                double px = cx + (x + (i + .5) / f - sortie / 2.) * e - .5, py = cy + (y + (j + .5) / f - sortie / 2.) * e - .5;
                int x0 = (int) Math.floor(px), y0 = (int) Math.floor(py);
                for (int k = 0; k < 4; k++) {
                    int u = x0 + (k & 1), v = y0 + (k >> 1);
                    if (u < c[0] || v < c[1] || u >= c[2] || v >= c[3]) continue;
                    double g = ((k & 1) == 0 ? 1 - (px - x0) : px - x0) * ((k >> 1) == 0 ? 1 - (py - y0) : py - y0);
                    int p = s[v * n + u]; double a = g * (p >>> 24) / 255;
                    aa += a; ar += a * (p >> 16 & 255); vr += a * (p >> 8 & 255); br += a * (p & 255);
                }
            }
            double d = f * f, reste = 1 - aa / d;
            r[y * sortie + x] = 0xFF000000 | (int) Math.round(ar / d + reste * (fond >> 16 & 255)) << 16 | (int) Math.round(vr / d + reste * (fond >> 8 & 255)) << 8 | (int) Math.round(br / d + reste * (fond & 255));
        }
        return r;
    }
}
