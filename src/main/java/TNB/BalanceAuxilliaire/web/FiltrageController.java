package TNB.BalanceAuxilliaire.web;

import TNB.BalanceAuxilliaire.DTO.FiltreRequest;
import TNB.BalanceAuxilliaire.DTO.FiltreResponse;
import TNB.BalanceAuxilliaire.entity.Collectif;
import TNB.BalanceAuxilliaire.entity.ImportFichier;
import TNB.BalanceAuxilliaire.repository.CollectifRepository;
import TNB.BalanceAuxilliaire.repository.ImportFichierRepository;
import TNB.BalanceAuxilliaire.service.FiltrageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/filtrage")
public class FiltrageController {

    private final FiltrageService         filtrageService;
    private final ImportFichierRepository importRepo;
    private final CollectifRepository     collectifRepo;

    public FiltrageController(FiltrageService filtrageService,
                              ImportFichierRepository importRepo,
                              CollectifRepository collectifRepo) {
        this.filtrageService = filtrageService;
        this.importRepo      = importRepo;
        this.collectifRepo   = collectifRepo;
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
}