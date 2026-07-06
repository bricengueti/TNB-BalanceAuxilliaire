package TNB.BalanceAuxilliaire.repository;

import TNB.BalanceAuxilliaire.entity.ImportFichier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImportFichierRepository extends JpaRepository<ImportFichier, Long> {

    // Historique des imports (F-14), du plus recent au plus ancien
    List<ImportFichier> findAllByOrderByDateImportDesc();

}