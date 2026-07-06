package TNB.BalanceAuxilliaire.repository;

import TNB.BalanceAuxilliaire.entity.Tiers;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TiersRepository extends JpaRepository<Tiers, String> {

    // Recherche multi-matricules (F-04 : recherche par matricule, liste ou plage)
    List<Tiers> findByMatriculeIn(List<String> matricules);

    // Recherche par raison sociale, pour aider l'utilisateur a retrouver un matricule
    List<Tiers> findByLibelleContainingIgnoreCase(String libelle);
}