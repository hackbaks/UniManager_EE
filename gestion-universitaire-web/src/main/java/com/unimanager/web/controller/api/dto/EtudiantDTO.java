package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Etudiant;

import java.time.LocalDate;

public class EtudiantDTO {
    public Long id;
    public String matricule;
    public String nom;
    public String prenom;
    public String email;
    public String telephone;
    public LocalDate dateNaissance;
    public String statut;
    public String classe;

    public static EtudiantDTO from(Etudiant e) {
        EtudiantDTO d = new EtudiantDTO();
        d.id = e.getId();
        d.matricule = e.getMatricule();
        d.nom = e.getNom();
        d.prenom = e.getPrenom();
        d.email = e.getEmail();
        d.telephone = e.getTelephone();
        d.dateNaissance = e.getDateNaissance();
        d.statut = e.getStatut().name();
        d.classe = e.getClasse() == null ? null : e.getClasse().getCode();
        return d;
    }

    public Etudiant toEntity() {
        Etudiant e = new Etudiant();
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setEmail(email);
        e.setTelephone(telephone);
        e.setDateNaissance(dateNaissance);
        return e;
    }
}
