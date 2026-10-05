package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "classe")
@Getter
@Setter
public class Classe extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String libelle;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "niveau_id", nullable = false)
    private Niveau niveau;

    /** Classe d'accueil des étudiants admis (null : fin de cycle). Utilisée par la clôture d'année. */
    @ManyToOne
    @JoinColumn(name = "classe_suivante_id")
    private Classe classeSuivante;

    /** Frais d'inscription propres à la classe ; null = valeur par défaut des paramètres système. */
    @Column(name = "frais_inscription", precision = 12, scale = 2)
    private BigDecimal fraisInscription;

    /** Frais de scolarité propres à la classe ; null = valeur par défaut des paramètres système. */
    @Column(name = "frais_scolarite", precision = 12, scale = 2)
    private BigDecimal fraisScolarite;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;
}
