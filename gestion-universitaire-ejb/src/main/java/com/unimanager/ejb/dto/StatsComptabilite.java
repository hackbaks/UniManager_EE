package com.unimanager.ejb.dto;

import lombok.Value;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

@Value
public class StatsComptabilite implements Serializable {
    private static final long serialVersionUID = 1L;
    String anneeAcademique;
    BigDecimal montantEncaisse;
    BigDecimal montantAttendu;
    BigDecimal resteAPayer;
    long nbDebiteurs;
    long nbPaiements;
    /** "2026-10" -> montant encaissé */
    Map<String, BigDecimal> recettesParMois;
    /** SCOLARITE / INSCRIPTION / AUTRE -> montant */
    Map<String, BigDecimal> recettesParMotif;
}
