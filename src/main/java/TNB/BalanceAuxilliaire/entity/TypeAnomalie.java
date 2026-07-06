package TNB.BalanceAuxilliaire.entity;

/**
 * Types d'anomalies detectees, conformes a la section 2.6 du cahier
 * des charges et aux cas reels constates dans le fichier source :
 * - ARRONDI_FLOTTANT : ex. CM000594 (BERRIN), solde 524141.000000002
 * - SOLDE_NEGATIF     : ex. ADMIS, mouvement credit -12 994 sur 40590001
 * - INVERSION_SOLDE   : nature du solde net change entre ouverture et cloture
 * - SANS_MOUVEMENT    : mouvements nuls sur toute la periode
 */
public enum TypeAnomalie {
    ARRONDI_FLOTTANT,
    SOLDE_NEGATIF,
    INVERSION_SOLDE,
    SANS_MOUVEMENT
}