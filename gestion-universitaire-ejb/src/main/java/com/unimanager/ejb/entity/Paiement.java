package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "paiement")
@Getter
@Setter
public class Paiement extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @Column(name = "annee_academique", nullable = false, length = 9)
    private String anneeAcademique;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    /** Numéro du versement pour cet étudiant et cette année (1, 2, 3...). */
    @Column(nullable = false)
    private int tranche = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotifPaiement motif = MotifPaiement.SCOLARITE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModePaiement mode = ModePaiement.ESPECES;

    /** Paiement annulé (écriture conservée pour l'historique, exclue des soldes et recettes). */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean annule;

    @Column(name = "motif_annulation", length = 300)
    private String motifAnnulation;

    @Column(name = "date_annulation")
    private LocalDateTime dateAnnulation;

    @Column(name = "annule_par", length = 60)
    private String annulePar;

    @Column(name = "date_paiement", nullable = false)
    private LocalDateTime datePaiement = LocalDateTime.now();

    @Column(name = "enregistre_par", length = 60)
    private String enregistrePar;
}
