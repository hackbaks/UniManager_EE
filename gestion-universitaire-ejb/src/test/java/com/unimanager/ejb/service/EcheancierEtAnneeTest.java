package com.unimanager.ejb.service;

import com.unimanager.ejb.entity.EcheancePrevue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EcheancierEtAnneeTest {

    private static EcheancePrevue tranche(int n, LocalDate date, String montant) {
        EcheancePrevue e = new EcheancePrevue();
        e.setNumero(n);
        e.setDateLimite(date);
        e.setMontant(new BigDecimal(montant));
        return e;
    }

    private final LocalDate hier = LocalDate.now().minusDays(1);
    private final LocalDate demain = LocalDate.now().plusDays(1);

    @Test
    void etatDesTranchesSelonLesVersements() {
        List<EcheancePrevue> plan = List.of(tranche(1, hier.minusMonths(1), "200000"), tranche(2, hier, "150000"), tranche(3, demain, "150000"));
        var lignes = PaiementService.suivre(plan, new BigDecimal("200000"));
        assertEquals("PAYEE", lignes.get(0).getStatut());
        assertEquals("EN_RETARD", lignes.get(1).getStatut());
        assertEquals("A_VENIR", lignes.get(2).getStatut());
        assertEquals(new BigDecimal("350000"), lignes.get(1).getCumulPrevu());
    }

    @Test
    void uneAvanceCouvreLesTranchesSuivantes() {
        List<EcheancePrevue> plan = List.of(tranche(1, hier, "100000"), tranche(2, demain, "100000"));
        var lignes = PaiementService.suivre(plan, new BigDecimal("150000"));
        assertEquals("PAYEE", lignes.get(0).getStatut());
        assertEquals("A_VENIR", lignes.get(1).getStatut());
    }

    @Test
    void montantEnRetard() {
        List<EcheancePrevue> plan = List.of(tranche(1, hier.minusMonths(1), "200000"), tranche(2, hier, "150000"), tranche(3, demain, "150000"));
        assertEquals(new BigDecimal("150000"), PaiementService.montantEnRetard(plan, new BigDecimal("200000")));
        assertEquals(BigDecimal.ZERO, PaiementService.montantEnRetard(plan, new BigDecimal("350000")));
        assertEquals(new BigDecimal("350000"), PaiementService.montantEnRetard(plan, BigDecimal.ZERO));
        assertEquals(BigDecimal.ZERO, PaiementService.montantEnRetard(List.of(), BigDecimal.ZERO));
    }

    @Test
    void anneeSuivante() {
        assertEquals("2027-2028", AnneeService.anneeSuivante("2026-2027"));
        assertEquals("2100-2101", AnneeService.anneeSuivante("2099-2100"));
    }
}
