package fr.coworkia.api.zones.domain;

/** Résumé de l'état d'une salle sur le plan (cf. maquette : ✓ Libre, ◐ Partiel, ✕ Complet). */
public enum EtatZone {
    LIBRE,
    PARTIEL,
    COMPLET;

    public static EtatZone selon(int postesLibres, int postesReservables) {
        if (postesLibres == 0) {
            return COMPLET;
        }
        return postesLibres == postesReservables ? LIBRE : PARTIEL;
    }
}
