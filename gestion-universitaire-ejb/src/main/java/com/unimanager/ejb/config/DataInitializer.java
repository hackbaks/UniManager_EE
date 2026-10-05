package com.unimanager.ejb.config;

import com.unimanager.ejb.dao.NiveauDao;
import com.unimanager.ejb.dao.RoleDao;
import com.unimanager.ejb.dao.UtilisateurDao;
import com.unimanager.ejb.entity.Niveau;
import com.unimanager.ejb.entity.Role;
import com.unimanager.ejb.entity.Utilisateur;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.util.Passwords;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.DependsOn;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.logging.Logger;

/** Au premier démarrage : crée les 6 rôles, les niveaux (L1 à M2) et le compte administrateur initial. */
@Singleton
@Startup
@DependsOn("ConfigurationSystem")
@PermitAll
public class DataInitializer {

    private static final Logger LOG = Logger.getLogger(DataInitializer.class.getName());

    private static final Map<String, String> LIBELLES = Map.of(
            Roles.ADMIN, "Administrateur",
            Roles.SCOLARITE, "Service Inscription",
            Roles.COMPTABLE, "Comptabilité",
            Roles.DIRECTEUR, "Directeur des Études",
            Roles.ENSEIGNANT, "Enseignant",
            Roles.ETUDIANT, "Étudiant");

    @Inject
    private RoleDao roleDao;
    @Inject
    private UtilisateurDao utilisateurDao;
    @Inject
    private NiveauDao niveauDao;

    @PostConstruct
    void init() {
        for (String code : Roles.TOUS) {
            if (roleDao.findByCode(code).isEmpty()) {
                roleDao.save(new Role(code, LIBELLES.get(code)));
            }
        }
        String[][] niveaux = {{"L1", "Licence 1"}, {"L2", "Licence 2"}, {"L3", "Licence 3"}, {"M1", "Master 1"}, {"M2", "Master 2"}};
        for (int i = 0; i < niveaux.length; i++) {
            if (niveauDao.findByCode(niveaux[i][0]).isEmpty()) {
                Niveau n = new Niveau();
                n.setCode(niveaux[i][0]);
                n.setLibelle(niveaux[i][1]);
                n.setOrdre(i + 1);
                niveauDao.save(n);
            }
        }
        if (!utilisateurDao.existsByLogin("admin")) {
            // mot de passe initial : -Dunimanager.admin.password=... (sinon valeur par défaut à changer immédiatement)
            String mdp = System.getProperty("unimanager.admin.password", "Admin@2025!");
            Utilisateur admin = new Utilisateur();
            admin.setLogin("admin");
            admin.setEmail("admin@unimanager.local");
            admin.setNomComplet("Administrateur Système");
            admin.setMotDePasse(Passwords.hash(mdp));
            admin.getRoles().add(roleDao.findByCode(Roles.ADMIN).orElseThrow());
            utilisateurDao.save(admin);
            LOG.warning("Compte 'admin' créé : changez son mot de passe (menu « Mon profil »).");
        }
    }
}
