package com.unimanager.ejb.dto;

import lombok.Value;

import java.io.Serializable;
import java.math.BigDecimal;

@Value
public class Statistiques implements Serializable {
    private static final long serialVersionUID = 1L;

    String anneeAcademique;
    long nbEtudiants;
    long nbInscrits;
    long nbDossiersEnAttente;
    long nbBulletins;
    long nbAdmis;
    /** en pourcentage, 0 si aucun bulletin */
    double tauxReussite;
    BigDecimal montantEncaisse;
    BigDecimal montantAttendu;
}
