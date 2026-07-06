package TNB.BalanceAuxilliaire.repository;

import TNB.BalanceAuxilliaire.entity.Collectif;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CollectifRepository extends JpaRepository<Collectif, String> {

    // Recherche multi-collectifs (F-05 : recherche par collectif)
    List<Collectif> findByCompteIn(List<String> comptes);

    // Liste du referentiel complet, triee pour alimenter les listes
    // de selection des filtres (ecran 7.2)
    List<Collectif> findAllByOrderByCompteAsc();
    @Query("""
        SELECT DISTINCT lb.collectif
        FROM LigneBalance lb
        WHERE lb.importFichier.id = :importId
          AND lb.collectif IS NOT NULL
        ORDER BY lb.collectif.compte
    """)
    List<Collectif> findByImportId(@Param("importId") Long importId);
}