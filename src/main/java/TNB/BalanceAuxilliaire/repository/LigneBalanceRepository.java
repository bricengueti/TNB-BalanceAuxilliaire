package TNB.BalanceAuxilliaire.repository;

import TNB.BalanceAuxilliaire.entity.LigneBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * extends JpaSpecificationExecutor : permet de construire dynamiquement
 * les filtres combines (F-06 : matricule + collectif + plage de montant +
 * nature de solde + periode) via des Specification<LigneBalance>.
 *
 * Il n'y a plus de champ estLigneTotal sur l'entité : une ligne de TOTAL
 * se reconnaît par collectif == null, une ligne de DÉTAIL par collectif
 * != null. Toutes les requêtes ci-dessous s'appuient sur cette règle.
 */
public interface LigneBalanceRepository extends JpaRepository<LigneBalance, Long>,
        JpaSpecificationExecutor<LigneBalance> {

    // --- Vue 1 : "Par tiers" (F-04) ---
    // Toutes les lignes (détail + total) d'un ou plusieurs matricules,
    // triées pour que la ligne de total (collectif = null) ressorte
    // naturellement en dernier.
    @Query("""
           SELECT lb FROM LigneBalance lb
           WHERE lb.tiers.matricule IN :matricules
           ORDER BY lb.tiers.matricule ASC,
                    CASE WHEN lb.collectif IS NULL THEN 1 ELSE 0 END ASC,
                    lb.collectif.compte ASC
           """)
    List<LigneBalance> findByTiersMatriculeInOrdered(@Param("matricules") List<String> matricules);

    // --- Vue 2 : "Par collectif" (F-05) ---
    // Uniquement des lignes de détail : une ligne de total a toujours
    // collectif = null, elle ne peut donc jamais matcher un IN sur des
    // comptes collectifs. Pas besoin de filtre explicite en plus.
    List<LigneBalance> findByCollectif_CompteInOrderByTiers_MatriculeAsc(List<String> comptes);

    // --- Lignes d'un import donné (contrôle post-import, F-13/F-14) ---
    List<LigneBalance> findByImportFichier_Id(Long importId);

    // --- Toutes les lignes de détail d'un tiers ---
    List<LigneBalance> findByTiers_MatriculeAndCollectifIsNotNull(String matricule);

    // --- Ligne de total d'un tiers (une seule normalement) ---
    List<LigneBalance> findByTiers_MatriculeAndCollectifIsNull(String matricule);
}