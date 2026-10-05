package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.DetteUE;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class DetteDao extends AbstractDao<DetteUE> {
    public DetteDao() {
        super(DetteUE.class);
    }

    public List<DetteUE> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT d FROM DetteUE d WHERE d.etudiant.id = :e ORDER BY d.anneeOrigine DESC, d.ue.code", DetteUE.class)
                .setParameter("e", etudiantId).getResultList();
    }

    public boolean existe(Long etudiantId, Long ueId, String anneeOrigine) {
        return em.createQuery("SELECT COUNT(d) FROM DetteUE d WHERE d.etudiant.id = :e AND d.ue.id = :u AND d.anneeOrigine = :a", Long.class)
                .setParameter("e", etudiantId).setParameter("u", ueId).setParameter("a", anneeOrigine).getSingleResult() > 0;
    }

    public long countNonSoldees() {
        return em.createQuery("SELECT COUNT(d) FROM DetteUE d WHERE d.soldee = false", Long.class).getSingleResult();
    }
}
