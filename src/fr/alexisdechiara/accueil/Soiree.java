package fr.alexisdechiara.accueil;

/** Ce qui tient avant la pause du minuteur : la fin de l'épisode ou du film commencé, puis des épisodes entiers. Tout est en millisecondes. */
final class Soiree {
    /** Moins d'une minute à voir : c'est le générique, l'épisode est fini. */
    private static final long GENERIQUE = 60_000;
    /** Ce qui reste du titre commencé. 0 s'il est fini. */
    final long reste;
    /** Ce qui manque pour le finir. 0 si tout tient. */
    final long manque;
    /** Épisodes entiers possibles ensuite. On suppose qu'ils durent autant que celui-ci. */
    final int episodes;
    /** Temps libre après ce qui tient. */
    final long libre;

    Soiree(long restant, long position, long duree, boolean serie) {
        long r = Math.max(0, duree - position);
        reste = r < GENERIQUE ? 0 : r;
        manque = Math.max(0, reste - restant);
        long apres = Math.max(0, restant - reste);
        episodes = serie && duree >= GENERIQUE ? (int) (apres / duree) : 0;
        libre = apres - episodes * duree;
    }
}
