package TNB.BalanceAuxilliaire.DTO;

import java.util.List;

/**
 * Un groupe = toutes les lignes de détail d'un tiers + sa ligne de total.
 * Utilisé uniquement en vue PAR_TIERS pour afficher un tableau par matricule.
 */
public record GroupeTiersDTO(
        String matricule,
        String libelleTiers,
        List<LigneBalanceDTO> details,
        LigneBalanceDTO total
) {}