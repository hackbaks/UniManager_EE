package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "enseignant")
@Getter
@Setter
public class Enseignant extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(name = "nom_complet", nullable = false, length = 150)
    private String nomComplet;

    @Email
    @Column(length = 150)
    private String email;

    @Column(length = 30)
    private String telephone;

    @Column(length = 100)
    private String specialite;

    @OneToOne
    @JoinColumn(name = "utilisateur_id", unique = true)
    private Utilisateur utilisateur;
}
