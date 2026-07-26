package TNB.BalanceAuxilliaire.DTO;
import java.util.List;

public record FiltreRequest(
        String mode,
        List<String> matricules,
        List<String> collectifs,
        PlageMontant plageSoldeOuverture,
        String natureSoldeOuverture,
        PlageMontant plageSoldeMouvement,
        String natureSoldeMouvement,
        PlageMontant plageSoldeFinal,
        String natureSolde,
        Long importId,
        List<String> anomalies,
        String vue,
        Integer page,
        Integer taillePage
) {
    public FiltreRequest {
        // Valeurs par défaut.
        // ATTENTION : importId n'a volontairement PAS de valeur par défaut.
        // La sélection d'un import est obligatoire et doit être validée
        // explicitement par l'appelant (voir FiltrageController).
        if (mode == null || mode.isBlank()) mode = "COMBINE";
        if (matricules == null) matricules = List.of();
        if (collectifs == null) collectifs = List.of();
        if (natureSoldeOuverture == null || natureSoldeOuverture.isBlank()) natureSoldeOuverture = "TOUS";
        if (natureSoldeMouvement == null || natureSoldeMouvement.isBlank()) natureSoldeMouvement = "TOUS";
        if (natureSolde == null || natureSolde.isBlank()) natureSolde = "TOUS";
        if (anomalies == null) anomalies = List.of();
        if (vue == null || vue.isBlank()) vue = "PAR_TIERS";
        if (page == null || page < 0) page = 0;
        if (taillePage == null || taillePage <= 0) taillePage = 50;
    }

    public int getPage() {
        return page != null ? page : 0;
    }
    public int getTaillePage() {
        return taillePage != null ? taillePage : 50;
    }
}