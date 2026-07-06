package TNB.BalanceAuxilliaire.web;

import TNB.BalanceAuxilliaire.DTO.FiltreRequest;
import TNB.BalanceAuxilliaire.DTO.FiltreResponse;
import TNB.BalanceAuxilliaire.service.ExportService;
import TNB.BalanceAuxilliaire.service.FiltrageService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/export")
public class ExportController {

    private final FiltrageService filtrageService;
    private final ExportService exportService;

    public ExportController(FiltrageService filtrageService, ExportService exportService) {
        this.filtrageService = filtrageService;
        this.exportService = exportService;
    }

    @GetMapping
    public ResponseEntity<ByteArrayResource> exporter(@ModelAttribute FiltreRequest request,
                                                      @RequestParam String format) {
        if (request.importId() == null) {
            throw new IllegalArgumentException("Impossible d'exporter : aucun import sélectionné.");
        }

        FiltreResponse resultats = filtrageService.rechercher(request);
        String vue = request.vue() != null ? request.vue() : "PAR_TIERS";

        byte[] contenu;
        String contentType;
        String extension;

        switch (format.toUpperCase()) {
            case "EXCEL" -> {
                contenu = exportService.genererExcel(resultats, vue);
                contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                extension = "xlsx";
            }
            case "CSV" -> {
                contenu = exportService.genererCsv(resultats, vue);
                contentType = "text/csv;charset=UTF-8";
                extension = "csv";
            }
            case "PDF" -> {
                contenu = exportService.genererPdf(resultats, vue);
                contentType = "application/pdf";
                extension = "pdf";
            }
            default -> throw new IllegalArgumentException("Format d'export inconnu : " + format);
        }

        String horodatage = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String nomFichier = "balance_auxiliaire_" + horodatage + "." + extension;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nomFichier + "\"")
                .body(new ByteArrayResource(contenu));
    }
}