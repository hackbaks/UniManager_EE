package com.unimanager.ejb;

import com.unimanager.ejb.calcul.MoyenneCalculator;
import com.unimanager.ejb.calcul.MoyenneCalculator.MatiereInput;
import com.unimanager.ejb.calcul.MoyenneCalculator.Resultat;
import com.unimanager.ejb.calcul.MoyenneCalculator.UeInput;
import com.unimanager.ejb.entity.Decision;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoyenneCalculatorTest {

    private static final BigDecimal SEUIL = BigDecimal.TEN;

    private static MatiereInput m(String code, String coef, String note) {
        return new MatiereInput(code, code, new BigDecimal(coef), note == null ? null : new BigDecimal(note));
    }

    @Test
    void moyenneUeEtGeneralePonderees() {
        // UE1 (4 crédits) : (14*2 + 8*1) / 3 = 12.00 ; UE2 (2 crédits) : 6.00
        List<UeInput> ues = List.of(
                new UeInput("UE1", "Informatique", 4, List.of(m("A", "2", "14"), m("B", "1", "8"))),
                new UeInput("UE2", "Maths", 2, List.of(m("C", "1", "6"))));
        Resultat r = MoyenneCalculator.calculer(ues, SEUIL);

        assertTrue(r.isComplet());
        assertEquals(new BigDecimal("12.00"), r.getUes().get(0).getMoyenne());
        assertTrue(r.getUes().get(0).isValidee());
        assertEquals(new BigDecimal("6.00"), r.getUes().get(1).getMoyenne());
        assertFalse(r.getUes().get(1).isValidee());
        // (12*4 + 6*2) / 6 = 10.00
        assertEquals(new BigDecimal("10.00"), r.getMoyenneGenerale());
        assertEquals(4, r.getCreditsValides());
        assertEquals(6, r.getCreditsTotal());
        // moyenne 10 mais seulement 4/6 crédits (66 % < 75 %) : redouble
        assertEquals(Decision.REDOUBLE, r.getDecision());
        assertEquals("Passable", r.getMention());
    }

    @Test
    void admisQuandTousLesCreditsSontValides() {
        Resultat r = MoyenneCalculator.calculer(List.of(
                new UeInput("UE1", "X", 3, List.of(m("A", "1", "12"))),
                new UeInput("UE2", "Y", 3, List.of(m("B", "1", "15")))), SEUIL);
        assertEquals(Decision.ADMIS, r.getDecision());
        assertEquals(new BigDecimal("13.50"), r.getMoyenneGenerale());
        assertEquals("Assez Bien", r.getMention());
    }

    @Test
    void admisAvecDetteQuandMoyenneOkEtCreditsSuffisants() {
        // UE1 (3 crédits) 12 validée, UE2 (1 crédit) 6 non validée : moyenne (36+6)/4 = 10.50, crédits 3/4 = 75 %
        Resultat r = MoyenneCalculator.calculer(List.of(
                new UeInput("UE1", "X", 3, List.of(m("A", "1", "12"))),
                new UeInput("UE2", "Y", 1, List.of(m("B", "1", "6")))), SEUIL);
        assertEquals(new BigDecimal("10.50"), r.getMoyenneGenerale());
        assertEquals(Decision.ADMIS_AVEC_DETTE, r.getDecision());
    }

    @Test
    void redoubleOuAjourneSousLeSeuil() {
        assertEquals(Decision.REDOUBLE, decision("8.00"));
        assertEquals(Decision.REDOUBLE, decision("9.99"));
        assertEquals(Decision.AJOURNE, decision("7.99"));
    }

    private static Decision decision(String note) {
        return MoyenneCalculator.calculer(
                List.of(new UeInput("UE1", "X", 3, List.of(m("A", "1", note)))), SEUIL).getDecision();
    }

    @Test
    void reglesParametrables() {
        MoyenneCalculator.Regles stricte = new MoyenneCalculator.Regles(new BigDecimal("12"), new BigDecimal("10"), 100);
        assertEquals(Decision.REDOUBLE, MoyenneCalculator.decider(new BigDecimal("11"), 3, 3, stricte));
        assertEquals(Decision.AJOURNE, MoyenneCalculator.decider(new BigDecimal("9"), 3, 3, stricte));
        assertEquals(Decision.REDOUBLE, MoyenneCalculator.decider(new BigDecimal("13"), 5, 6, stricte));
    }

    @Test
    void ajourneSousLeSeuil() {
        Resultat r = MoyenneCalculator.calculer(
                List.of(new UeInput("UE1", "X", 3, List.of(m("A", "1", "9.99")))), SEUIL);
        assertEquals(Decision.REDOUBLE, r.getDecision());
        assertEquals("Insuffisant", r.getMention());
    }

    @Test
    void noteManquanteRendLeResultatIncomplet() {
        Resultat r = MoyenneCalculator.calculer(
                List.of(new UeInput("UE1", "X", 3, List.of(m("A", "1", "15"), m("B", "1", null)))), SEUIL);
        assertFalse(r.isComplet());
        assertNull(r.getMoyenneGenerale());
        assertNull(r.getUes().get(0).getMoyenne());
        assertEquals(Decision.INCOMPLET, r.getDecision());
    }

    @Test
    void aucuneUeEstIncomplet() {
        assertEquals(Decision.INCOMPLET, MoyenneCalculator.calculer(List.of(), SEUIL).getDecision());
    }

    @Test
    void mentions() {
        assertEquals("Très Bien", MoyenneCalculator.mention(new BigDecimal("16.00")));
        assertEquals("Bien", MoyenneCalculator.mention(new BigDecimal("14.00")));
        assertEquals("Assez Bien", MoyenneCalculator.mention(new BigDecimal("12.50")));
        assertEquals("Passable", MoyenneCalculator.mention(new BigDecimal("10.00")));
        assertEquals("Insuffisant", MoyenneCalculator.mention(new BigDecimal("9.99")));
    }
}
