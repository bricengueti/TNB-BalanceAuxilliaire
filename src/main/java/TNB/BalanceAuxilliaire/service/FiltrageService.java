package TNB.BalanceAuxilliaire.service;

import TNB.BalanceAuxilliaire.DTO.*;
import TNB.BalanceAuxilliaire.entity.Anomalie;
import TNB.BalanceAuxilliaire.entity.ImportFichier;
import TNB.BalanceAuxilliaire.entity.LigneBalance;
import TNB.BalanceAuxilliaire.repository.ImportFichierRepository;
import TNB.BalanceAuxilliaire.repository.LigneBalanceRepository;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FiltrageService {

    private final LigneBalanceRepository ligneRepo;
    private final ImportFichierRepository importRepo;

    public FiltrageService(LigneBalanceRepository ligneRepo, ImportFichierRepository importRepo) {
        this.ligneRepo = ligneRepo;
        this.importRepo = importRepo;
    }

    @Transactional(readOnly = true)
    public FiltreResponse rechercher(FiltreRequest request) {
        Set<String> matriculesEligibles = calculerMatriculesEligibles(request);

        if (matriculesEligibles != null && matriculesEligibles.isEmpty()) {
            return new FiltreResponse(List.of(), List.of(), List.of(),
                    calculerTotaux(List.of()), 0);
        }

        Specification<LigneBalance> spec = buildSpecification(request);
        if (matriculesEligibles != null) {
            spec = spec.and(hasMatricules(new ArrayList<>(matriculesEligibles)));
        }

        List<LigneBalance> lignes = ligneRepo.findAll(spec);

        List<LigneBalanceDTO> dtos = lignes.stream()
                .map(LigneBalanceDTO::fromEntity)
                .collect(Collectors.toList());

        dtos = applyViewFormatting(dtos, request.vue());
        TotauxResponse totaux = calculerTotaux(dtos);

        List<GroupeTiersDTO> groupesTiers = "PAR_TIERS".equals(request.vue())
                ? construireGroupesTiers(dtos)
                : null;

        List<GroupeCollectifDTO> groupesCollectif = "PAR_COLLECTIF".equals(request.vue())
                ? construireGroupesCollectif(dtos)
                : null;

        return new FiltreResponse(dtos, groupesTiers, groupesCollectif, totaux, dtos.size());
    }

    /**
     * Détermine les matricules éligibles en croisant les 3 filtres de solde
     * (ouverture / mouvement / final), chacun évalué sur la ligne TOTAL du
     * tiers uniquement (comportement "au niveau tiers" validé avec l'utilisateur).
     * Retourne null si aucun filtre de solde n'est actif (pas de restriction).
     */
    private Set<String> calculerMatriculesEligibles(FiltreRequest request) {
        boolean ouvertureActif = request.plageSoldeOuverture() != null
                || (request.natureSoldeOuverture() != null && !"TOUS".equals(request.natureSoldeOuverture()));
        boolean mouvementActif = request.plageSoldeMouvement() != null
                || (request.natureSoldeMouvement() != null && !"TOUS".equals(request.natureSoldeMouvement()));
        boolean finalActif = request.plageSoldeFinal() != null
                || (request.natureSolde() != null && !"TOUS".equals(request.natureSolde()));

        if (!ouvertureActif && !mouvementActif && !finalActif) {
            return null; // aucun filtre de solde → pas de restriction par tiers
        }

        Specification<LigneBalance> specTotal = Specification.where(isLigneTotal());

        if (request.importId() != null) {
            specTotal = specTotal.and(hasImport(request.importId()));
        }
        if (request.matricules() != null && !request.matricules().isEmpty()) {
            specTotal = specTotal.and(hasMatricules(request.matricules()));
        }

        if (ouvertureActif) {
            if (request.plageSoldeOuverture() != null) {
                specTotal = specTotal.and(hasPlageMontant(request.plageSoldeOuverture(), "soldeOuvertureDebit", "soldeOuvertureCredit"));
            }
            if (request.natureSoldeOuverture() != null && !"TOUS".equals(request.natureSoldeOuverture())) {
                specTotal = specTotal.and(hasNatureSolde(request.natureSoldeOuverture(), "soldeOuvertureDebit", "soldeOuvertureCredit"));
            }
        }

        if (mouvementActif) {
            if (request.plageSoldeMouvement() != null) {
                specTotal = specTotal.and(hasPlageMontant(request.plageSoldeMouvement(), "mouvementDebit", "mouvementCredit"));
            }
            if (request.natureSoldeMouvement() != null && !"TOUS".equals(request.natureSoldeMouvement())) {
                specTotal = specTotal.and(hasNatureSolde(request.natureSoldeMouvement(), "mouvementDebit", "mouvementCredit"));
            }
        }

        if (finalActif) {
            if (request.plageSoldeFinal() != null) {
                specTotal = specTotal.and(hasPlageMontant(request.plageSoldeFinal(), "soldeFinalDebit", "soldeFinalCredit"));
            }
            if (request.natureSolde() != null && !"TOUS".equals(request.natureSolde())) {
                specTotal = specTotal.and(hasNatureSolde(request.natureSolde(), "soldeFinalDebit", "soldeFinalCredit"));
            }
        }

        return ligneRepo.findAll(specTotal).stream()
                .map(lb -> lb.getTiers().getMatricule())
                .collect(Collectors.toSet());
    }
    private Specification<LigneBalance> buildSpecification(FiltreRequest request) {
        Specification<LigneBalance> spec = Specification.where(null);

        if (request.importId() != null) {
            spec = spec.and(hasImport(request.importId()));
        }
        if (request.matricules() != null && !request.matricules().isEmpty()) {
            spec = spec.and(hasMatricules(request.matricules()));
        }
        if (request.collectifs() != null && !request.collectifs().isEmpty()) {
            spec = spec.and(hasCollectifs(request.collectifs()));
        }
        // plageSoldeFinal / natureSolde retirés d'ici → gérés au niveau tiers, voir rechercher()

        return spec;
    }

    // ────────────────────────────────────────────────────────────────
    // Spécifications individuelles
    // ────────────────────────────────────────────────────────────────

    private Specification<LigneBalance> hasImport(Long importId) {
        return (root, query, cb) ->
                cb.equal(root.get("importFichier").get("id"), importId);
    }

    private Specification<LigneBalance> hasMatricules(List<String> matricules) {
        return (root, query, cb) ->
                root.get("tiers").get("matricule").in(matricules);
    }

    private Specification<LigneBalance> hasCollectifs(List<String> collectifs) {
        return (root, query, cb) ->
                root.get("collectif").get("compte").in(collectifs);
    }

    /**
     * Cible uniquement la ligne de total consolidé d'un tiers (celle sans
     * compte collectif associé). Utilisée pour évaluer le filtre
     * nature/plage de solde au niveau TIERS plutôt que ligne par ligne.
     */
    private Specification<LigneBalance> isLigneTotal() {
        return (root, query, cb) -> cb.isNull(root.get("collectif"));
    }

    private Specification<LigneBalance> hasPlageMontant(PlageMontant plage, String champDebit, String champCredit) {
        return (root, query, cb) -> {
            Path<BigDecimal> debit = root.get(champDebit);
            Path<BigDecimal> credit = root.get(champCredit);

            // Remplace cb.function("greatest", ...) — non supporté par SQLite —
            // par une expression CASE portable sur toutes les bases.
            Expression<BigDecimal> max = cb.<BigDecimal>selectCase()
                    .when(cb.greaterThan(debit, credit), debit)
                    .otherwise(credit);

            Predicate pred = cb.conjunction();
            if (plage.min() != null) {
                pred = cb.and(pred, cb.ge(max, plage.min()));
            }
            if (plage.max() != null) {
                pred = cb.and(pred, cb.le(max, plage.max()));
            }
            return pred;
        };
    }

    private Specification<LigneBalance> hasNatureSolde(String nature, String champDebit, String champCredit) {
        return (root, query, cb) -> {
            Expression<BigDecimal> debit = root.get(champDebit);
            Expression<BigDecimal> credit = root.get(champCredit);

            return switch (nature) {
                case "DEBITEUR" -> cb.gt(debit, credit);
                case "CREDITEUR" -> cb.lt(debit, credit);
                case "NUL" -> cb.equal(debit, credit);
                default -> cb.conjunction();
            };
        };
    }

    // ────────────────────────────────────────────────────────────────
    // Formatage des vues
    // ────────────────────────────────────────────────────────────────

    private List<LigneBalanceDTO> applyViewFormatting(List<LigneBalanceDTO> dtos, String vue) {
        if ("PAR_TIERS".equals(vue)) {
            return formatVueParTiers(dtos);
        } else {
            return formatVueParCollectif(dtos);
        }
    }

    /**
     * Tri null-safe : compteCollectif/matricule peuvent être absents pour
     * certaines lignes (tiers ou collectif non renseigné) — un
     * Comparator.comparing() classique lève une NPE dans ce cas
     * ("return value of Function.apply(Object) is null").
     */
    private static final Comparator<String> NULLS_LAST = Comparator.nullsLast(Comparator.naturalOrder());

    private List<LigneBalanceDTO> formatVueParTiers(List<LigneBalanceDTO> dtos) {
        Map<String, List<LigneBalanceDTO>> parTiers = dtos.stream()
                .filter(dto -> !dto.estTotalAgrege())
                .collect(Collectors.groupingBy(
                        dto -> dto.matricule() != null ? dto.matricule() : "",
                        TreeMap::new,
                        Collectors.toList()
                ));

        List<LigneBalanceDTO> resultat = new ArrayList<>();

        for (Map.Entry<String, List<LigneBalanceDTO>> entry : parTiers.entrySet()) {
            List<LigneBalanceDTO> lignes = entry.getValue();

            List<LigneBalanceDTO> details = lignes.stream()
                    .filter(l -> l.compteCollectif() != null)
                    .sorted(Comparator.comparing(LigneBalanceDTO::compteCollectif, NULLS_LAST))
                    .collect(Collectors.toList());

            Optional<LigneBalanceDTO> total = lignes.stream()
                    .filter(l -> l.compteCollectif() == null)
                    .findFirst();

            for (LigneBalanceDTO detail : details) {
                resultat.add(new LigneBalanceDTO(
                        detail.matricule(),
                        null,
                        detail.libelleCollectif(),
                        detail.compteCollectif(),
                        detail.soldeOuvertureDebit(),
                        detail.soldeOuvertureCredit(),
                        detail.mouvementDebit(),
                        detail.mouvementCredit(),
                        detail.soldeFinalDebit(),
                        detail.soldeFinalCredit(),
                        false
                ));
            }

            resultat.add(total.orElseGet(() -> calculerTotalAgrege(details)));
        }

        return resultat;
    }

    /**
     * Vue par collectif : uniquement des lignes de DÉTAIL (une ligne de
     * total n'a jamais de compteCollectif, elle ne représente aucun
     * collectif en particulier — l'exclure évite le NPE du tri sur un
     * compteCollectif null).
     * Tri null-safe également sur matricule (tiers non renseigné possible).
     */
    private List<LigneBalanceDTO> formatVueParCollectif(List<LigneBalanceDTO> dtos) {
        return dtos.stream()
                .filter(dto -> !dto.estTotalAgrege())
                .filter(dto -> dto.compteCollectif() != null)
                .map(dto -> new LigneBalanceDTO(
                        dto.matricule(),
                        dto.libelleTiers(),
                        dto.libelleCollectif(),
                        dto.compteCollectif(),
                        dto.soldeOuvertureDebit(),
                        dto.soldeOuvertureCredit(),
                        dto.mouvementDebit(),
                        dto.mouvementCredit(),
                        dto.soldeFinalDebit(),
                        dto.soldeFinalCredit(),
                        false
                ))
                .sorted(Comparator
                        .comparing(LigneBalanceDTO::compteCollectif, NULLS_LAST)
                        .thenComparing(LigneBalanceDTO::matricule, NULLS_LAST))
                .collect(Collectors.toList());
    }

    // ────────────────────────────────────────────────────────────────
    // Construction des groupes (vue PAR_TIERS)
    // ────────────────────────────────────────────────────────────────

    private List<GroupeTiersDTO> construireGroupesTiers(List<LigneBalanceDTO> dtos) {
        List<GroupeTiersDTO> groupes = new ArrayList<>();
        String matriculeCourant = null;
        List<LigneBalanceDTO> detailsCourants = new ArrayList<>();

        for (LigneBalanceDTO dto : dtos) {
            if (!Objects.equals(dto.matricule(), matriculeCourant)) {
                matriculeCourant = dto.matricule();
                detailsCourants = new ArrayList<>();
            }
            if (dto.compteCollectif() == null) {
                groupes.add(new GroupeTiersDTO(
                        matriculeCourant,
                        dto.libelleTiers(),
                        List.copyOf(detailsCourants),
                        dto
                ));
            } else {
                detailsCourants.add(dto);
            }
        }
        return groupes;
    }

    // ────────────────────────────────────────────────────────────────
    // Construction des groupes (vue PAR_COLLECTIF)
    // ────────────────────────────────────────────────────────────────

    private List<GroupeCollectifDTO> construireGroupesCollectif(List<LigneBalanceDTO> dtos) {
        Map<String, List<LigneBalanceDTO>> parCollectif = dtos.stream()
                .filter(dto -> dto.compteCollectif() != null)
                .collect(Collectors.groupingBy(
                        LigneBalanceDTO::compteCollectif,
                        TreeMap::new,
                        Collectors.toList()
                ));

        List<GroupeCollectifDTO> groupes = new ArrayList<>();
        for (Map.Entry<String, List<LigneBalanceDTO>> entry : parCollectif.entrySet()) {
            List<LigneBalanceDTO> lignes = entry.getValue();

            String libelle = lignes.stream()
                    .map(LigneBalanceDTO::libelleCollectif)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);

            BigDecimal[] t = new BigDecimal[6];
            Arrays.fill(t, BigDecimal.ZERO);
            for (LigneBalanceDTO l : lignes) {
                t[0] = t[0].add(l.soldeOuvertureDebit());
                t[1] = t[1].add(l.soldeOuvertureCredit());
                t[2] = t[2].add(l.mouvementDebit());
                t[3] = t[3].add(l.mouvementCredit());
                t[4] = t[4].add(l.soldeFinalDebit());
                t[5] = t[5].add(l.soldeFinalCredit());
            }

            groupes.add(new GroupeCollectifDTO(
                    entry.getKey(), libelle, lignes,
                    t[0], t[1], t[2], t[3], t[4], t[5]
            ));
        }
        return groupes;
    }

    // ────────────────────────────────────────────────────────────────
    // Calcul des totaux
    // ────────────────────────────────────────────────────────────────

    private LigneBalanceDTO calculerTotalAgrege(List<LigneBalanceDTO> details) {
        String matricule = details.isEmpty() ? null : details.get(0).matricule();
        String libelle = details.stream()
                .map(LigneBalanceDTO::libelleTiers)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        BigDecimal[] totals = new BigDecimal[6];
        Arrays.fill(totals, BigDecimal.ZERO);

        for (LigneBalanceDTO d : details) {
            totals[0] = totals[0].add(d.soldeOuvertureDebit());
            totals[1] = totals[1].add(d.soldeOuvertureCredit());
            totals[2] = totals[2].add(d.mouvementDebit());
            totals[3] = totals[3].add(d.mouvementCredit());
            totals[4] = totals[4].add(d.soldeFinalDebit());
            totals[5] = totals[5].add(d.soldeFinalCredit());
        }

        BigDecimal[] ouv = compenser(totals[0], totals[1]);
        BigDecimal[] mvt = compenser(totals[2], totals[3]);
        BigDecimal[] fin = compenser(totals[4], totals[5]);

        return new LigneBalanceDTO(
                matricule,
                libelle,
                null, null,
                ouv[0], ouv[1],
                mvt[0], mvt[1],
                fin[0], fin[1],
                true
        );
    }

    private TotauxResponse calculerTotaux(List<LigneBalanceDTO> dtos) {
        BigDecimal[] totals = new BigDecimal[6];
        Arrays.fill(totals, BigDecimal.ZERO);

        for (LigneBalanceDTO d : dtos) {
            totals[0] = totals[0].add(d.soldeOuvertureDebit());
            totals[1] = totals[1].add(d.soldeOuvertureCredit());
            totals[2] = totals[2].add(d.mouvementDebit());
            totals[3] = totals[3].add(d.mouvementCredit());
            totals[4] = totals[4].add(d.soldeFinalDebit());
            totals[5] = totals[5].add(d.soldeFinalCredit());
        }

        BigDecimal[] ouv = compenser(totals[0], totals[1]);
        BigDecimal[] mvt = compenser(totals[2], totals[3]);
        BigDecimal[] fin = compenser(totals[4], totals[5]);

        return new TotauxResponse(
                ouv[0], ouv[1],
                mvt[0], mvt[1],
                fin[0], fin[1]
        );
    }

    /**
     * Compense un couple débit/crédit pour obtenir un solde net à sens
     * unique (règle comptable de base : un solde est débiteur OU
     * créditeur, jamais les deux à la fois). Sans cette compensation,
     * une simple somme colonne par colonne peut afficher un débit ET un
     * crédit non nuls simultanément dès qu'on agrège plusieurs comptes
     * collectifs dont certains sont débiteurs et d'autres créditeurs.
     */
    private BigDecimal[] compenser(BigDecimal debit, BigDecimal credit) {
        BigDecimal net = debit.subtract(credit);
        if (net.signum() >= 0) {
            return new BigDecimal[]{net, BigDecimal.ZERO};
        } else {
            return new BigDecimal[]{BigDecimal.ZERO, net.negate()};
        }
    }
}