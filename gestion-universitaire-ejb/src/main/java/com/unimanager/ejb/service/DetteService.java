package com.unimanager.ejb.service;

import com.unimanager.ejb.dao.DetteDao;
import com.unimanager.ejb.entity.DetteUE;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.time.LocalDateTime;
import java.util.List;

/** UE à rattraper des étudiants « Admis avec dette ». Les dettes sont créées à la clôture de l'année. */
@Stateless
public class DetteService {

    @Inject
    private DetteDao detteDao;
    @Inject
    private IdentiteService identite;
    @Inject
    private AuditService audit;

    @RolesAllowed({Roles.DIRECTEUR, Roles.SCOLARITE, Roles.ADMIN, Roles.ETUDIANT})
    public List<DetteUE> dettesDe(Long etudiantId) {
        identite.verifierAccesEtudiant(etudiantId);
        return detteDao.findByEtudiant(etudiantId);
    }

    /** Le Directeur constate que l'UE a été rattrapée. */
    @RolesAllowed(Roles.DIRECTEUR)
    public void solder(Long detteId) {
        DetteUE d = detteDao.require(detteId);
        if (d.isSoldee()) {
            throw new BusinessException("Cette dette est déjà soldée");
        }
        d.setSoldee(true);
        d.setDateSolde(LocalDateTime.now());
        d.setSoldePar(identite.login());
        audit.logChange("DETTE_SOLDEE", "DetteUE", d.getId(), "Dette " + d.getUe().getCode() + " de " + d.getEtudiant().getNomComplet(),
                "à rattraper", "soldée");
    }
}
