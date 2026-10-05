package com.unimanager.ejb.dto;

import com.unimanager.ejb.calcul.MoyenneCalculator;
import com.unimanager.ejb.entity.Etudiant;
import lombok.Value;

/** Résultat calculé (non persisté) d'un étudiant avec son rang dans la classe. */
@Value
public class ResultatEtudiant {
    Etudiant etudiant;
    MoyenneCalculator.Resultat calcul;
    /** 0 si résultat incomplet */
    int rang;
    int effectif;
}
