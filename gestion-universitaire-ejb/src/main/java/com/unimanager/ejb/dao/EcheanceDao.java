package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.EcheancePrevue;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class EcheanceDao extends AbstractDao<EcheancePrevue> {
    public EcheanceDao() {
        super(EcheancePrevue.class);
    }

    public List<EcheancePrevue> findByEtudiantAnnee(Long etudiantId, String annee) {
        return em.createQuery("SELECT e FROM EcheancePrevue e WHERE e.etudiant.id = :e AND e.anneeAcademique = :a ORDER BY e.numero", EcheancePrevue.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList();
    }

    public List<EcheancePrevue> findByAnnee(String annee) {
        return em.createQuery("SELECT e FROM EcheancePrevue e WHERE e.anneeAcademique = :a ORDER BY e.etudiant.id, e.numero", EcheancePrevue.class)
                .setParameter("a", annee).getResultList();
    }

    public void supprimerPlan(Long etudiantId, String annee) {
        findByEtudiantAnnee(etudiantId, annee).forEach(this::remove);
        em.flush();
    }
}
