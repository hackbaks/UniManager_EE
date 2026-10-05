package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.*;
import com.unimanager.ejb.dto.CritereRecherche;
import com.unimanager.ejb.entity.*;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import com.unimanager.ejb.util.ValidationUtil;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Dossiers étudiants : création, modification, fiche, recherche, archivage, photo, validation. */
@Stateless
public class EtudiantService {

    public static final int PHOTO_TAILLE_MAX = 1024 * 1024;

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
    public List<Etudiant> rechercher(CritereRecherche critere) {
        return etudiantDao.rechercher(critere, config.anneeAcademique(), 300);
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE})
    public com.unimanager.ejb.dto.PageResultat<Etudiant> rechercherPage(CritereRecherche critere, int page, int taille) {
        return etudiantDao.rechercherPage(critere, config.anneeAcademique(), page, Math.min(Math.max(taille, 1), 200));
    }

    /** Recherche simple (nom, matricule, email). */
    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE})
    public List<Etudiant> rechercher(String q) {
        CritereRecherche c = new CritereRecherche();
        c.setQ(q);
        return etudiantDao.rechercher(c, config.anneeAcademique(), 300);
    }

    /** Fiche étudiant : le personnel peut tout consulter, un étudiant uniquement la sienne. */
    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public Etudiant trouver(Long id) {
        identite.verifierAccesEtudiant(id);
        return etudiantDao.require(id);
    }

    @RolesAllowed(Roles.SCOLARITE)
    public Etudiant creer(Etudiant e) {
        normaliser(e);
        ValidationUtil.check(e);
        if (etudiantDao.existsByEmail(e.getEmail())) {
            throw new BusinessException("Un étudiant avec l'email " + e.getEmail() + " existe déjà");
        }
        e.setStatut(StatutDossier.EN_ATTENTE);
        e.setClasse(null);
        e.setUtilisateur(null);
        e.setArchive(false);
        e.setPhoto(false);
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
        normaliser(donnees);
        List<String> avant = new ArrayList<>();
        List<String> apres = new ArrayList<>();
        changement("nom", e.getNom(), donnees.getNom(), avant, apres);
        changement("prénom", e.getPrenom(), donnees.getPrenom(), avant, apres);
        changement("email", e.getEmail(), donnees.getEmail(), avant, apres);
        changement("téléphone", e.getTelephone(), donnees.getTelephone(), avant, apres);
        changement("sexe", e.getSexe(), donnees.getSexe(), avant, apres);
        changement("adresse", e.getAdresse(), donnees.getAdresse(), avant, apres);
        changement("naissance", e.getDateNaissance(), donnees.getDateNaissance(), avant, apres);
        e.setNom(donnees.getNom());
        e.setPrenom(donnees.getPrenom());
        e.setEmail(donnees.getEmail());
        e.setTelephone(donnees.getTelephone());
        e.setSexe(donnees.getSexe());
        e.setAdresse(donnees.getAdresse());
        e.setDateNaissance(donnees.getDateNaissance());
        ValidationUtil.check(e);
        if (!avant.isEmpty()) {
            audit.logChange("ETUDIANT_MODIFIE", "Etudiant", e.getId(),
                    "Modification de la fiche de " + e.getNomComplet() + " (" + e.getMatricule() + ")",
                    String.join(" ; ", avant), String.join(" ; ", apres));
        }
        return e;
    }

    @RolesAllowed(Roles.SCOLARITE)
    public void archiver(Long id) {
        Etudiant e = etudiantDao.require(id);
        String annee = config.anneeAcademique();
        if (inscriptionDao.findByEtudiantAnnee(id, annee).isPresent()) {
            throw new BusinessException("Impossible d'archiver : " + e.getNomComplet() + " est inscrit(e) pour " + annee);
        }
        e.setArchive(true);
        e.setDateArchivage(LocalDateTime.now());
        audit.logChange("ETUDIANT_ARCHIVE", "Etudiant", id, "Archivage de " + e.getNomComplet(), "actif", "archivé");
        config.invalidate("stats.");
    }

    @RolesAllowed(Roles.SCOLARITE)
    public void restaurer(Long id) {
        Etudiant e = etudiantDao.require(id);
        e.setArchive(false);
        e.setDateArchivage(null);
        audit.logChange("ETUDIANT_RESTAURE", "Etudiant", id, "Restauration de " + e.getNomComplet(), "archivé", "actif");
        config.invalidate("stats.");
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN})
    public void supprimer(Long id) {
        Etudiant e = etudiantDao.require(id);
        if (!inscriptionDao.findByEtudiant(id).isEmpty() || !paiementDao.findByEtudiant(id).isEmpty()
                || !noteDao.findByEtudiant(id).isEmpty()) {
            throw new BusinessException("Suppression impossible : l'étudiant a des inscriptions, paiements ou notes (utilisez l'archivage)");
        }
        Utilisateur compte = e.getUtilisateur();
        etudiantDao.findPhoto(id).ifPresent(etudiantDao::removePhoto);
        etudiantDao.remove(e);
        if (compte != null) {
            utilisateurDao.remove(compte);
        }
        audit.log("ETUDIANT_SUPPRIME", "Etudiant", id, e.getMatricule());
        config.invalidate("stats.");
    }

    // ---------- photo d'identité ----------

    @RolesAllowed(Roles.SCOLARITE)
    public void definirPhoto(Long id, byte[] contenu) {
        Etudiant e = etudiantDao.require(id);
        if (contenu == null || contenu.length == 0) {
            throw new BusinessException("Aucun fichier reçu");
        }
        if (contenu.length > PHOTO_TAILLE_MAX) {
            throw new BusinessException("La photo ne doit pas dépasser 1 Mo");
        }
        String type = typeImage(contenu);
        if (type == null) {
            throw new BusinessException("Format non supporté : utilisez une image JPEG ou PNG");
        }
        EtudiantPhoto p = etudiantDao.findPhoto(id).orElseGet(() -> {
            EtudiantPhoto n = new EtudiantPhoto();
            n.setEtudiant(e);
            return n;
        });
        p.setContentType(type);
        p.setContenu(contenu);
        etudiantDao.savePhoto(p);
        e.setPhoto(true);
        audit.log("PHOTO_ENREGISTREE", "Etudiant", id, e.getMatricule() + " (" + contenu.length + " octets)");
    }

    @RolesAllowed(Roles.SCOLARITE)
    public void supprimerPhoto(Long id) {
        Etudiant e = etudiantDao.require(id);
        etudiantDao.findPhoto(id).ifPresent(etudiantDao::removePhoto);
        e.setPhoto(false);
        audit.log("PHOTO_SUPPRIMEE", "Etudiant", id, e.getMatricule());
    }

    @RolesAllowed({Roles.SCOLARITE, Roles.ADMIN, Roles.DIRECTEUR, Roles.COMPTABLE, Roles.ETUDIANT})
    public EtudiantPhoto photo(Long id) {
        identite.verifierAccesEtudiant(id);
        return etudiantDao.findPhoto(id).orElseThrow(() -> new BusinessException("Aucune photo enregistrée"));
    }

    /** Détecte le format réel d'après les premiers octets (le type MIME envoyé par le client n'est pas fiable). */
    static String typeImage(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        return null;
    }

    // ---------- validation du dossier ----------

    /** Valide le dossier : crée le compte de connexion (rôle ETUDIANT) et envoie les identifiants. */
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
            notifications.notifier(NotificationService.TYPE_COMPTE_CREE, null, e.getEmail(),
                    "UniManager — votre dossier est validé",
                    "Bonjour " + e.getNomComplet() + ",\n\nVotre dossier a été validé. Voici vos accès :\nLogin : "
                            + u.getLogin() + "\nMot de passe temporaire : " + temporaire
                            + "\n\nChangez-le dès votre première connexion.", null);
        }
        audit.logChange("DOSSIER_VALIDE", "Etudiant", e.getId(), "Validation du dossier de " + e.getNomComplet(),
                StatutDossier.EN_ATTENTE.name(), StatutDossier.VALIDE.name());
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

    private static void normaliser(Etudiant e) {
        e.setNom(e.getNom() == null ? null : e.getNom().trim());
        e.setPrenom(e.getPrenom() == null ? null : e.getPrenom().trim());
        if (e.getAdresse() != null && e.getAdresse().isBlank()) e.setAdresse(null);
        if (e.getTelephone() != null && e.getTelephone().isBlank()) e.setTelephone(null);
    }

    private static void changement(String champ, Object ancien, Object nouveau, List<String> avant, List<String> apres) {
        if (!Objects.equals(ancien, nouveau)) {
            avant.add(champ + " = " + (ancien == null ? "—" : ancien));
            apres.add(champ + " = " + (nouveau == null ? "—" : nouveau));
        }
    }
}
