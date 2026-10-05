package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.NotificationInterneDao;
import com.unimanager.ejb.entity.NotificationInterne;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.util.List;

/** Notifications affichées dans l'application. La création est interne (MDB) ; la lecture est limitée à l'appelant. */
@Stateless
public class NotificationInterneService {

    @Inject
    private NotificationInterneDao dao;
    @Inject
    private IdentiteService identite;

    @PermitAll
    public void creer(String login, String titre, String message) {
        NotificationInterne n = new NotificationInterne();
        n.setLogin(login);
        n.setTitre(titre.length() > 200 ? titre.substring(0, 200) : titre);
        n.setMessage(message.length() > 1500 ? message.substring(0, 1500) : message);
        dao.save(n);
    }

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public List<NotificationInterne> mesNotifications(int max) {
        return dao.recentes(identite.login(), max);
    }

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public long nombreNonLues() {
        return dao.nonLues(identite.login());
    }

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public void marquerToutesLues() {
        dao.marquerToutesLues(identite.login());
    }

    @RolesAllowed({Roles.ADMIN, Roles.SCOLARITE, Roles.COMPTABLE, Roles.ENSEIGNANT, Roles.ETUDIANT, Roles.DIRECTEUR})
    public void marquerLue(Long id) {
        dao.marquerLue(identite.login(), id);
    }
}
