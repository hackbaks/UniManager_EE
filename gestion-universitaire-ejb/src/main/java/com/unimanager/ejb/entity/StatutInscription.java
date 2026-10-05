package com.unimanager.ejb.entity;

public enum StatutInscription {
    EN_ATTENTE("En attente de validation"), VALIDEE("Validée");

    private final String libelle;

    StatutInscription(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
