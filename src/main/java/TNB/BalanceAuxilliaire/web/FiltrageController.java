package TNB.BalanceAuxilliaire.web;

import TNB.BalanceAuxilliaire.DTO.FiltreRequest;
import TNB.BalanceAuxilliaire.DTO.FiltreResponse;
import TNB.BalanceAuxilliaire.entity.Collectif;
import TNB.BalanceAuxilliaire.entity.ImportFichier;
import TNB.BalanceAuxilliaire.repository.CollectifRepository;
import TNB.BalanceAuxilliaire.repository.ImportFichierRepository;
import TNB.BalanceAuxilliaire.service.FiltrageService;
import TNB.BalanceAuxilliaire.service.MatriculeImportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/filtrage")
public class FiltrageController {

    private final FiltrageService         filtrageService;
    private final ImportFichierRepository importRepo;
    private final CollectifRepository     collectifRepo;
    private final MatriculeImportService  matriculeImportService;

    public FiltrageController(FiltrageService filtrageService,
                              ImportFichierRepository importRepo,
                              CollectifRepository collectifRepo,
                              MatriculeImportService matriculeImportService) {
        this.filtrageService = filtrageService;
        this.importRepo      = importRepo;
        this.collectifRepo   = collectifRepo;
        this.matriculeImportService = matriculeImportService;
    }

    @GetMapping
    public String afficherFormulaire(@RequestParam(required = false) Long importId,
                                     Model model) {
        List<ImportFichier> imports = importRepo.findAllByOrderByDateImportDesc();
        model.addAttribute("imports", imports);

        Long idSelectionne = importId != null ? importId
                : (!imports.isEmpty() ? imports.get(0).getId() : null);

        if (idSelectionne != null) {
            model.addAttribute("dernierImportId", idSelectionne);
            model.addAttribute("collectifsDisponibles",
                    collectifRepo.findByImportId(idSelectionne));
        } else {
            model.addAttribute("collectifsDisponibles", List.of());
        }

        return "filtrage";
    }

    @PostMapping
    public String rechercher(@ModelAttribute FiltreRequest request, Model model) {
        List<ImportFichier> imports = importRepo.findAllByOrderByDateImportDesc();
        model.addAttribute("imports", imports);

        if (!imports.isEmpty()) {
            model.addAttribute("dernierImportId", imports.get(0).getId());
        }

        if (request.importId() == null) {
            model.addAttribute("erreur",
                    "Veuillez sélectionner un import avant de lancer la recherche.");
            model.addAttribute("filtre", request);
            model.addAttribute("collectifsDisponibles", List.of());
            return "filtrage";
        }

        boolean importExiste = imports.stream()
                .anyMatch(i -> i.getId().equals(request.importId()));
        if (!importExiste) {
            model.addAttribute("erreur",
                    "L'import sélectionné (id=" + request.importId() + ") n'existe pas ou plus.");
            model.addAttribute("filtre", request);
            model.addAttribute("collectifsDisponibles", List.of());
            return "filtrage";
        }

        List<Collectif> collectifsDisponibles =
                collectifRepo.findByImportId(request.importId());
        model.addAttribute("collectifsDisponibles", collectifsDisponibles);

        try {
            FiltreResponse response = filtrageService.rechercher(request);
            model.addAttribute("resultats", response);
            model.addAttribute("filtre", request);
            return "resultats";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("filtre", request);
            return "filtrage";
        }
    }

    @GetMapping("/collectifs")
    @ResponseBody
    public List<Collectif> collectifsParImport(@RequestParam Long importId) {
        return collectifRepo.findByImportId(importId);
    }

    @PostMapping("/api")
    @ResponseBody
    public FiltreResponse rechercherApi(@RequestBody FiltreRequest request) {
        if (request.importId() == null) {
            throw new IllegalArgumentException("Le champ importId est obligatoire.");
        }
        return filtrageService.rechercher(request);
    }

    /**
     * Import d'un groupe de matricules (F-XX) : reçoit un fichier
     * Excel/CSV à une colonne, renvoie la liste nettoyée en JSON.
     * Le frontend s'en sert pour préremplir le champ "matricules"
     * du formulaire de filtrage — aucun impact sur FiltrageService.
     */
    @PostMapping("/import-matricules")
    @ResponseBody
    public Map<String, Object> importerMatricules(@RequestParam("fichier") MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            return Map.of("erreur", "Aucun fichier reçu.");
        }
        try {
            List<String> matricules = matriculeImportService.extraireMatricules(fichier);
            if (matricules.isEmpty()) {
                return Map.of("erreur", "Aucun matricule trouvé dans le fichier.");
            }
            return Map.of("matricules", matricules, "total", matricules.size());
        } catch (Exception e) {
            return Map.of("erreur", "Fichier illisible : " + e.getMessage());
        }
    }
}