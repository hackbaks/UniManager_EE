package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.JetonReinitialisationDao;
import com.unimanager.ejb.dao.UtilisateurDao;
import com.unimanager.ejb.entity.JetonReinitialisation;
import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Authentification : la vérification du mot de passe BCrypt est faite par le realm Elytron ;
 * ce service tient la traçabilité des connexions, le verrouillage après échecs, le changement de mot de passe
 * et la réinitialisation en libre-service par lien à usage unique.
 */
@Stateless
public class AuthService {

    /** Durée de validité d'un lien de réinitialisation. */
    static final Duration VALIDITE_JETON = Duration.ofMinutes(30);
    /** Nombre maximal de demandes de réinitialisation par compte et par heure. */
    static final int MAX_DEMANDES_PAR_HEURE = 3;

    @Inject
    private UtilisateurDao utilisateurDao;
    @Inject
    private JetonReinitialisationDao jetonDao;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;
    @Inject
    private NotificationService notifications;
    @Inject
    private ConfigurationSystem config;

    @PermitAll
    public Utilisateur profil(String login) {
        return utilisateurDao.findByLogin(login).orElseThrow(() -> new BusinessException("Utilisateur inconnu"));
    }

    // ---------- connexion, verrouillage ----------

    /** @return minutes restantes de verrouillage (0 si le compte n'est pas verrouillé ou n'existe pas) */
    @PermitAll
    public long minutesVerrouillage(String login) {
        return utilisateurDao.findByLogin(login)
                .filter(Utilisateur::isVerrouille)
                .map(u -> Math.max(1, Duration.between(LocalDateTime.now(), u.getVerrouilleJusqua()).toMinutes() + 1))
                .orElse(0L);
    }

    @PermitAll
    public Utilisateur enregistrerConnexion(String login) {
        Utilisateur u = profil(login);
        u.setDerniereConnexion(LocalDateTime.now());
        u.setTentativesEchec(0);
        u.setVerrouilleJusqua(null);
        audit.logAs(login, "LOGIN", "Utilisateur", u.getId(), "Connexion réussie");
        return u;
    }

    /** Compte un échec ; au-delà du seuil, le compte est verrouillé pour la durée configurée. */
    @PermitAll
    public void enregistrerEchec(String login) {
        audit.logAs(login == null ? "inconnu" : login, "LOGIN_ECHEC", "Utilisateur", null, "Identifiants invalides");
        Optional<Utilisateur> opt = login == null ? Optional.empty() : utilisateurDao.findByLogin(login);
        if (opt.isEmpty() || !opt.get().isActif() || opt.get().isVerrouille()) {
            return;
        }
        Utilisateur u = opt.get();
        u.setTentativesEchec(u.getTentativesEchec() + 1);
        if (u.getTentativesEchec() >= config.maxEchecsConnexion()) {
            u.setVerrouilleJusqua(LocalDateTime.now().plusMinutes(config.dureeVerrouillageMinutes()));
            u.setTentativesEchec(0);
            audit.logAs("systeme", "COMPTE_VERROUILLE", "Utilisateur", u.getId(),
                    u.getLogin() + " verrouillé " + config.dureeVerrouillageMinutes() + " min après " + config.maxEchecsConnexion() + " échecs");
        }
    }

    @PermitAll
    public void enregistrerDeconnexion(String login) {
        audit.logAs(login, "LOGOUT", "Utilisateur", null, null);
    }

    // ---------- changement de mot de passe (utilisateur connecté) ----------

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public void changerMotDePasse(String ancien, String nouveau) {
        Utilisateur u = profil(identite.login());
        if (!Passwords.verify(ancien, u.getMotDePasse())) {
            throw new BusinessException("L'ancien mot de passe est incorrect");
        }
        Passwords.verifierPolitique(nouveau);
        if (nouveau.equals(ancien)) {
            throw new BusinessException("Le nouveau mot de passe doit être différent de l'ancien");
        }
        u.setMotDePasse(Passwords.hash(nouveau));
        audit.log("MOT_DE_PASSE_CHANGE", "Utilisateur", u.getId(), null);
    }

    // ---------- « mot de passe oublié » ----------

    /**
     * Envoie un lien de réinitialisation valable 30 minutes. Ne révèle jamais si l'identifiant existe :
     * l'appelant affiche toujours le même message. Les demandes sont limitées à 3 par heure et par compte.
     */
    @PermitAll
    public void demanderReinitialisation(String identifiant) {
        if (identifiant == null || identifiant.isBlank()) {
            return;
        }
        String id = identifiant.trim();
        Utilisateur u = utilisateurDao.findByLogin(id).or(() -> utilisateurDao.findByEmail(id)).orElse(null);
        if (u == null || !u.isActif()) {
            audit.logAs("anonyme", "REINIT_DEMANDE_INCONNUE", "Utilisateur", null, "Identifiant sans compte actif");
            return;
        }
        if (jetonDao.countDepuis(u.getId(), LocalDateTime.now().minusHours(1)) >= MAX_DEMANDES_PAR_HEURE) {
            audit.logAs("anonyme", "REINIT_LIMITE", "Utilisateur", u.getId(), u.getLogin());
            return;
        }
        jetonDao.actifs(u.getId()).forEach(j -> j.setUtilise(true)); // un seul lien valide à la fois
        String jeton = Passwords.generateToken();
        JetonReinitialisation j = new JetonReinitialisation();
        j.setUtilisateur(u);
        j.setJetonHash(Passwords.sha256(jeton));
        j.setExpiration(LocalDateTime.now().plus(VALIDITE_JETON));
        jetonDao.save(j);
        notifications.notifier(NotificationService.TYPE_MOT_DE_PASSE, null, u.getEmail(),
                "UniManager — réinitialisation de votre mot de passe",
                "Bonjour " + u.getNomComplet() + ",\n\nUne réinitialisation de votre mot de passe a été demandée pour le compte "
                        + u.getLogin() + ".\nCliquez sur le lien ci-dessous (valable " + VALIDITE_JETON.toMinutes()
                        + " minutes, usage unique) :\n" + config.urlApplication() + "/reinitialiser?jeton=" + jeton
                        + "\n\nSi vous n'êtes pas à l'origine de cette demande, ignorez ce message.", null);
        audit.logAs("anonyme", "REINIT_DEMANDEE", "Utilisateur", u.getId(), u.getLogin());
    }

    @PermitAll
    public boolean jetonValide(String jeton) {
        return jeton != null && jetonDao.findByHash(Passwords.sha256(jeton)).map(JetonReinitialisation::isValide).orElse(false);
    }

    /** Définit le nouveau mot de passe, consomme le jeton et déverrouille le compte. */
    @PermitAll
    public void reinitialiserAvecJeton(String jeton, String nouveau) {
        JetonReinitialisation j = jeton == null ? null : jetonDao.findByHash(Passwords.sha256(jeton)).orElse(null);
        if (j == null || !j.isValide()) {
            throw new BusinessException("Ce lien est invalide ou a expiré : refaites une demande");
        }
        Passwords.verifierPolitique(nouveau);
        Utilisateur u = j.getUtilisateur();
        u.setMotDePasse(Passwords.hash(nouveau));
        u.setTentativesEchec(0);
        u.setVerrouilleJusqua(null);
        j.setUtilise(true);
        audit.logAs(u.getLogin(), "MOT_DE_PASSE_REINITIALISE", "Utilisateur", u.getId(), "Réinitialisation par lien");
    }
}
