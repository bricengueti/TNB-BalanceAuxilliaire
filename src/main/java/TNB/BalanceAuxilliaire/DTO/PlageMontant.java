package TNB.BalanceAuxilliaire.DTO;

import java.math.BigDecimal;

public record PlageMontant(
        BigDecimal min,
        BigDecimal max
) {}
