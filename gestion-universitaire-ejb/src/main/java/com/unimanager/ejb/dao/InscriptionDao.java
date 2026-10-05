package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Inscription;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class InscriptionDao extends AbstractDao<Inscription> {
    public InscriptionDao() {
        super(Inscription.class);
    }

    public Optional<Inscription> findByEtudiantAnnee(Long etudiantId, String annee) {
        return first(em.createQuery("SELECT i FROM Inscription i WHERE i.etudiant.id = :e AND i.anneeAcademique = :a", Inscription.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList());
    }

    public List<Inscription> findByClasseAnnee(Long classeId, String annee) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.classe.id = :c AND i.anneeAcademique = :a "
                        + "ORDER BY i.etudiant.nom, i.etudiant.prenom", Inscription.class)
                .setParameter("c", classeId).setParameter("a", annee).getResultList();
    }

    public List<Inscription> findByAnnee(String annee) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.anneeAcademique = :a ORDER BY i.dateInscription DESC", Inscription.class)
                .setParameter("a", annee).getResultList();
    }

    public List<Inscription> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.etudiant.id = :e ORDER BY i.anneeAcademique DESC", Inscription.class)
                .setParameter("e", etudiantId).getResultList();
    }

    public long countByAnnee(String annee) {
        return em.createQuery("SELECT COUNT(i) FROM Inscription i WHERE i.anneeAcademique = :a", Long.class)
                .setParameter("a", annee).getSingleResult();
    }

    public java.math.BigDecimal sumFraisByAnnee(String annee) {
        java.math.BigDecimal r = em.createQuery("SELECT SUM(i.fraisTotal) FROM Inscription i WHERE i.anneeAcademique = :a", java.math.BigDecimal.class)
                .setParameter("a", annee).getSingleResult();
        return r == null ? java.math.BigDecimal.ZERO : r;
    }
}
