package fr.alexisdechiara.accueil;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Un ami Discord : son nom, sa photo et son statut. Gardé en mémoire seulement, jamais écrit sur la tablette. */
final class Ami {
    /** Les valeurs de StatusType dans le SDK de Discord. */
    static final int EN_LIGNE = 0, INACTIF = 3, OCCUPE = 4, DIFFUSE = 6;
    /** Pas une valeur de Discord : la connexion est coupée, le dernier statut reçu n'est peut-être plus vrai. */
    static final int INCONNU = -1;

    final String id, nom, photo, pseudo;
    /** Ce qu'il regarde s'il utilise aussi Night Owl, sinon vide. Discord ne donne pas ses autres activités. */
    final String regarde;
    final int statut;

    Ami(String id, int statut, String photo, String pseudo, String regarde, String nom) { this.id = id; this.statut = statut; this.photo = photo; this.pseudo = pseudo; this.regarde = regarde; this.nom = nom; }

    static boolean connecte(int statut) { return statut == EN_LIGNE || statut == INACTIF || statut == OCCUPE || statut == DIFFUSE; }
    boolean connecte() { return connecte(statut); }

    static String mot(int statut) {
        switch (statut) {
            case EN_LIGNE: return Mots.de(R.string.en_ligne);
            case INACTIF: return Mots.de(R.string.inactif);
            case OCCUPE: return Mots.de(R.string.ne_pas_deranger);
            case DIFFUSE: return Mots.de(R.string.en_direct);
            case INCONNU: return Mots.de(R.string.statut_inconnu);
            default: return Mots.de(R.string.hors_ligne);
        }
    }

    private int rang() { return statut == DIFFUSE ? 0 : statut == EN_LIGNE ? 1 : statut == OCCUPE ? 2 : statut == INACTIF ? 3 : 4; }

    /** Une ligne par ami, écrite par jni/discord.cpp : identifiant, statut, adresse de la photo, pseudo, ce qu'il regarde et nom, séparés par des tabulations. */
    static List<Ami> lire(byte[] b) {
        List<Ami> l = new ArrayList<>();
        for (String s : new String(b, StandardCharsets.UTF_8).split("\n")) {
            String[] c = s.split("\t", 6);
            if (c.length == 6) l.add(new Ami(c[0], Integer.parseInt(c[1]), c[2], c[3], c[4], c[5]));
        }
        Collator ordre = Collator.getInstance(Mots.locale());
        l.sort((x, y) -> x.rang() != y.rang() ? x.rang() - y.rang() : ordre.compare(x.nom, y.nom));
        return l;
    }

    @Override public boolean equals(Object o) { return o instanceof Ami && id.equals(((Ami) o).id) && statut == ((Ami) o).statut && nom.equals(((Ami) o).nom) && photo.equals(((Ami) o).photo) && pseudo.equals(((Ami) o).pseudo) && regarde.equals(((Ami) o).regarde); }
    @Override public int hashCode() { return Objects.hash(id, statut, nom, photo, pseudo, regarde); }

    /** La photo ronde et son badge de statut. Sans ami connu, une silhouette. */
    static final class Portrait extends FrameLayout {
        private final ImageView photo;
        private final Badge badge;
        private final int marge;
        private String montree = "";

        /** taille en dp, bord : la couleur du fond, qui détache le badge de la photo. */
        Portrait(Context c, float taille, int bord) {
            super(c);
            marge = Ui.dp(c, taille * .23f);
            photo = new ImageView(c);
            photo.setBackgroundColor(Ui.SURFACE);
            Ui.arrondir(photo, taille / 2);
            addView(photo, Ui.fp(Ui.M, Ui.M, 0));
            badge = new Badge(c, bord);
            int b = Ui.dp(c, taille * .34f);
            addView(badge, Ui.fp(b, b, Gravity.BOTTOM | Gravity.END));
            montrer(null, INCONNU);
        }

        void montrer(Ami a, int statut) {
            String p = a == null ? null : a.photo;
            if (!Objects.equals(p, montree)) {
                montree = p;
                if (p == null) {
                    Img.charger(photo, "", false); // oublie une photo encore en route
                    photo.setPadding(marge, marge, marge, marge); photo.setColorFilter(Ui.ENCRE); photo.setImageResource(R.drawable.ic_ami);
                } else { photo.setPadding(0, 0, 0, 0); photo.clearColorFilter(); Img.photo(photo, p); }
            }
            badge.montrer(a == null ? INCONNU : statut);
        }
    }

    /** Les formes de Discord, pour reconnaître le statut sans la couleur : disque, lune, sens interdit, anneau. */
    private static final class Badge extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int bord;
        private int statut = INCONNU;

        Badge(Context c, int bord) { super(c); this.bord = bord; }

        void montrer(int s) { statut = s; setVisibility(s == INCONNU ? GONE : VISIBLE); invalidate(); }

        @Override protected void onDraw(Canvas k) {
            float m = getWidth() / 2f, r = m * .72f;
            p.setColor(bord); k.drawCircle(m, m, m, p);
            if (statut == INACTIF) {
                Path a = new Path(), b = new Path();
                a.addCircle(m, m, r, Path.Direction.CW); b.addCircle(m - r * .45f, m - r * .45f, r * .78f, Path.Direction.CW);
                a.op(b, Path.Op.DIFFERENCE);
                p.setColor(0xFFF0B232); k.drawPath(a, p);
                return;
            }
            p.setColor(statut == EN_LIGNE ? 0xFF23A55A : statut == OCCUPE ? 0xFFF23F43 : statut == DIFFUSE ? 0xFF9B59D0 : 0xFF9AA0AA);
            k.drawCircle(m, m, r, p);
            p.setColor(bord);
            if (statut == OCCUPE) k.drawRoundRect(m - r * .6f, m - r * .2f, m + r * .6f, m + r * .2f, r * .2f, r * .2f, p);
            else if (statut == DIFFUSE) { Path t = new Path(); t.moveTo(m - r * .3f, m - r * .5f); t.lineTo(m + r * .55f, m); t.lineTo(m - r * .3f, m + r * .5f); t.close(); k.drawPath(t, p); }
            else if (statut != EN_LIGNE) k.drawCircle(m, m, r * .5f, p);
        }
    }
}
