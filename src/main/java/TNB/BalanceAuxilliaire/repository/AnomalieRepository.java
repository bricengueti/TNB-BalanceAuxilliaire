package TNB.BalanceAuxilliaire.repository;

import TNB.BalanceAuxilliaire.entity.Anomalie;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnomalieRepository extends JpaRepository<Anomalie, Long> {
    List<Anomalie> findByImportFichierId(Long importId);
}