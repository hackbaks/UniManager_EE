package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Inscription;

import java.math.BigDecimal;

/** Corps de requête : etudiantId, classeId, type (INSCRIPTION ou REINSCRIPTION). */
public class InscriptionDTO {
    public Long id;
    public Long etudiantId;
    public String matricule;
    public Long classeId;
    public String classe;
    public String anneeAcademique;
    public String type;
    public String statut;
    public BigDecimal fraisTotal;

    public static InscriptionDTO from(Inscription i) {
        InscriptionDTO d = new InscriptionDTO();
        d.id = i.getId();
        d.etudiantId = i.getEtudiant().getId();
        d.matricule = i.getEtudiant().getMatricule();
        d.classeId = i.getClasse().getId();
        d.classe = i.getClasse().getCode();
        d.anneeAcademique = i.getAnneeAcademique();
        d.type = i.getType().name();
        d.statut = i.getStatut().name();
        d.fraisTotal = i.getFraisTotal();
        return d;
    }
}
