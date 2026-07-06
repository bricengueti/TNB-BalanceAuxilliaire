package TNB.BalanceAuxilliaire.service;

import TNB.BalanceAuxilliaire.DTO.*;
import com.lowagie.text.Document;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.opencsv.CSVWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

@Service
public class ExportService {

    private static final String[] ENTETES_TIERS =
            {"Matricule", "Libellé tiers", "Collectif", "Compte", "Déb. Ouv.", "Créd. Ouv.",
                    "Déb. Mvt", "Créd. Mvt", "Déb. Final", "Créd. Final"};

    private static final String[] ENTETES_COLLECTIF =
            {"Compte collectif", "Libellé collectif", "Matricule", "Libellé tiers", "Déb. Ouv.", "Créd. Ouv.",
                    "Déb. Mvt", "Créd. Mvt", "Déb. Final", "Créd. Final"};

    // ════════════════════════════════════════════════════════════════
    // EXCEL (Apache POI)
    // ════════════════════════════════════════════════════════════════

    public byte[] genererExcel(FiltreResponse resultats, String vue) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Balance auxiliaire");
            CellStyle styleEntete = creerStyleEntete(workbook);
            CellStyle styleTotal = creerStyleTotal(workbook);
            CellStyle styleNombre = creerStyleNombre(workbook);

            int ligneIdx = 0;

            if ("PAR_TIERS".equals(vue) && resultats.groupesTiers() != null) {
                ligneIdx = ecrireEntete(sheet, styleEntete, ligneIdx, ENTETES_TIERS);
                for (GroupeTiersDTO groupe : resultats.groupesTiers()) {
                    for (LigneBalanceDTO d : groupe.details()) {
                        Row row = sheet.createRow(ligneIdx++);
                        ecrireCelluleTexte(row, 0, groupe.matricule());
                        ecrireCelluleTexte(row, 1, groupe.libelleTiers());
                        ecrireCelluleTexte(row, 2, d.libelleCollectif());
                        ecrireCelluleTexte(row, 3, d.compteCollectif());
                        ecrireMontants(row, 4, styleNombre, d.soldeOuvertureDebit(), d.soldeOuvertureCredit(),
                                d.mouvementDebit(), d.mouvementCredit(), d.soldeFinalDebit(), d.soldeFinalCredit());
                    }
                    Row totalRow = sheet.createRow(ligneIdx++);
                    ecrireCelluleTexteStyle(totalRow, 0, "Total " + groupe.matricule(), styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 1, "", styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 2, "", styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 3, "", styleTotal);
                    LigneBalanceDTO t = groupe.total();
                    ecrireMontants(totalRow, 4, styleTotal, t.soldeOuvertureDebit(), t.soldeOuvertureCredit(),
                            t.mouvementDebit(), t.mouvementCredit(), t.soldeFinalDebit(), t.soldeFinalCredit());
                }
            } else if ("PAR_COLLECTIF".equals(vue) && resultats.groupesCollectif() != null) {
                ligneIdx = ecrireEntete(sheet, styleEntete, ligneIdx, ENTETES_COLLECTIF);
                for (GroupeCollectifDTO groupe : resultats.groupesCollectif()) {
                    for (LigneBalanceDTO l : groupe.lignes()) {
                        Row row = sheet.createRow(ligneIdx++);
                        ecrireCelluleTexte(row, 0, groupe.compteCollectif());
                        ecrireCelluleTexte(row, 1, groupe.libelleCollectif());
                        ecrireCelluleTexte(row, 2, l.matricule());
                        ecrireCelluleTexte(row, 3, l.libelleTiers());
                        ecrireMontants(row, 4, styleNombre, l.soldeOuvertureDebit(), l.soldeOuvertureCredit(),
                                l.mouvementDebit(), l.mouvementCredit(), l.soldeFinalDebit(), l.soldeFinalCredit());
                    }
                    Row totalRow = sheet.createRow(ligneIdx++);
                    ecrireCelluleTexteStyle(totalRow, 0, "Total " + groupe.compteCollectif(), styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 1, "", styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 2, "", styleTotal);
                    ecrireCelluleTexteStyle(totalRow, 3, "", styleTotal);
                    ecrireMontants(totalRow, 4, styleTotal,
                            groupe.totalOuvDebit(), groupe.totalOuvCredit(),
                            groupe.totalMvtDebit(), groupe.totalMvtCredit(),
                            groupe.totalFinDebit(), groupe.totalFinCredit());
                }
            } else {
                ligneIdx = ecrireEntete(sheet, styleEntete, ligneIdx, ENTETES_TIERS);
                for (LigneBalanceDTO d : resultats.lignes()) {
                    Row row = sheet.createRow(ligneIdx++);
                    ecrireCelluleTexte(row, 0, d.matricule());
                    ecrireCelluleTexte(row, 1, d.libelleTiers());
                    ecrireCelluleTexte(row, 2, d.libelleCollectif());
                    ecrireCelluleTexte(row, 3, d.compteCollectif());
                    ecrireMontants(row, 4, styleNombre, d.soldeOuvertureDebit(), d.soldeOuvertureCredit(),
                            d.mouvementDebit(), d.mouvementCredit(), d.soldeFinalDebit(), d.soldeFinalCredit());
                }
            }

