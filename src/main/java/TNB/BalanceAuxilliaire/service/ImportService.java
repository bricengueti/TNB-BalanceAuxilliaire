package TNB.BalanceAuxilliaire.service;

import TNB.BalanceAuxilliaire.entity.*;
import TNB.BalanceAuxilliaire.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ImportService — format unique Sage X3 (export "Balance auxiliaire").
 *
 * Structure fixe du fichier source (feuille unique) :
 *   Ligne "Société :" ...           -> métadonnées (ligne 3 en général)
 *   Ligne "Tiers" ...                -> en-têtes de colonnes (ligne 5 en général)
 *   Colonnes : A=Matricule | B=Libellé tiers (ligne total uniquement)
 *              C=Libellé collectif (ligne détail uniquement) | D=Compte collectif
 *              F=Débit ouv | G=Crédit ouv | H=Débit mvt | I=Crédit mvt
 *              J=Débit final | K=Crédit final
 *   Une ligne de DÉTAIL a la colonne D renseignée (Tiers + Collectif).
 *   Une ligne de TOTAL (une par tiers) a la colonne D vide -> cumul du tiers.
 *   Footer à ignorer : "TOTAL SOCIETE", "Page -1 of 1".
 *
 * Aucun calcul métier : les montants sont lus tels quels dans le fichier
 * (pas de recalcul de solde final, pas de détection d'anomalies).
 */
@Service
public class ImportService {

    // Colonnes (index POI, 0-based)
    private static final int COL_MATRICULE          = 0; // A
    private static final int COL_LIBELLE_TIERS_TOTAL = 1; // B
    private static final int COL_LIBELLE_COLLECTIF   = 2; // C
    private static final int COL_COLLECTIF           = 3; // D
    private static final int COL_OUV_DEB             = 5; // F
    private static final int COL_OUV_CRE             = 6; // G
    private static final int COL_MVT_DEB             = 7; // H
    private static final int COL_MVT_CRE             = 8; // I
    private static final int COL_FIN_DEB             = 9; // J
    private static final int COL_FIN_CRE             = 10; // K

    private static final int SCAN_MAX_HEADER_ROW = 25; // limite de recherche de l'en-tête

    private static final Pattern DATE_PATTERN =
            Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern P_DEVISE =
            Pattern.compile("\\b([A-Z]{3})\\b");

    // Marqueurs de fin de tableau (footer)
    private static final Set<String> LIGNES_FIN_DE_TABLEAU = Set.of(
            "total societe", "total société", "total general", "total général"
    );

    private final TiersRepository        tiersRepo;
    private final CollectifRepository    collectifRepo;
    private final LigneBalanceRepository ligneRepo;
    private final ImportFichierRepository importRepo;

    public ImportService(TiersRepository tiersRepo,
                         CollectifRepository collectifRepo,
                         LigneBalanceRepository ligneRepo,
                         ImportFichierRepository importRepo) {
        this.tiersRepo   = tiersRepo;
        this.collectifRepo = collectifRepo;
        this.ligneRepo   = ligneRepo;
        this.importRepo  = importRepo;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Point d'entrée public
    // ─────────────────────────────────────────────────────────────────────

    @Transactional
    public ImportFichier importer(MultipartFile fichier) throws IOException {
        try (Workbook wb = WorkbookFactory.create(fichier.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0); // fichier Sage X3 : une seule feuille exploitable

            int rowHeader = trouverLigneHeader(sheet);
            if (rowHeader < 0) {
                throw new IllegalStateException(
                        "Ligne d'en-tête (\"Tiers\") introuvable dans les "
                                + SCAN_MAX_HEADER_ROW + " premières lignes.");
            }
            int rowMeta = trouverLigneMeta(sheet, rowHeader);

            ImportFichier imp = lireMetadonnees(sheet, rowMeta);
            imp.setNomFichier(fichier.getOriginalFilename());
            imp.setNomFeuille(sheet.getSheetName());
            imp.setDateImport(LocalDateTime.now());
            imp = importRepo.save(imp);

            int nbLignes = parserLignes(sheet, rowHeader + 1, imp);
            imp.setNombreLignes(nbLignes);
            imp.setNombreAnomalies(0);
            importRepo.save(imp);

            return imp;
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Repérage des lignes clés
    // ─────────────────────────────────────────────────────────────────────

    private int trouverLigneHeader(Sheet sheet) {
        int max = Math.min(sheet.getLastRowNum(), SCAN_MAX_HEADER_ROW);
        for (int r = 0; r <= max; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            String a = txt(row, COL_MATRICULE);
            if (a != null && a.trim().equalsIgnoreCase("Tiers")) {
                return r;
            }
        }
        return -1;
    }

    private int trouverLigneMeta(Sheet sheet, int rowHeader) {
        for (int r = 0; r < rowHeader; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            String a = txt(row, COL_MATRICULE);
            if (a != null && a.trim().toLowerCase().startsWith("société")) {
                return r;
            }
        }
        return -1;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Métadonnées (ligne "Société : ...")
    // ─────────────────────────────────────────────────────────────────────

    private ImportFichier lireMetadonnees(Sheet sheet, int rowMeta) {
        ImportFichier imp = new ImportFichier();
        if (rowMeta < 0) {
            imp.setDevise("XAF");
            return imp;
        }
        Row meta = sheet.getRow(rowMeta);

        // Société : colonnes B + C ("SCP" + "Socapalm" -> "SCP Socapalm")
        String b = txt(meta, 1);
        String c = txt(meta, 2);
        imp.setSociete(joindre(b, c, " "));

        // Devise : première cellule de 3 lettres majuscules après "Devise :"
        for (int col = 0; col <= 10; col++) {
            String v = txt(meta, col);
            if (v == null) continue;
            Matcher m = P_DEVISE.matcher(v);
            if (m.find() && !v.toUpperCase().contains("OHA")) {
                imp.setDevise(m.group(1));
                break;
            }
        }
        if (imp.getDevise() == null) imp.setDevise("XAF");

        // Législation : colonnes I + J ("OHA" + "Ohada")
        String legI = txt(meta, 9);
        String legJ = txt(meta, 10);
        if (legI != null && legI.toLowerCase().contains("législation")) {
            imp.setLegislation(joindre(legJ, null, " "));
        } else {
            String legCombo = joindre(legI, legJ, " ");
            if (legCombo != null && !legCombo.isBlank()) imp.setLegislation(legCombo);
        }

        // Dates : toutes les dates dd/MM/yyyy trouvées sur la ligne, triées
        List<LocalDate> dates = new ArrayList<>();
        for (int col = 0; col <= 10; col++) {
            String v = txt(meta, col);
            if (v == null) continue;
            Matcher mDate = DATE_PATTERN.matcher(v);
            while (mDate.find()) {
                try { dates.add(LocalDate.parse(mDate.group(1), DATE_FMT)); }
                catch (Exception ignored) {}
            }
        }
        dates.sort(Comparator.naturalOrder());
        if (!dates.isEmpty())  imp.setDateOuverture(dates.get(0));
        if (dates.size() >= 2) imp.setDateSoldeFinal(dates.get(dates.size() - 1));
        if (dates.size() >= 3) {
            imp.setDateDebutMouvement(dates.get(1));
            imp.setDateFinMouvement(dates.get(dates.size() - 1));
        }
        return imp;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Parsing des lignes de données
    // ─────────────────────────────────────────────────────────────────────

    private int parserLignes(Sheet sheet, int rowDebut, ImportFichier imp) {
        Map<String, Tiers>     cacheTiers     = new HashMap<>();
        Map<String, Collectif> cacheCollectif = new HashMap<>();
        int lignes = 0;

        for (int r = rowDebut; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            String matricule = txt(row, COL_MATRICULE);
            if (matricule == null || matricule.isBlank()) continue;

            if (estFinDeTableau(matricule)) break; // "TOTAL SOCIETE" -> fin des données

            String compte = txt(row, COL_COLLECTIF);
            boolean estTotal = (compte == null || compte.isBlank());

            String libelle = estTotal
                    ? txt(row, COL_LIBELLE_TIERS_TOTAL)
                    : txt(row, COL_LIBELLE_COLLECTIF);

            Tiers tiers = resoudreTiers(matricule, estTotal ? libelle : null, cacheTiers);
            Collectif collectif = estTotal ? null : resoudreCollectif(compte, libelle, cacheCollectif);

            LigneBalance lb = new LigneBalance();
            lb.setTiers(tiers);
            lb.setCollectif(collectif);
            lb.setSoldeOuvertureDebit(montant(row, COL_OUV_DEB));
            lb.setSoldeOuvertureCredit(montant(row, COL_OUV_CRE));
            lb.setMouvementDebit(montant(row, COL_MVT_DEB));
            lb.setMouvementCredit(montant(row, COL_MVT_CRE));
            lb.setSoldeFinalDebit(montant(row, COL_FIN_DEB));
            lb.setSoldeFinalCredit(montant(row, COL_FIN_CRE));
            lb.setImportFichier(imp);
            ligneRepo.save(lb);

            lignes++;
        }
        return lignes;
    }

    private boolean estFinDeTableau(String matricule) {
        return LIGNES_FIN_DE_TABLEAU.contains(normaliser(matricule));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Helpers entités
    // ─────────────────────────────────────────────────────────────────────

    private Tiers resoudreTiers(String mat, String lib, Map<String, Tiers> cache) {
        Tiers t = cache.get(mat);
        if (t == null) {
            t = tiersRepo.findById(mat).orElse(new Tiers(mat, null));
        }
        if (lib != null && !lib.isBlank() && (t.getLibelle() == null || t.getLibelle().isBlank())) {
            t.setLibelle(lib.trim());
        }
        t = tiersRepo.save(t);
        cache.put(mat, t);
        return t;
    }

    private Collectif resoudreCollectif(String cpte, String lib, Map<String, Collectif> cache) {
        Collectif c = cache.get(cpte);
        if (c == null) {
            c = collectifRepo.findById(cpte).orElse(new Collectif(cpte, lib));
        }
        if (lib != null && !lib.isBlank() && (c.getLibelle() == null || c.getLibelle().isBlank())) {
            c.setLibelle(lib.trim());
        }
        c = collectifRepo.save(c);
        cache.put(cpte, c);
        return c;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Helpers cellules
    // ─────────────────────────────────────────────────────────────────────

    private String txt(Row row, int col) {
        if (row == null || col < 0) return null;
        Cell cell = row.getCell(col);
        if (cell == null) return null;
        String raw = switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate().format(DATE_FMT)
                    : String.valueOf((long) cell.getNumericCellValue());
            case FORMULA -> {
                try { yield String.valueOf((long) cell.getNumericCellValue()); }
                catch (Exception e) {
                    try { yield cell.getRichStringCellValue().getString(); }
                    catch (Exception e2) { yield null; }
                }
            }
            default -> null;
        };
        return raw == null ? null : raw.replace("\n", " ").trim();
    }

    private BigDecimal montant(Row row, int col) {
        if (row == null || col < 0) return BigDecimal.ZERO;
        Cell cell = row.getCell(col);
        if (cell == null) return BigDecimal.ZERO;
        double val = switch (cell.getCellType()) {
            case NUMERIC -> cell.getNumericCellValue();
            case FORMULA -> {
                try { yield cell.getNumericCellValue(); }
                catch (Exception e) { yield 0.0; }
            }
            case STRING -> {
                try {
                    yield Double.parseDouble(cell.getStringCellValue().replace(" ", "").replace(",", "."));
                } catch (NumberFormatException e) { yield 0.0; }
            }
            default -> 0.0;
        };
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
    }

    private String joindre(String a, String b, String sep) {
        if (a == null || a.isBlank()) return b;
        if (b == null || b.isBlank()) return a;
        return a.trim() + sep + b.trim();
    }

    private String normaliser(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    @Transactional
    public void supprimer(Long importId) {
        if (!importRepo.existsById(importId)) {
            throw new IllegalArgumentException("Import introuvable : id=" + importId);
        }
        importRepo.deleteById(importId);
    }
}