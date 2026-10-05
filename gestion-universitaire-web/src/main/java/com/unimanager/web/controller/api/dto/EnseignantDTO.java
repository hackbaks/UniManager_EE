package com.unimanager.web.controller.api.dto;

import com.unimanager.ejb.entity.Enseignant;

public class EnseignantDTO {
    public Long id;
    public String nomComplet;
    public String email;
    public String telephone;
    public String specialite;
    public String login;

    public static EnseignantDTO from(Enseignant e) {
        EnseignantDTO d = new EnseignantDTO();
        d.id = e.getId();
        d.nomComplet = e.getNomComplet();
        d.email = e.getEmail();
        d.telephone = e.getTelephone();
        d.specialite = e.getSpecialite();
        d.login = e.getUtilisateur() == null ? null : e.getUtilisateur().getLogin();
        return d;
    }
}
