package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.BulletinPdf;
import com.unimanager.ejb.entity.Decision;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class BulletinDao extends AbstractDao<Bulletin> {
    public BulletinDao() {
        super(Bulletin.class);
    }

    public Optional<Bulletin> findByEtudiantAnnee(Long etudiantId, String annee) {
        return first(em.createQuery("SELECT b FROM Bulletin b WHERE b.etudiant.id = :e AND b.anneeAcademique = :a", Bulletin.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList());
    }

    public List<Bulletin> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.etudiant.id = :e ORDER BY b.anneeAcademique DESC", Bulletin.class)
                .setParameter("e", etudiantId).getResultList();
    }

    public List<Bulletin> findByClasseAnnee(Long classeId, String annee) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.classe.id = :c AND b.anneeAcademique = :a ORDER BY b.rang", Bulletin.class)
                .setParameter("c", classeId).setParameter("a", annee).getResultList();
    }

    public long countByAnnee(String annee) {
        return em.createQuery("SELECT COUNT(b) FROM Bulletin b WHERE b.anneeAcademique = :a", Long.class)
                .setParameter("a", annee).getSingleResult();
    }

    public long countByAnneeDecision(String annee, Decision d) {
        return em.createQuery("SELECT COUNT(b) FROM Bulletin b WHERE b.anneeAcademique = :a AND b.decision = :d", Long.class)
                .setParameter("a", annee).setParameter("d", d).getSingleResult();
    }

    public Optional<BulletinPdf> findPdf(Long bulletinId) {
        return first(em.createQuery("SELECT p FROM BulletinPdf p WHERE p.bulletin.id = :b", BulletinPdf.class)
                .setParameter("b", bulletinId).getResultList());
    }

    public void savePdf(BulletinPdf pdf) {
        if (pdf.getId() == null) {
            em.persist(pdf);
        } else {
            em.merge(pdf);
        }
    }
}
