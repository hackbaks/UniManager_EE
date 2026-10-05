package com.unimanager.ejb.dto;

import lombok.Value;

import java.io.Serializable;

@Value
public class StatsAdmin implements Serializable {
    private static final long serialVersionUID = 1L;
    String anneeAcademique;
    long nbEtudiants;
    long nbEnseignants;
    long nbUtilisateurs;
    long nbInscriptions;
    long nbInscriptionsEnAttente;
}
