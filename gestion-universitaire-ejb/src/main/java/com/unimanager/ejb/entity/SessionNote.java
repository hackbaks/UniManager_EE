package com.unimanager.ejb.entity;

/** Session d'examen : normale ou rattrapage. */
public enum SessionNote {
    NORMALE("Session normale"), RATTRAPAGE("Session de rattrapage");

    private final String libelle;

    SessionNote(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
