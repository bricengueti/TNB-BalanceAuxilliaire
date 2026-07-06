package TNB.BalanceAuxilliaire.web;

import TNB.BalanceAuxilliaire.entity.ImportFichier;
import TNB.BalanceAuxilliaire.repository.ImportFichierRepository;
import TNB.BalanceAuxilliaire.service.ImportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/import")
public class ImportController {

    private final ImportService           importService;
    private final ImportFichierRepository importRepo;

    public ImportController(ImportService importService,
                            ImportFichierRepository importRepo) {
        this.importService = importService;
        this.importRepo    = importRepo;
    }

    @GetMapping
    public String afficherFormulaire(Model model) {
        model.addAttribute("imports", importRepo.findAllByOrderByDateImportDesc());
        return "import";
    }

    // Sélection manuelle de la feuille retirée : ImportService.importer(fichier)
    // détecte lui-même la première feuille reconnue (TNB/Sage/SAARI/manuel).
    // L'endpoint /import/feuilles n'a donc plus d'utilité et a été supprimé.
    @PostMapping
    public String importer(@RequestParam("fichier") MultipartFile fichier,
                           RedirectAttributes ra) {
        if (fichier.isEmpty()) {
            ra.addFlashAttribute("erreur", "Aucun fichier sélectionné.");
            return "redirect:/import";
        }
        try {
            ImportFichier res = importService.importer(fichier);
            return "redirect:/filtrage?importId=" + res.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        } catch (IOException e) {
            ra.addFlashAttribute("erreur", "Erreur de lecture du fichier : " + e.getMessage());
        }
        return "redirect:/import";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            importService.supprimer(id);
            ra.addFlashAttribute("succes", "Import supprimé avec succès.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/import";
    }
}