            for (int i = 0; i < ENTETES_TIERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du fichier Excel", e);
        }
    }

    private int ecrireEntete(Sheet sheet, CellStyle style, int ligneIdx, String[] entetes) {
        Row row = sheet.createRow(ligneIdx++);
        for (int i = 0; i < entetes.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(entetes[i]);
            cell.setCellStyle(style);
        }
        return ligneIdx;
    }

    private void ecrireCelluleTexte(Row row, int col, String valeur) {
        row.createCell(col).setCellValue(valeur != null ? valeur : "");
    }

    private void ecrireCelluleTexteStyle(Row row, int col, String valeur, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(valeur != null ? valeur : "");
        cell.setCellStyle(style);
    }

    private void ecrireMontants(Row row, int colDepart, CellStyle style, BigDecimal... montants) {
        for (int i = 0; i < montants.length; i++) {
            Cell cell = row.createCell(colDepart + i);
            cell.setCellValue(montants[i] != null ? montants[i].doubleValue() : 0d);
            cell.setCellStyle(style);
        }
    }

    private CellStyle creerStyleEntete(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(new XSSFColor(new byte[]{0x1F, 0x38, 0x64}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle creerStyleTotal(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        DataFormat format = wb.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0"));
        return style;
    }

    private CellStyle creerStyleNombre(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        DataFormat format = wb.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0"));
        return style;
    }

    // ════════════════════════════════════════════════════════════════
    // CSV (OpenCSV)
    // ════════════════════════════════════════════════════════════════

    public byte[] genererCsv(FiltreResponse resultats, String vue) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            out.write(0xEF); out.write(0xBB); out.write(0xBF); // BOM UTF-8 (Excel)

            try (Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                 CSVWriter csv = new CSVWriter(writer,
                         ';',
                         CSVWriter.DEFAULT_QUOTE_CHARACTER,
                         CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                         CSVWriter.DEFAULT_LINE_END)) {

                if ("PAR_TIERS".equals(vue) && resultats.groupesTiers() != null) {
                    csv.writeNext(ENTETES_TIERS);
                    for (GroupeTiersDTO groupe : resultats.groupesTiers()) {
                        for (LigneBalanceDTO d : groupe.details()) {
                            csv.writeNext(new String[]{
                                    groupe.matricule(), groupe.libelleTiers(),
                                    d.libelleCollectif(), d.compteCollectif(),
                                    fmt(d.soldeOuvertureDebit()), fmt(d.soldeOuvertureCredit()),
                                    fmt(d.mouvementDebit()), fmt(d.mouvementCredit()),
                                    fmt(d.soldeFinalDebit()), fmt(d.soldeFinalCredit())
                            });
                        }
                        LigneBalanceDTO t = groupe.total();
                        csv.writeNext(new String[]{
                                "Total " + groupe.matricule(), "", "", "",
                                fmt(t.soldeOuvertureDebit()), fmt(t.soldeOuvertureCredit()),
                                fmt(t.mouvementDebit()), fmt(t.mouvementCredit()),
                                fmt(t.soldeFinalDebit()), fmt(t.soldeFinalCredit())
                        });
                    }
                } else if ("PAR_COLLECTIF".equals(vue) && resultats.groupesCollectif() != null) {
                    csv.writeNext(ENTETES_COLLECTIF);
                    for (GroupeCollectifDTO groupe : resultats.groupesCollectif()) {
                        for (LigneBalanceDTO l : groupe.lignes()) {
                            csv.writeNext(new String[]{
                                    groupe.compteCollectif(), groupe.libelleCollectif(),
                                    l.matricule(), l.libelleTiers(),
                                    fmt(l.soldeOuvertureDebit()), fmt(l.soldeOuvertureCredit()),
                                    fmt(l.mouvementDebit()), fmt(l.mouvementCredit()),
                                    fmt(l.soldeFinalDebit()), fmt(l.soldeFinalCredit())
                            });
                        }
                        csv.writeNext(new String[]{
                                "Total " + groupe.compteCollectif(), "", "", "",
                                fmt(groupe.totalOuvDebit()), fmt(groupe.totalOuvCredit()),
                                fmt(groupe.totalMvtDebit()), fmt(groupe.totalMvtCredit()),
                                fmt(groupe.totalFinDebit()), fmt(groupe.totalFinCredit())
                        });
                    }
                } else {
                    csv.writeNext(ENTETES_TIERS);
                    for (LigneBalanceDTO d : resultats.lignes()) {
                        csv.writeNext(new String[]{
                                d.matricule(), d.libelleTiers(), d.libelleCollectif(), d.compteCollectif(),
                                fmt(d.soldeOuvertureDebit()), fmt(d.soldeOuvertureCredit()),
                                fmt(d.mouvementDebit()), fmt(d.mouvementCredit()),
                                fmt(d.soldeFinalDebit()), fmt(d.soldeFinalCredit())
                        });
                    }
                }
            }

            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du fichier CSV", e);
        }
    }

    private String fmt(BigDecimal montant) {
        return montant != null ? montant.toPlainString() : "0";
    }

    // ════════════════════════════════════════════════════════════════
    // PDF (OpenPDF 2.0.3)
    // ════════════════════════════════════════════════════════════════

    public byte[] genererPdf(FiltreResponse resultats, String vue) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
            PdfWriter.getInstance(document, out);
            document.open();

            com.lowagie.text.Font titreFont =
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 16, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font groupeFont =
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font enteteFont =
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 8, com.lowagie.text.Font.BOLD, Color.WHITE);
            com.lowagie.text.Font celluleFont =
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 8, com.lowagie.text.Font.NORMAL);
            com.lowagie.text.Font totalFont =
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 8, com.lowagie.text.Font.BOLD);

            document.add(new Paragraph("Résultats du filtrage - Balance auxiliaire", titreFont));
            document.add(new Paragraph(" "));
            document.add(new Paragraph(resultats.totalElements() + " ligne(s) trouvée(s)", celluleFont));
            document.add(new Paragraph(" "));

            if ("PAR_TIERS".equals(vue) && resultats.groupesTiers() != null) {
                for (GroupeTiersDTO groupe : resultats.groupesTiers()) {
                    document.add(new Paragraph(
                            groupe.matricule() + " - " + nonNull(groupe.libelleTiers()), groupeFont));
                    PdfPTable table = creerTablePdf(
                            new String[]{"Collectif", "Compte", "Déb. Ouv.", "Créd. Ouv.", "Déb. Mvt", "Créd. Mvt", "Déb. Final", "Créd. Final"},
                            enteteFont);
                    for (LigneBalanceDTO d : groupe.details()) {
                        ajouterLignePdf(table, celluleFont,
                                nonNull(d.libelleCollectif()), nonNull(d.compteCollectif()),
                                fmt(d.soldeOuvertureDebit()), fmt(d.soldeOuvertureCredit()),
                                fmt(d.mouvementDebit()), fmt(d.mouvementCredit()),
                                fmt(d.soldeFinalDebit()), fmt(d.soldeFinalCredit()));
                    }
                    LigneBalanceDTO t = groupe.total();
                    ajouterLignePdf(table, totalFont, "Total", "",
                            fmt(t.soldeOuvertureDebit()), fmt(t.soldeOuvertureCredit()),
                            fmt(t.mouvementDebit()), fmt(t.mouvementCredit()),
                            fmt(t.soldeFinalDebit()), fmt(t.soldeFinalCredit()));
                    document.add(table);
                    document.add(new Paragraph(" "));
                }
            } else if ("PAR_COLLECTIF".equals(vue) && resultats.groupesCollectif() != null) {
                for (GroupeCollectifDTO groupe : resultats.groupesCollectif()) {
                    document.add(new Paragraph(
                            groupe.compteCollectif() + " - " + nonNull(groupe.libelleCollectif()), groupeFont));
                    PdfPTable table = creerTablePdf(
                            new String[]{"Matricule", "Libellé tiers", "Déb. Ouv.", "Créd. Ouv.", "Déb. Mvt", "Créd. Mvt", "Déb. Final", "Créd. Final"},
                            enteteFont);
                    for (LigneBalanceDTO l : groupe.lignes()) {
                        ajouterLignePdf(table, celluleFont,
                                nonNull(l.matricule()), nonNull(l.libelleTiers()),
                                fmt(l.soldeOuvertureDebit()), fmt(l.soldeOuvertureCredit()),
                                fmt(l.mouvementDebit()), fmt(l.mouvementCredit()),
                                fmt(l.soldeFinalDebit()), fmt(l.soldeFinalCredit()));
                    }
                    ajouterLignePdf(table, totalFont, "Total", "",
                            fmt(groupe.totalOuvDebit()), fmt(groupe.totalOuvCredit()),
                            fmt(groupe.totalMvtDebit()), fmt(groupe.totalMvtCredit()),
                            fmt(groupe.totalFinDebit()), fmt(groupe.totalFinCredit()));
                    document.add(table);
                    document.add(new Paragraph(" "));
                }
            } else {
                PdfPTable table = creerTablePdf(ENTETES_TIERS, enteteFont);
                for (LigneBalanceDTO d : resultats.lignes()) {
                    ajouterLignePdf(table, celluleFont,
                            nonNull(d.matricule()), nonNull(d.libelleTiers()),
                            nonNull(d.libelleCollectif()), nonNull(d.compteCollectif()),
                            fmt(d.soldeOuvertureDebit()), fmt(d.soldeOuvertureCredit()),
                            fmt(d.mouvementDebit()), fmt(d.mouvementCredit()),
                            fmt(d.soldeFinalDebit()), fmt(d.soldeFinalCredit()));
                }
                document.add(table);
            }

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du fichier PDF", e);
        }
    }

    private PdfPTable creerTablePdf(String[] entetes, com.lowagie.text.Font enteteFont) {
        PdfPTable table = new PdfPTable(entetes.length);
        try {
            table.setWidthPercentage(100);
        } catch (Exception ignored) {}
        for (String entete : entetes) {
            PdfPCell cell = new PdfPCell(new Phrase(entete, enteteFont));
            cell.setBackgroundColor(new Color(0x1F, 0x38, 0x64));
            cell.setPadding(4);
            table.addCell(cell);
        }
        return table;
    }

    private void ajouterLignePdf(PdfPTable table, com.lowagie.text.Font font, String... valeurs) {
        for (String v : valeurs) {
            PdfPCell cell = new PdfPCell(new Phrase(v, font));
            cell.setPadding(3);
            table.addCell(cell);
        }
    }

    private String nonNull(String valeur) {
        return valeur != null ? valeur : "";
    }
}