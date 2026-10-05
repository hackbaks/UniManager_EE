package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Historisation : qui ? quand ? quelle modification ? */
@Entity
@Table(name = "audit_log", indexes = {
        @Index(name = "idx_audit_date", columnList = "date_action"),
        @Index(name = "idx_audit_utilisateur", columnList = "utilisateur")})
@Getter
@Setter
public class AuditLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_action", nullable = false)
    private LocalDateTime dateAction = LocalDateTime.now();

    @Column(nullable = false, length = 60)
    private String utilisateur;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 60)
    private String entite;

    @Column(name = "entite_id", length = 60)
    private String entiteId;

    @Column(length = 1000)
    private String details;

    @Column(name = "ancienne_valeur", length = 500)
    private String ancienneValeur;

    @Column(name = "nouvelle_valeur", length = 500)
    private String nouvelleValeur;
}
