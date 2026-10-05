package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inscription",
        uniqueConstraints = @UniqueConstraint(name = "uk_inscription_etudiant_annee", columnNames = {"etudiant_id", "annee_academique"}))
@Getter
@Setter
public class Inscription extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "classe_id", nullable = false)
    private Classe classe;

    @Column(name = "annee_academique", nullable = false, length = 9)
    private String anneeAcademique;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeInscription type = TypeInscription.INSCRIPTION;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutInscription statut = StatutInscription.EN_ATTENTE;

    @Column(name = "date_validation")
    private LocalDateTime dateValidation;

    @Column(name = "valide_par", length = 60)
    private String validePar;

    /** Montant total dû (frais d'inscription + scolarité) figé à l'inscription. */
    @Column(name = "frais_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal fraisTotal = BigDecimal.ZERO;

    @Column(name = "date_inscription", nullable = false)
    private LocalDateTime dateInscription = LocalDateTime.now();

    @Column(name = "enregistre_par", length = 60)
    private String enregistrePar;
}
