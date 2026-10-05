package com.unimanager.ejb.dto;

import lombok.Value;

import java.io.Serializable;
import java.util.List;

/** Rapport tabulaire générique (affichage, export PDF et Excel). */
@Value
public class Rapport implements Serializable {
    private static final long serialVersionUID = 1L;
    RapportType type;
    String titre;
    List<String> colonnes;
    List<List<String>> lignes;
}
