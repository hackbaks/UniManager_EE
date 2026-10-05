package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "etudiant")
@Getter
@Setter
public class Etudiant extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @Column(unique = true, length = 30)
    private String matricule;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nom;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String prenom;

    @NotBlank
    @Email
    @Column(nullable = false, length = 150)
    private String email;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    private Sexe sexe;

    @Size(max = 255)
    @Column(length = 255)
    private String adresse;

    @Past
    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Size(max = 30)
    @Column(length = 30)
    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDossier statut = StatutDossier.EN_ATTENTE;

    /** Classe courante (dernière inscription validée). */
    @ManyToOne
    @JoinColumn(name = "classe_id")
    private Classe classe;

    @OneToOne
    @JoinColumn(name = "utilisateur_id", unique = true)
    private Utilisateur utilisateur;

    /** Étudiant archivé : masqué des recherches par défaut, données conservées. */
    @Column(nullable = false)
    private boolean archive;

    @Column(name = "date_archivage")
    private LocalDateTime dateArchivage;

    /** true si une photo d'identité est enregistrée (voir EtudiantPhoto). */
    @Column(name = "a_photo", nullable = false)
    private boolean photo;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    public String getNomComplet() {
        return prenom + " " + nom;
    }
}
