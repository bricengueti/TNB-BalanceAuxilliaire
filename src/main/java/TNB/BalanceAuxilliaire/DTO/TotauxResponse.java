package TNB.BalanceAuxilliaire.DTO;

import java.math.BigDecimal;

public record TotauxResponse(
        BigDecimal totalOuvDebit,
        BigDecimal totalOuvCredit,
        BigDecimal totalMvtDebit,
        BigDecimal totalMvtCredit,
        BigDecimal totalFinalDebit,
        BigDecimal totalFinalCredit
) {}