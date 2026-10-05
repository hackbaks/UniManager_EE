package com.unimanager.ejb.entity;

public enum Sexe {
    M("Masculin"), F("Féminin");

    private final String libelle;

    Sexe(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
