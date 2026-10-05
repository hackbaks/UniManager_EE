package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Résultat annuel d'un étudiant, créé lors de la validation par le Directeur des Études. */
@Entity
@Table(name = "bulletin",
        uniqueConstraints = @UniqueConstraint(name = "uk_bulletin_etudiant_annee_type", columnNames = {"etudiant_id", "annee_academique", "type", "semestre", "session"}))
@Getter
@Setter
public class Bulletin extends BaseEntity {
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
    @Column(nullable = false, length = 12)
    private TypeBulletin type = TypeBulletin.ANNUEL;

    /** Numéro de semestre pour un bulletin semestriel, 0 pour un bulletin annuel. */
    @Column(nullable = false)
    private int semestre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private SessionNote session = SessionNote.NORMALE;

    @Column(name = "moyenne_generale", nullable = false, precision = 5, scale = 2)
    private BigDecimal moyenneGenerale;

    @Column(name = "credits_valides", nullable = false)
    private int creditsValides;

    @Column(name = "credits_total", nullable = false)
    private int creditsTotal;

    @Column(length = 30)
    private String mention;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Decision decision;

    private int rang;

    private int effectif;

    @Column(name = "valide_par", length = 60)
    private String validePar;

    @Column(name = "date_validation", nullable = false)
    private LocalDateTime dateValidation = LocalDateTime.now();

    @Column(name = "pdf_genere_le")
    private LocalDateTime pdfGenereLe;

    @Column(name = "email_envoye", nullable = false)
    private boolean emailEnvoye;
}
