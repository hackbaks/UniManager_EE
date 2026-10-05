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
    public String sexe;
    public String adresse;
    public boolean archive;
    public boolean photo;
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
        d.sexe = e.getSexe() == null ? null : e.getSexe().name();
        d.adresse = e.getAdresse();
        d.archive = e.isArchive();
        d.photo = e.isPhoto();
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
        e.setAdresse(adresse);
        try {
            e.setSexe(sexe == null ? null : com.unimanager.ejb.entity.Sexe.valueOf(sexe));
        } catch (IllegalArgumentException ex) {
            throw new jakarta.ws.rs.BadRequestException("sexe invalide (M ou F)");
        }
        e.setDateNaissance(dateNaissance);
        return e;
    }
}
