package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Jeton à usage unique de réinitialisation du mot de passe. Seul son empreinte SHA-256 est stockée. */
@Entity
@Table(name = "jeton_reinitialisation", indexes = @Index(name = "idx_jeton_hash", columnList = "jeton_hash", unique = true))
@Getter
@Setter
public class JetonReinitialisation implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(name = "jeton_hash", nullable = false, length = 64)
    private String jetonHash;

    @Column(nullable = false)
    private LocalDateTime expiration;

    @Column(nullable = false)
    private boolean utilise;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    public boolean isValide() {
        return !utilise && expiration.isAfter(LocalDateTime.now());
    }
}
