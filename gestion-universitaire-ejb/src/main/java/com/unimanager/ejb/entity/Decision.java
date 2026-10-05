package com.unimanager.ejb.entity;

/** Décision du jury. INCOMPLET n'existe que dans les simulations (jamais persisté). */
public enum Decision {
    ADMIS("Admis"),
    ADMIS_AVEC_DETTE("Admis avec dette"),
    AJOURNE("Ajourné"),
    REDOUBLE("Redouble"),
    INCOMPLET("Incomplet");

    private final String libelle;

    Decision(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Admis ou admis avec dette : l'étudiant passe en classe supérieure. */
    public boolean isReussite() {
        return this == ADMIS || this == ADMIS_AVEC_DETTE;
    }
}
