package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Unité d'enseignement : regroupe des matières et porte les crédits. */
@Entity
@Table(name = "ue")
@Getter
@Setter
public class UE extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @NotBlank
    @Column(nullable = false, length = 200)
    private String intitule;

    @Min(1)
    @Column(nullable = false)
    private int credits;

    @Min(1)
    @Column(nullable = false)
    private int semestre = 1;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "classe_id", nullable = false)
    private Classe classe;
}
