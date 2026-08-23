package TNB.BalanceAuxilliaire.service;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Import d'une liste de matricules depuis un fichier externe
 * (F-XX : recherche par groupe de matricules).
 *
 * Format attendu : une seule colonne (A), un matricule par ligne, avec ou
 * sans en-tête. Formats supportés : .xlsx / .xls (Excel) et .csv.
 * Aucun calcul métier ici : on nettoie et on dédoublonne, rien de plus.
 */
@Service
public class MatriculeImportService {

    // Valeurs à ignorer si elles apparaissent en première ligne (en-tête)
    private static final Set<String> ENTETES_IGNOREES = Set.of(
            "matricule", "matricules", "tiers", "code"
    );

    public List<String> extraireMatricules(MultipartFile fichier) throws IOException {
        String nom = fichier.getOriginalFilename() != null
                ? fichier.getOriginalFilename().toLowerCase()
                : "";

        List<String> bruts = nom.endsWith(".csv") ? lireCsv(fichier) : lireExcel(fichier);

        // Nettoyage : trim, ignore vides/en-têtes, dédoublonnage en
        // conservant l'ordre d'apparition (LinkedHashSet).
        Set<String> resultat = new LinkedHashSet<>();
        for (String brut : bruts) {
            if (brut == null) continue;
            String v = brut.trim();
            if (v.isEmpty()) continue;
            if (ENTETES_IGNOREES.contains(v.toLowerCase())) continue;
            resultat.add(v.toUpperCase());
        }
        return new ArrayList<>(resultat);
    }

    private List<String> lireExcel(MultipartFile fichier) throws IOException {
        List<String> valeurs = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(fichier.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                Cell cell = row.getCell(0);
                if (cell == null) continue;
                String v = switch (cell.getCellType()) {
                    case STRING -> cell.getStringCellValue();
                    case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
                    case FORMULA -> {
                        try { yield String.valueOf((long) cell.getNumericCellValue()); }
                        catch (Exception e) {
                            try { yield cell.getRichStringCellValue().getString(); }
                            catch (Exception e2) { yield null; }
                        }
                    }
                    default -> null;
                };
                if (v != null) valeurs.add(v.trim());
            }
        }
        return valeurs;
    }

    private List<String> lireCsv(MultipartFile fichier) throws IOException {
        List<String> valeurs = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(fichier.getInputStream(), StandardCharsets.UTF_8))) {
            String ligne;
            while ((ligne = reader.readLine()) != null) {
                if (ligne.isBlank()) continue;
                // Une seule colonne attendue ; on prend tout avant un
                // éventuel séparateur, au cas où le fichier en contiendrait.
                String premiereColonne = ligne.split("[;,]", 2)[0];
                valeurs.add(premiereColonne.trim());
            }
        }
        return valeurs;
    }
}