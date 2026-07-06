package TNB.BalanceAuxilliaire.DTO;

import java.util.List;

public record FiltreResponse(
        List<LigneBalanceDTO> lignes,
        List<GroupeTiersDTO> groupesTiers,          // rempli seulement en vue PAR_TIERS
        List<GroupeCollectifDTO> groupesCollectif,  // rempli seulement en vue PAR_COLLECTIF
        TotauxResponse totaux,
        int totalElements
) {}