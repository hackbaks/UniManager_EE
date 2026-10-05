package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.UtilisateurDao;
import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDateTime;

/**
 * Authentification : la vérification du mot de passe BCrypt est faite par le realm Elytron ;
 * ce service tient la traçabilité des connexions et la gestion du mot de passe.
 */
@Stateless
public class AuthService {

    @Inject
    private UtilisateurDao utilisateurDao;

    @Inject
    private AuditService audit;

    @Inject
    private IdentiteService identite;

    @PermitAll
    public Utilisateur profil(String login) {
        return utilisateurDao.findByLogin(login).orElseThrow(() -> new BusinessException("Utilisateur inconnu"));
    }

    @PermitAll
    public Utilisateur enregistrerConnexion(String login) {
        Utilisateur u = profil(login);
        u.setDerniereConnexion(LocalDateTime.now());
        audit.logAs(login, "LOGIN", "Utilisateur", u.getId(), "Connexion réussie");
        return u;
    }

    @PermitAll
    public void enregistrerEchec(String login) {
        audit.logAs(login == null ? "inconnu" : login, "LOGIN_ECHEC", "Utilisateur", null, "Identifiants invalides");
    }

    @PermitAll
    public void enregistrerDeconnexion(String login) {
        audit.logAs(login, "LOGOUT", "Utilisateur", null, null);
    }

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public void changerMotDePasse(String ancien, String nouveau) {
        Utilisateur u = profil(identite.login());
        if (!Passwords.verify(ancien, u.getMotDePasse())) {
            throw new BusinessException("L'ancien mot de passe est incorrect");
        }
        if (nouveau == null || nouveau.length() < 8 || nouveau.length() > 72) {
            throw new BusinessException("Le nouveau mot de passe doit contenir entre 8 et 72 caractères");
        }
        if (nouveau.equals(ancien)) {
            throw new BusinessException("Le nouveau mot de passe doit être différent de l'ancien");
        }
        u.setMotDePasse(Passwords.hash(nouveau));
        audit.log("MOT_DE_PASSE_CHANGE", "Utilisateur", u.getId(), null);
    }
}
