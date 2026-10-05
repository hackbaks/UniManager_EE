package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "note",
        uniqueConstraints = @UniqueConstraint(name = "uk_note_etudiant_matiere_annee_session",
                columnNames = {"etudiant_id", "matiere_id", "annee_academique", "session"}))
@Getter
@Setter
public class Note extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "matiere_id", nullable = false)
    private Matiere matiere;

    @Column(name = "annee_academique", nullable = false, length = 9)
    private String anneeAcademique;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private SessionNote session = SessionNote.NORMALE;

    /** Note validée par l'enseignant : plus modifiable (sauf déverrouillage par le Directeur). */
    @Column(nullable = false)
    private boolean valide;

    @Column(name = "date_validation")
    private LocalDateTime dateValidation;

    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("20.0")
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal valeur;

    @Column(name = "saisie_par", length = 60)
    private String saisiePar;

    @Column(name = "date_saisie", nullable = false)
    private LocalDateTime dateSaisie = LocalDateTime.now();
}
