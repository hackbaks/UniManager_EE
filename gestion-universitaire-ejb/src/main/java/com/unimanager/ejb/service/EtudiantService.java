package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.List;

/** Dossiers étudiants : création, modification, validation (Service Inscription). */
@Stateless
public class EtudiantService {

    @Inject
    private EtudiantDao etudiantDao;
    @Inject
    private UtilisateurDao utilisateurDao;
    @Inject
    private RoleDao roleDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private NoteDao noteDao;
    @Inject
    private AuditService audit;
    @Inject
    private IdentiteService identite;
    @Inject
    private NotificationService notifications;
    @Inject
    private ConfigurationSystem config;

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE})
    public List<Etudiant> rechercher(String q) {
        return etudiantDao.search(q, 200);
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public Etudiant trouver(Long id) {
        identite.verifierAccesEtudiant(id);
        return etudiantDao.require(id);
    }

    @RolesAllowed(Roles.SCOLARITE)
    public Etudiant creer(Etudiant e) {
        e.setNom(e.getNom() == null ? null : e.getNom().trim());
        e.setPrenom(e.getPrenom() == null ? null : e.getPrenom().trim());
        ValidationUtil.check(e);
        if (etudiantDao.existsByEmail(e.getEmail())) {
            throw new BusinessException("Un étudiant avec l'email " + e.getEmail() + " existe déjà");
        }
        e.setStatut(StatutDossier.EN_ATTENTE);
        e.setClasse(null);
        e.setUtilisateur(null);
        etudiantDao.save(e);
        // matricule : ETU + année + identifiant sur 5 chiffres (unique car dérivé de la clé primaire)
        e.setMatricule(String.format("ETU%d%05d", LocalDate.now().getYear(), e.getId()));
        audit.log("ETUDIANT_CREE", "Etudiant", e.getId(), e.getMatricule() + " " + e.getNomComplet());
        config.invalidate("stats.");
        return e;
    }

    @RolesAllowed(Roles.SCOLARITE)
    public Etudiant modifier(Long id, Etudiant donnees) {
        Etudiant e = etudiantDao.require(id);
        e.setNom(donnees.getNom() == null ? null : donnees.getNom().trim());
        e.setPrenom(donnees.getPrenom() == null ? null : donnees.getPrenom().trim());
        e.setEmail(donnees.getEmail());
        e.setDateNaissance(donnees.getDateNaissance());
        e.setTelephone(donnees.getTelephone());
        ValidationUtil.check(e);
        audit.log("ETUDIANT_MODIFIE", "Etudiant", e.getId(), e.getMatricule());
        return e;
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN})
    public void supprimer(Long id) {
        Etudiant e = etudiantDao.require(id);
        if (!inscriptionDao.findByEtudiant(id).isEmpty() || !paiementDao.findByEtudiant(id).isEmpty()
                || !noteDao.findByEtudiant(id).isEmpty()) {
            throw new BusinessException("Suppression impossible : l'étudiant a des inscriptions, paiements ou notes");
        }
        Utilisateur compte = e.getUtilisateur();
        etudiantDao.remove(e);
        if (compte != null) {
            utilisateurDao.remove(compte);
        }
        audit.log("ETUDIANT_SUPPRIME", "Etudiant", id, e.getMatricule());
        config.invalidate("stats.");
    }

    /** Valide le dossier : crée le compte de connexion (rôle ETUDIANT) et envoie les identifiants par email. */
    @RolesAllowed(Roles.SCOLARITE)
    public Etudiant valider(Long id) {
        Etudiant e = etudiantDao.require(id);
        if (e.getStatut() == StatutDossier.VALIDE) {
            throw new BusinessException("Le dossier est déjà validé");
        }
        e.setStatut(StatutDossier.VALIDE);
        if (e.getUtilisateur() == null) {
            if (utilisateurDao.existsByLogin(e.getMatricule())) {
                throw new BusinessException("Un compte existe déjà avec le login " + e.getMatricule());
            }
            String temporaire = Passwords.generateTemporary();
            Utilisateur u = new Utilisateur();
            u.setLogin(e.getMatricule());
            u.setEmail(e.getEmail());
            u.setNomComplet(e.getNomComplet());
            u.setMotDePasse(Passwords.hash(temporaire));
            u.getRoles().add(roleDao.findByCode(Roles.ETUDIANT)
                    .orElseThrow(() -> new BusinessException("Rôle ETUDIANT absent de la base")));
            utilisateurDao.save(u);
            e.setUtilisateur(u);
            notifications.notifier(NotificationService.TYPE_COMPTE_CREE, e.getEmail(),
                    "UniManager — votre dossier est validé",
                    "Bonjour " + e.getNomComplet() + ",\n\nVotre dossier a été validé. Voici vos accès :\nLogin : "
                            + u.getLogin() + "\nMot de passe temporaire : " + temporaire
                            + "\n\nChangez-le dès votre première connexion.", null);
        }
        audit.log("DOSSIER_VALIDE", "Etudiant", e.getId(), e.getMatricule());
        config.invalidate("stats.");
        return e;
    }

    @RolesAllowed(Roles.SCOLARITE)
    public Etudiant rejeter(Long id) {
        Etudiant e = etudiantDao.require(id);
        if (e.getStatut() == StatutDossier.VALIDE) {
            throw new BusinessException("Un dossier validé ne peut plus être rejeté");
        }
        e.setStatut(StatutDossier.REJETE);
        audit.log("DOSSIER_REJETE", "Etudiant", e.getId(), e.getMatricule());
        config.invalidate("stats.");
        return e;
    }
}
