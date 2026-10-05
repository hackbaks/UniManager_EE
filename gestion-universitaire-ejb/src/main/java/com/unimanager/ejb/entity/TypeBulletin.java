package com.unimanager.ejb.entity;

public enum TypeBulletin {
    SEMESTRIEL("Bulletin semestriel"), ANNUEL("Bulletin annuel");

    private final String libelle;

    TypeBulletin(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
