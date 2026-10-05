package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Tranche prévue de l'échéancier de paiement d'un étudiant. */
@Entity
@Table(name = "echeance_prevue",
        uniqueConstraints = @UniqueConstraint(name = "uk_echeance_etudiant_annee_num", columnNames = {"etudiant_id", "annee_academique", "numero"}))
@Getter
@Setter
public class EcheancePrevue extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @Column(name = "annee_academique", nullable = false, length = 9)
    private String anneeAcademique;

    @Column(nullable = false)
    private int numero;

    @Column(name = "date_limite", nullable = false)
    private LocalDate dateLimite;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;
}
