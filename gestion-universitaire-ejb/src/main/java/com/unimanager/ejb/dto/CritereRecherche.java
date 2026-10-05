package com.unimanager.ejb.dto;

import lombok.Getter;
import lombok.Setter;

/** Critères de la recherche avancée d'étudiants. */
@Getter
@Setter
public class CritereRecherche {

    /** Statut d'inscription pour l'année choisie. */
    public enum StatutRecherche {
        INSCRIT("Inscrit (validée)"), EN_ATTENTE("Inscription en attente"), NON_INSCRIT("Non inscrit");

        private final String libelle;

        StatutRecherche(String libelle) {
            this.libelle = libelle;
        }

        public String getLibelle() {
            return libelle;
        }
    }

    /** Matricule, nom, prénom ou email (recherche partielle). */
    private String q;
    private Long filiereId;
    private Long classeId;
    /** Année académique visée par les filtres filière/classe/statut ; année courante si null. */
    private String annee;
    private StatutRecherche statutInscription;
    private boolean inclureArchives;
}
