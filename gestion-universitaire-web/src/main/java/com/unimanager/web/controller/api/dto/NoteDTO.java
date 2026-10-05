package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Note;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Sert à la fois de corps de requête (matiereId, etudiantId, valeur) et de réponse. */
public class NoteDTO {
    public Long id;
    public Long etudiantId;
    public Long matiereId;
    public String matiere;
    public String anneeAcademique;
    /** NORMALE (défaut) ou RATTRAPAGE */
    public String session;
    public boolean valide;
    public BigDecimal valeur;
    public String saisiePar;
    public LocalDateTime dateSaisie;

    public static NoteDTO from(Note n) {
        NoteDTO d = new NoteDTO();
        d.id = n.getId();
        d.etudiantId = n.getEtudiant().getId();
        d.matiereId = n.getMatiere().getId();
        d.matiere = n.getMatiere().getCode() + " — " + n.getMatiere().getIntitule();
        d.anneeAcademique = n.getAnneeAcademique();
        d.session = n.getSession().name();
        d.valide = n.isValide();
        d.valeur = n.getValeur();
        d.saisiePar = n.getSaisiePar();
        d.dateSaisie = n.getDateSaisie();
        return d;
    }
}
