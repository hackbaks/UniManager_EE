package com.unimanager.ejb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
public class UtilisateurForm {
    @NotBlank
    @Size(min = 3, max = 60)
    @Pattern(regexp = "[A-Za-z0-9._@-]+", message = "ne doit contenir que lettres, chiffres, . _ - @")
    private String login;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(max = 150)
    private String nomComplet;

    @NotBlank
    @Size(min = 8, max = 72, message = "doit contenir au moins 8 caractères")
    private String motDePasse;

    @NotEmpty(message = "au moins un rôle est requis")
    private Set<String> roles = new HashSet<>();
}
