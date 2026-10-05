package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.*;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class BulletinDao extends AbstractDao<Bulletin> {
    public BulletinDao() {
        super(Bulletin.class);
    }

    public List<Bulletin> findByEtudiantAnnee(Long etudiantId, String annee) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.etudiant.id = :e AND b.anneeAcademique = :a "
                        + "ORDER BY b.session, b.type DESC, b.semestre", Bulletin.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList();
    }

    public List<Bulletin> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.etudiant.id = :e "
                        + "ORDER BY b.anneeAcademique DESC, b.session, b.type DESC, b.semestre", Bulletin.class)
                .setParameter("e", etudiantId).getResultList();
    }

    /** Un bulletin quelconque existe-t-il pour cet étudiant dans cette session ? (verrouille les notes) */
    public boolean existsPourSession(Long etudiantId, String annee, SessionNote session) {
        return em.createQuery("SELECT COUNT(b) FROM Bulletin b WHERE b.etudiant.id = :e AND b.anneeAcademique = :a AND b.session = :s", Long.class)
                .setParameter("e", etudiantId).setParameter("a", annee).setParameter("s", session).getSingleResult() > 0;
    }

    public boolean classeValidee(Long classeId, String annee, SessionNote session) {
        return em.createQuery("SELECT COUNT(b) FROM Bulletin b WHERE b.classe.id = :c AND b.anneeAcademique = :a "
                        + "AND b.session = :s AND b.type = com.unimanager.ejb.entity.TypeBulletin.ANNUEL", Long.class)
                .setParameter("c", classeId).setParameter("a", annee).setParameter("s", session).getSingleResult() > 0;
    }

    public List<Bulletin> findAnnuelsClasse(Long classeId, String annee, SessionNote session) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.classe.id = :c AND b.anneeAcademique = :a AND b.session = :s "
                        + "AND b.type = com.unimanager.ejb.entity.TypeBulletin.ANNUEL ORDER BY b.rang", Bulletin.class)
                .setParameter("c", classeId).setParameter("a", annee).setParameter("s", session).getResultList();
    }

    /** Bulletins annuels de l'année (classe, filière et niveau sont chargés : associations ManyToOne). */
    public List<Bulletin> findAnnuelsAnnee(String annee) {
        return em.createQuery("SELECT b FROM Bulletin b "
                        + "WHERE b.anneeAcademique = :a AND b.type = com.unimanager.ejb.entity.TypeBulletin.ANNUEL", Bulletin.class)
                .setParameter("a", annee).getResultList();
    }

    public List<Bulletin> findBulletinsClasse(Long classeId, String annee, SessionNote session) {
        return em.createQuery("SELECT b FROM Bulletin b WHERE b.classe.id = :c AND b.anneeAcademique = :a AND b.session = :s "
                        + "ORDER BY b.etudiant.nom, b.etudiant.prenom, b.type DESC, b.semestre", Bulletin.class)
                .setParameter("c", classeId).setParameter("a", annee).setParameter("s", session).getResultList();
    }

    public Optional<Bulletin> findAnnuel(Long etudiantId, String annee, SessionNote session) {
        return first(em.createQuery("SELECT b FROM Bulletin b WHERE b.etudiant.id = :e AND b.anneeAcademique = :a AND b.session = :s "
                        + "AND b.type = com.unimanager.ejb.entity.TypeBulletin.ANNUEL", Bulletin.class)
                .setParameter("e", etudiantId).setParameter("a", annee).setParameter("s", session).getResultList());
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
