package com.unimanager.ejb.dto;

import com.unimanager.ejb.calcul.Reussite;
import lombok.Value;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Value
public class StatsDirection implements Serializable {
    private static final long serialVersionUID = 1L;
    String anneeAcademique;
    long nbResultats;
    long nbReussites;
    /** pourcentage, 0 si aucun résultat */
    double tauxReussite;
    /** filières triées par taux de réussite décroissant */
    List<Reussite.Stat> classementFilieres;
    /** libellé du niveau -> effectif (inscriptions validées) */
    Map<String, Long> effectifsParNiveau;
}
