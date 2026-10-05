package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Paiement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Corps de requête : etudiantId, montant, motif, mode. Réponse : tous les champs. */
public class PaiementDTO {
    public Long id;
    public String reference;
    public Long etudiantId;
    public String matricule;
    public String anneeAcademique;
    public BigDecimal montant;
    /** numéro du versement (1, 2, 3...) */
    public int tranche;
    public boolean annule;
    public String motifAnnulation;
    public String motif;
    public String mode;
    public LocalDateTime datePaiement;
    public String enregistrePar;

    public static PaiementDTO from(Paiement p) {
        PaiementDTO d = new PaiementDTO();
        d.id = p.getId();
        d.reference = p.getReference();
        d.etudiantId = p.getEtudiant().getId();
        d.matricule = p.getEtudiant().getMatricule();
        d.anneeAcademique = p.getAnneeAcademique();
        d.montant = p.getMontant();
        d.tranche = p.getTranche();
        d.annule = p.isAnnule();
        d.motifAnnulation = p.getMotifAnnulation();
        d.motif = p.getMotif().name();
        d.mode = p.getMode().name();
        d.datePaiement = p.getDatePaiement();
        d.enregistrePar = p.getEnregistrePar();
        return d;
    }
}
