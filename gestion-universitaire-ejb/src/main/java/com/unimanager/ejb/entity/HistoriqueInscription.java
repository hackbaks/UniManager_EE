package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Changement de classe en cours d'année. */
@Entity
@Table(name = "historique_inscription")
@Getter
@Setter
public class HistoriqueInscription extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(optional = false)
    @JoinColumn(name = "inscription_id", nullable = false)
    private Inscription inscription;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ancienne_classe_id", nullable = false)
    private Classe ancienneClasse;

    @ManyToOne(optional = false)
    @JoinColumn(name = "nouvelle_classe_id", nullable = false)
    private Classe nouvelleClasse;

    @Column(length = 300)
    private String motif;

    @Column(name = "date_changement", nullable = false)
    private LocalDateTime dateChangement = LocalDateTime.now();

    @Column(name = "effectue_par", length = 60)
    private String effectuePar;
}
