package TNB.BalanceAuxilliaire.DTO;

import TNB.BalanceAuxilliaire.entity.LigneBalance;

import java.math.BigDecimal;

public record LigneBalanceDTO(
        // 10 colonnes d'affichage
        String matricule,
        String libelleTiers,
        String libelleCollectif,
        String compteCollectif,
        BigDecimal soldeOuvertureDebit,
        BigDecimal soldeOuvertureCredit,
        BigDecimal mouvementDebit,
        BigDecimal mouvementCredit,
        BigDecimal soldeFinalDebit,
        BigDecimal soldeFinalCredit,
        // Métadonnées
        boolean estTotalAgrege
) {
    public static LigneBalanceDTO fromEntity(LigneBalance lb) {
        boolean estTotal = lb.getCollectif() == null;
        return new LigneBalanceDTO(
                lb.getTiers().getMatricule(),
                lb.getTiers().getLibelle(),
                estTotal ? null : lb.getCollectif().getLibelle(),
                estTotal ? null : lb.getCollectif().getCompte(),
                lb.getSoldeOuvertureDebit(),
                lb.getSoldeOuvertureCredit(),
                lb.getMouvementDebit(),
                lb.getMouvementCredit(),
                lb.getSoldeFinalDebit(),
                lb.getSoldeFinalCredit(),
                false // estTotalAgrege : toujours false ici, c'est une vraie ligne DB
        );
    }
}