package TNB.BalanceAuxilliaire.DTO;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un groupe = toutes les lignes de détail d'un compte collectif (tous
 * tiers confondus), avec un total agrégé pour ce collectif.
 * Utilisé uniquement en vue PAR_COLLECTIF.
 */
public record GroupeCollectifDTO(
        String compteCollectif,
        String libelleCollectif,
        List<LigneBalanceDTO> lignes,
        BigDecimal totalOuvDebit,
        BigDecimal totalOuvCredit,
        BigDecimal totalMvtDebit,
        BigDecimal totalMvtCredit,
        BigDecimal totalFinDebit,
        BigDecimal totalFinCredit
) {}