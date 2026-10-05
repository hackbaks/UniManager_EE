package com.unimanager.ejb.security;

/** Codes de rôles (identiques aux rôles Elytron / web.xml). */
public final class Roles {
    public static final String ADMIN = "ADMIN";
    public static final String SCOLARITE = "SCOLARITE";
    public static final String COMPTABLE = "COMPTABLE";
    public static final String ENSEIGNANT = "ENSEIGNANT";
    public static final String ETUDIANT = "ETUDIANT";
    public static final String DIRECTEUR = "DIRECTEUR";

    public static final String[] TOUS = {ADMIN, SCOLARITE, COMPTABLE, ENSEIGNANT, ETUDIANT, DIRECTEUR};

    private Roles() {
    }
}
