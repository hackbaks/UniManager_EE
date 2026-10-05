package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "utilisateur")
@Getter
@Setter
@NoArgsConstructor
public class Utilisateur extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 60)
    @Column(nullable = false, unique = true, length = 60)
    private String login;

    @NotBlank
    @Email
    @Column(nullable = false, length = 150)
    private String email;

    @NotBlank
    @Size(max = 150)
    @Column(name = "nom_complet", nullable = false, length = 150)
    private String nomComplet;

    /** Hash BCrypt ($2a$...) — lu aussi par le jdbc-realm Elytron (modular-crypt-mapper). */
    @Column(name = "mot_de_passe", nullable = false, length = 100)
    private String motDePasse;

    @Column(nullable = false)
    private boolean actif = true;

    /** Échecs de connexion consécutifs (remis à zéro à la connexion réussie ou au verrouillage). */
    @Column(name = "tentatives_echec", nullable = false, columnDefinition = "integer default 0")
    private int tentativesEchec;

    /** Compte verrouillé jusqu'à cette date (lu aussi par la requête du jdbc-realm Elytron). */
    @Column(name = "verrouille_jusqua")
    private LocalDateTime verrouilleJusqua;

    @Column(name = "derniere_connexion")
    private LocalDateTime derniereConnexion;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "utilisateur_role",
            joinColumns = @JoinColumn(name = "utilisateur_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    public boolean isVerrouille() {
        return verrouilleJusqua != null && verrouilleJusqua.isAfter(LocalDateTime.now());
    }

    public boolean hasRole(String code) {
        return roles.stream().anyMatch(r -> r.getCode().equals(code));
    }

    /** Codes de rôles séparés par une virgule (affichage JSP). */
    public String getRolesLibelle() {
        return roles.stream().map(Role::getCode).sorted().reduce((a, b) -> a + ", " + b).orElse("");
    }
}
