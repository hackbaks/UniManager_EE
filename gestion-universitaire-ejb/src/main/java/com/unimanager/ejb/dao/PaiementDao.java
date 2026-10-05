package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Paiement;
import jakarta.ejb.Stateless;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class PaiementDao extends AbstractDao<Paiement> {
    public PaiementDao() {
        super(Paiement.class);
    }

    public List<Paiement> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT p FROM Paiement p WHERE p.etudiant.id = :e ORDER BY p.datePaiement DESC", Paiement.class)
                .setParameter("e", etudiantId).getResultList();
    }

    public List<Paiement> findByAnnee(String annee) {
        return em.createQuery("SELECT p FROM Paiement p WHERE p.anneeAcademique = :a AND p.annule = false ORDER BY p.datePaiement DESC", Paiement.class)
                .setParameter("a", annee).getResultList();
    }

    public List<Paiement> findRecents(int max) {
        return em.createQuery("SELECT p FROM Paiement p ORDER BY p.datePaiement DESC, p.id DESC", Paiement.class)
                .setMaxResults(max).getResultList();
    }

    public Optional<Paiement> findByReference(String ref) {
        return first(em.createQuery("SELECT p FROM Paiement p WHERE p.reference = :r", Paiement.class)
                .setParameter("r", ref).getResultList());
    }

    public List<Paiement> findByEtudiantAnneeAsc(Long etudiantId, String annee) {
        return em.createQuery("SELECT p FROM Paiement p WHERE p.etudiant.id = :e AND p.anneeAcademique = :a AND p.annule = false ORDER BY p.tranche, p.id", Paiement.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList();
    }

    /** Plus grand numéro de versement attribué (annulés compris, pour ne jamais réutiliser un numéro). */
    public int maxTranche(Long etudiantId, String annee) {
        Integer m = em.createQuery("SELECT MAX(p.tranche) FROM Paiement p WHERE p.etudiant.id = :e AND p.anneeAcademique = :a", Integer.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getSingleResult();
        return m == null ? 0 : m;
    }

    public BigDecimal sumByAnnee(String annee) {
        BigDecimal r = em.createQuery("SELECT SUM(p.montant) FROM Paiement p WHERE p.anneeAcademique = :a AND p.annule = false", BigDecimal.class)
                .setParameter("a", annee).getSingleResult();
        return r == null ? BigDecimal.ZERO : r;
    }

    public BigDecimal sumByEtudiantAnnee(Long etudiantId, String annee) {
        BigDecimal r = em.createQuery("SELECT SUM(p.montant) FROM Paiement p WHERE p.etudiant.id = :e AND p.anneeAcademique = :a AND p.annule = false", BigDecimal.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getSingleResult();
        return r == null ? BigDecimal.ZERO : r;
    }
}
