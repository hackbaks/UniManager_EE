package com.unimanager.ejb;

import com.unimanager.ejb.calcul.Reussite;
import com.unimanager.ejb.report.TableExport;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TableExportTest {

    private static final List<String> COLS = List.of("Matricule", "Étudiant", "Reste");
    private static final List<List<String>> LIGNES = List.of(
            List.of("ETU1", "Élodie Hounkpatin", "150 000"), List.of("ETU2", "Marc Dossou", "0"));

    @Test
    void exportExcel() throws Exception {
        byte[] data = TableExport.xlsx("Débiteurs 2026-2027", COLS, LIGNES);
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            assertEquals("Matricule", wb.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("Élodie Hounkpatin", wb.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
            assertEquals(3, wb.getSheetAt(0).getPhysicalNumberOfRows());
        }
    }

    @Test
    void exportPdf() {
        byte[] pdf = TableExport.pdf("Débiteurs", "UniManager — 2026-2027", COLS, LIGNES);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        assertTrue(pdf.length > 800);
    }

    @Test
    void formatMontant() {
        assertEquals("500 000", TableExport.montant(new BigDecimal("500000")));
        assertEquals("0", TableExport.montant(null));
    }

    @Test
    void tauxDeReussiteVideEstZero() {
        assertEquals(0.0, Reussite.global(List.of()).getTaux());
    }
}
