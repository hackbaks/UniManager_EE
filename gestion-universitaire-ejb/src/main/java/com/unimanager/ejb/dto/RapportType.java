package com.unimanager.ejb.dto;

import com.unimanager.ejb.security.Roles;

/** Rapports disponibles et profils autorisés à les consulter. */
public enum RapportType {
    INSCRITS("Liste des étudiants inscrits", true, Roles.SCOLARITE, Roles.DIRECTEUR, Roles.ADMIN),
    NON_INSCRITS("Liste des étudiants non inscrits", false, Roles.SCOLARITE, Roles.DIRECTEUR, Roles.ADMIN),
    DEBITEURS("Liste des étudiants débiteurs", true, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN),
    REUSSITE_CLASSE("Taux de réussite par classe", false, Roles.DIRECTEUR, Roles.ADMIN),
    REUSSITE_FILIERE("Taux de réussite par filière", false, Roles.DIRECTEUR, Roles.ADMIN),
    RECETTES("Recettes financières", false, Roles.COMPTABLE, Roles.DIRECTEUR, Roles.ADMIN);

    private final String libelle;
    private final boolean filtreClasse;
    private final String[] roles;

    RapportType(String libelle, boolean filtreClasse, String... roles) {
        this.libelle = libelle;
        this.filtreClasse = filtreClasse;
        this.roles = roles;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Le rapport peut être restreint à une classe. */
    public boolean isFiltreClasse() {
        return filtreClasse;
    }

    public String[] getRoles() {
        return roles.clone();
    }
}
