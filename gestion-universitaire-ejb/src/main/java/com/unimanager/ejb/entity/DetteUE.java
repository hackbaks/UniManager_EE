package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** UE non validée d'un étudiant « Admis avec dette », à rattraper. Créée à la clôture de l'année. */
@Entity
@Table(name = "dette_ue",
        uniqueConstraints = @UniqueConstraint(name = "uk_dette_etudiant_ue_annee", columnNames = {"etudiant_id", "ue_id", "annee_origine"}))
@Getter
@Setter
public class DetteUE extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ue_id", nullable = false)
    private UE ue;

    @Column(name = "annee_origine", nullable = false, length = 9)
    private String anneeOrigine;

    @Column(nullable = false)
    private boolean soldee;

    @Column(name = "date_solde")
    private LocalDateTime dateSolde;

    @Column(name = "solde_par", length = 60)
    private String soldePar;
}
