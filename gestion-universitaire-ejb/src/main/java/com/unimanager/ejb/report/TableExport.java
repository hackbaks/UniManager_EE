package com.unimanager.ejb.report;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/** Exports tabulaires génériques : Excel (Apache POI) et PDF (OpenPDF). Sans dépendance au conteneur. */
public final class TableExport {

    private TableExport() {
    }

    public static byte[] xlsx(String titre, List<String> colonnes, List<List<String>> lignes) {
        try (Workbook wb = new XSSFWorkbook()) {
            String nom = titre.replaceAll("[\\\\/?*\\[\\]:]", " ");
            Sheet sheet = wb.createSheet(nom.length() > 31 ? nom.substring(0, 31) : nom);
            org.apache.poi.ss.usermodel.Font gras = wb.createFont();
            gras.setBold(true);
            CellStyle entete = wb.createCellStyle();
            entete.setFont(gras);
            entete.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            entete.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Row h = sheet.createRow(0);
            for (int c = 0; c < colonnes.size(); c++) {
                Cell cell = h.createCell(c);
                cell.setCellValue(colonnes.get(c));
                cell.setCellStyle(entete);
            }
            int r = 1;
            for (List<String> ligne : lignes) {
                Row row = sheet.createRow(r++);
                for (int c = 0; c < ligne.size(); c++) {
                    row.createCell(c).setCellValue(ligne.get(c) == null ? "" : ligne.get(c));
                }
            }
            for (int c = 0; c < colonnes.size(); c++) {
                sheet.autoSizeColumn(c);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Export Excel impossible", e);
        }
    }

    public static byte[] pdf(String titre, String sousTitre, List<String> colonnes, List<List<String>> lignes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            Paragraph p = new Paragraph(titre, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15));
            p.setAlignment(Element.ALIGN_CENTER);
            doc.add(p);
            Paragraph sp = new Paragraph(sousTitre, FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY));
            sp.setAlignment(Element.ALIGN_CENTER);
            sp.setSpacingAfter(10);
            doc.add(sp);

            PdfPTable table = new PdfPTable(colonnes.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            Font fh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font fc = FontFactory.getFont(FontFactory.HELVETICA, 8);
            for (String c : colonnes) {
                PdfPCell cell = new PdfPCell(new Phrase(c, fh));
                cell.setBackgroundColor(new Color(220, 224, 230));
                cell.setPadding(4);
                table.addCell(cell);
            }
            for (List<String> ligne : lignes) {
                for (String v : ligne) {
                    PdfPCell cell = new PdfPCell(new Phrase(v == null ? "" : v, fc));
                    cell.setPadding(3);
                    table.addCell(cell);
                }
            }
            doc.add(table);
            doc.add(new Paragraph(lignes.size() + " ligne(s)", FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY)));
        } catch (DocumentException e) {
            throw new IllegalStateException("Export PDF impossible", e);
        } finally {
            doc.close();
        }
        return out.toByteArray();
    }

    /** 1 250 000 */
    public static String montant(BigDecimal v) {
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        s.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.##", s).format(v == null ? BigDecimal.ZERO : v);
    }
}
