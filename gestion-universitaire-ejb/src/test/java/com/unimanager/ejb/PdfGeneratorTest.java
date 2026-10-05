package com.unimanager.ejb;

import com.unimanager.ejb.dto.LigneBulletin;
import com.unimanager.ejb.report.PdfGenerator;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfGeneratorTest {

    @Test
    void genereUnBulletinPdfAvecAccents() {
        Map<String, Object> p = new HashMap<>();
        p.put("universite", "UniManager University");
        p.put("titre", "BULLETIN DE NOTES");
        p.put("etudiantNom", "Élodie Hounkpatin");
        p.put("matricule", "ETU202500001");
        p.put("classe", "Licence 1 Informatique");
        p.put("annee", "2025-2026");
        p.put("moyenne", "13.25");
        p.put("mention", "Assez Bien");
        p.put("decision", "ADMIS");
        p.put("rang", "2 / 30");
        p.put("credits", "30 / 30");
        p.put("dateEdition", "05/10/2026");
        p.put("signataire", "Le Directeur des Études");
        List<LigneBulletin> lignes = List.of(
                new LigneBulletin("UE1 Programmation", "Algorithmique", "2.0", "14.00", "13.50", "6"),
                new LigneBulletin("UE1 Programmation", "Java EE", "1.0", "12.50", "13.50", "6"));

        byte[] pdf = PdfGenerator.bulletin(p, lignes);

        assertTrue(pdf.length > 1000);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void genereUnRecuPdf() {
        Map<String, Object> p = new HashMap<>();
        for (String k : new String[]{"universite", "reference", "date", "etudiantNom", "matricule", "motif", "mode",
                "montant", "tranche", "montantTotal", "devise", "annee", "totalPaye", "solde", "caissier"}) {
            p.put(k, k + " é");
        }
        byte[] pdf = PdfGenerator.recu(p);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }
}
