package com.unimanager.ejb.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Ligne du bulletin / relevé (alimente JasperReports : propriétés JavaBean). */
@Getter
@AllArgsConstructor
public class LigneBulletin {
    private final String ue;
    private final String matiere;
    private final String coefficient;
    private final String note;
    private final String moyenneUe;
    private final String credits;
}
