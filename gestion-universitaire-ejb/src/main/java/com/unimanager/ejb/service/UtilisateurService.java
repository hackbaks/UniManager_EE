package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.EnseignantDao;
import com.unimanager.ejb.dao.RoleDao;
import com.unimanager.ejb.dao.UtilisateurDao;
import com.unimanager.ejb.dto.UtilisateurForm;
import com.unimanager.ejb.entity.Enseignant;
import com.unimanager.ejb.entity.Role;
import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Gestion des utilisateurs et des rôles (Administrateur). */
@Stateless
@RolesAllowed(Roles.ADMIN)
public class UtilisateurService {

    @Inject
    private UtilisateurDao utilisateurDao;

    @Inject
    private RoleDao roleDao;

    @Inject
    private EnseignantDao enseignantDao;

    @Inject
    private AuditService audit;

    @Inject
    private IdentiteService identite;

    @Inject
    private NotificationService notifications;

    public List<Utilisateur> lister() {
        return utilisateurDao.findAllOrdered();
    }

    public List<Role> roles() {
        return roleDao.findAll();
    }

    public Utilisateur creer(UtilisateurForm form) {
        ValidationUtil.check(form);
        Passwords.verifierPolitique(form.getMotDePasse());
        if (utilisateurDao.existsByLogin(form.getLogin())) {
            throw new BusinessException("Le login '" + form.getLogin() + "' existe déjà");
        }
        Utilisateur u = new Utilisateur();
        u.setLogin(form.getLogin());
        u.setEmail(form.getEmail());
        u.setNomComplet(form.getNomComplet());
        u.setMotDePasse(Passwords.hash(form.getMotDePasse()));
        u.setRoles(resoudreRoles(form.getRoles()));
        utilisateurDao.save(u);
        if (u.hasRole(Roles.ENSEIGNANT)) {
            creerProfilEnseignant(u);
        }
        audit.log("UTILISATEUR_CREE", "Utilisateur", u.getId(), "login=" + u.getLogin() + " roles=" + u.getRolesLibelle());
        return u;
    }

    public Utilisateur modifierRoles(Long id, Set<String> codes) {
        Utilisateur u = utilisateurDao.require(id);
        Set<Role> nouveaux = resoudreRoles(codes);
        String avant = u.getRolesLibelle();
        if (u.getLogin().equals(identite.login()) && nouveaux.stream().noneMatch(r -> Roles.ADMIN.equals(r.getCode()))) {
            throw new BusinessException("Vous ne pouvez pas retirer votre propre rôle ADMIN");
        }
        u.setRoles(nouveaux);
        if (u.hasRole(Roles.ENSEIGNANT) && enseignantDao.findByLogin(u.getLogin()).isEmpty()) {
            creerProfilEnseignant(u);
        }
        audit.logChange("ROLES_MODIFIES", "Utilisateur", u.getId(), "Modification des rôles de " + u.getLogin(), avant, u.getRolesLibelle());
        return u;
    }

    /** Modifie le nom et l'email d'un compte (le profil enseignant lié est mis à jour). */
    public Utilisateur modifier(Long id, String nomComplet, String email) {
        Utilisateur u = utilisateurDao.require(id);
        UtilisateurForm check = new UtilisateurForm();
        check.setLogin(u.getLogin());
        check.setNomComplet(nomComplet);
        check.setEmail(email);
        check.setMotDePasse("Valide123");
        check.setRoles(new HashSet<>(Set.of(Roles.ETUDIANT)));
        ValidationUtil.check(check);
        String avant = u.getNomComplet() + " / " + u.getEmail();
        u.setNomComplet(nomComplet.trim());
        u.setEmail(email.trim());
        enseignantDao.findByLogin(u.getLogin()).ifPresent(e -> {
            e.setNomComplet(u.getNomComplet());
            e.setEmail(u.getEmail());
        });
        audit.logChange("UTILISATEUR_MODIFIE", "Utilisateur", u.getId(), "Modification du compte " + u.getLogin(),
                avant, u.getNomComplet() + " / " + u.getEmail());
        return u;
    }

    /** Lève le verrouillage consécutif à des échecs de connexion. */
    public void deverrouiller(Long id) {
        Utilisateur u = utilisateurDao.require(id);
        boolean etait = u.isVerrouille();
        u.setVerrouilleJusqua(null);
        u.setTentativesEchec(0);
        audit.logChange("COMPTE_DEVERROUILLE", "Utilisateur", u.getId(), "Déverrouillage du compte " + u.getLogin(),
                etait ? "verrouillé" : "non verrouillé", "déverrouillé");
    }

    public void activer(Long id, boolean actif) {
        Utilisateur u = utilisateurDao.require(id);
        if (!actif && u.getLogin().equals(identite.login())) {
            throw new BusinessException("Vous ne pouvez pas désactiver votre propre compte");
        }
        boolean avant = u.isActif();
        u.setActif(actif);
        audit.logChange(actif ? "UTILISATEUR_ACTIVE" : "UTILISATEUR_DESACTIVE", "Utilisateur", u.getId(),
                (actif ? "Activation" : "Désactivation") + " du compte " + u.getLogin(), avant ? "actif" : "désactivé", actif ? "actif" : "désactivé");
    }

    /** Génère un mot de passe temporaire, l'envoie par email (JMS) et le retourne à l'administrateur. */
    public String reinitialiserMotDePasse(Long id) {
        Utilisateur u = utilisateurDao.require(id);
        String temporaire = Passwords.generateTemporary();
        u.setMotDePasse(Passwords.hash(temporaire));
        notifications.notifier(NotificationService.TYPE_MOT_DE_PASSE, u.getLogin(), u.getEmail(),
                "UniManager — réinitialisation de votre mot de passe",
                "Bonjour " + u.getNomComplet() + ",\n\nVotre mot de passe a été réinitialisé.\nLogin : " + u.getLogin()
                        + "\nMot de passe temporaire : " + temporaire
                        + "\n\nChangez-le dès votre prochaine connexion (menu « Mon profil »).", null);
        audit.log("MOT_DE_PASSE_REINITIALISE", "Utilisateur", u.getId(), u.getLogin());
        return temporaire;
    }

    private Set<Role> resoudreRoles(Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw new BusinessException("Au moins un rôle est requis");
        }
        Set<Role> result = new HashSet<>();
        for (String code : codes) {
            result.add(roleDao.findByCode(code).orElseThrow(() -> new BusinessException("Rôle inconnu : " + code)));
        }
        return result;
    }

    private void creerProfilEnseignant(Utilisateur u) {
        Enseignant e = new Enseignant();
        e.setNomComplet(u.getNomComplet());
        e.setEmail(u.getEmail());
        e.setUtilisateur(u);
        enseignantDao.save(e);
    }
}
