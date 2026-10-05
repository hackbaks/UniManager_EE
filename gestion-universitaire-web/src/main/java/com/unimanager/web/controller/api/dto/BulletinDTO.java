package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Bulletin;

import java.math.BigDecimal;

public class BulletinDTO {
    public Long id;
    public Long etudiantId;
    public String matricule;
    public String classe;
    public String anneeAcademique;
    public BigDecimal moyenneGenerale;
    public int creditsValides;
    public int creditsTotal;
    public String mention;
    public String decision;
    public int rang;
    public int effectif;

    public static BulletinDTO from(Bulletin b) {
        BulletinDTO d = new BulletinDTO();
        d.id = b.getId();
        d.etudiantId = b.getEtudiant().getId();
        d.matricule = b.getEtudiant().getMatricule();
        d.classe = b.getClasse().getCode();
        d.anneeAcademique = b.getAnneeAcademique();
        d.moyenneGenerale = b.getMoyenneGenerale();
        d.creditsValides = b.getCreditsValides();
        d.creditsTotal = b.getCreditsTotal();
        d.mention = b.getMention();
        d.decision = b.getDecision().name();
        d.rang = b.getRang();
        d.effectif = b.getEffectif();
        return d;
    }
}
