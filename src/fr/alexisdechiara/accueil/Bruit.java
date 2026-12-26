package fr.alexisdechiara.accueil;

/** Une voie de son d'ambiance, calculée à la volée : aucun fichier audio ni connexion. Sans dépendance à Android. */
final class Bruit {
    static final int HZ = 44100;
    static final String[] NOMS = {"Pluie", "Vagues", "Vent", "Feu de bois", "Bruit brun", "Bruit rose", "Bruit blanc", "Ventilateur"};
    private int graine;
    private final double decalage;
    private long n;
    private double b0, b1, b2, b3, b4, b5, b6, brun, grave, grave2, bande, bas, coup, coupF, hum;
    private final Coupe coupe1 = new Coupe(), coupe2 = new Coupe();
    private double frequence;

    Bruit(int graine, double decalage) { this.graine = graine * 7919 + 17; this.decalage = decalage; }

    private double blanc() { graine ^= graine << 13; graine ^= graine >>> 17; graine ^= graine << 5; return graine / 2147483648.0; }

    /** Filtre de Paul Kellet : autant d'énergie dans chaque octave. */
    private double rose() {
        double w = blanc();
        b0 = .99886 * b0 + w * .0555179; b1 = .99332 * b1 + w * .0750759; b2 = .96900 * b2 + w * .1538520;
        b3 = .86650 * b3 + w * .3104856; b4 = .55000 * b4 + w * .5329522; b5 = -.7616 * b5 - w * .0168980;
        double r = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * .5362;
        b6 = w * .115926;
        return r * .11;
    }

    private double brun() { brun = (brun + .02 * blanc()) / 1.02; return brun * 3.5; }

    /** De brefs éclats de bruit au hasard : gouttes ou braises. */
    private double eclats(double chance, double chute, double force) {
        if (blanc() * .5 + .5 < chance) coup = .3 + .7 * Math.abs(blanc());
        coup *= chute;
        coupF += .35 * (blanc() - coupF);
        return coup * coupF * force;
    }

    private double son(int i) {
        double t = n++ / (double) HZ + decalage;
        switch (i) {
            case 0: { double r = rose(); grave += .06 * (r - grave); return (r - .75 * grave) * .95 + eclats(.0011, .9965, .5); }
            case 1: {
                double v = Math.pow(.5 - .5 * Math.cos(2 * Math.PI * t / 9.5), 2) * (.75 + .25 * Math.sin(2 * Math.PI * t / 41));
                grave += (.03 + .30 * v) * (blanc() - grave);
                return grave * (.12 + .75 * v) + brun() * .22;
            }
            case 2: {
                double f = 330 + 170 * Math.sin(2 * Math.PI * t / 13) + 110 * Math.sin(2 * Math.PI * t / 5.3 + 1), g = 2 * Math.sin(Math.PI * f / HZ);
                double h = rose() - bas - .45 * bande;
                bande += g * h; bas += g * bande;
                return bande * (1.5 + .7 * Math.sin(2 * Math.PI * t / 17)) + brun() * .15;
            }
            case 3: return brun() * .45 + eclats(.00016, .9992, .55) * (.6 + .4 * Math.abs(blanc())) + rose() * .05;
            case 4: return brun() * .8;
            case 5: return rose() * 1.1;
            case 6: return blanc() * .28;
            default: hum += 2 * Math.PI * 98 / HZ; grave += .05 * (blanc() - grave); grave2 += .05 * (grave - grave2); return grave2 * 1.5 + brun() * .35 + .02 * Math.sin(hum) + rose() * .12;
        }
    }

    /** Un échantillon ; si hertz n'est pas nul, une octave autour de cette fréquence est retirée. */
    double suivant(int i, double hertz) {
        double s = son(i);
        if (hertz > 0) {
            if (hertz != frequence) { frequence = hertz; coupe1.regler(hertz); coupe2.regler(hertz); }
            s = coupe2.passer(coupe1.passer(s));
        }
        return Math.tanh(s);
    }

    /** Coupe-bande classique du second ordre. */
    private static final class Coupe {
        private double a1, a2, k, x1, x2, y1, y2, c;
        void regler(double f) {
            double w = 2 * Math.PI * f / HZ, al = Math.sin(w) / (2 * 1.2), a0 = 1 + al;
            c = -2 * Math.cos(w) / a0; k = 1 / a0; a1 = c; a2 = (1 - al) / a0;
        }
        double passer(double x) {
            double y = k * x + c * x1 + k * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }
    }
}
