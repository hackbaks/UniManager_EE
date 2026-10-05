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

    /** Inscriptions VALIDÉES d'une classe (celles qui comptent pour les notes et délibérations). */
    public List<Inscription> findByClasseAnnee(Long classeId, String annee) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.classe.id = :c AND i.anneeAcademique = :a "
                        + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.VALIDEE "
                        + "ORDER BY i.etudiant.nom, i.etudiant.prenom", Inscription.class)
                .setParameter("c", classeId).setParameter("a", annee).getResultList();
    }

    public List<Inscription> findByAnneeValidees(String annee) {
        return em.createQuery("SELECT i FROM Inscription i WHERE i.anneeAcademique = :a "
                        + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.VALIDEE "
                        + "ORDER BY i.classe.code, i.etudiant.nom", Inscription.class)
                .setParameter("a", annee).getResultList();
    }

    /** classeId -> effectif (inscriptions validées). */
    public java.util.Map<Long, Long> effectifsParClasse(String annee) {
        java.util.Map<Long, Long> map = new java.util.HashMap<>();
        for (Object[] row : em.createQuery("SELECT i.classe.id, COUNT(i) FROM Inscription i WHERE i.anneeAcademique = :a "
                + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.VALIDEE GROUP BY i.classe.id", Object[].class)
                .setParameter("a", annee).getResultList()) {
            map.put((Long) row[0], (Long) row[1]);
        }
        return map;
    }

    /** Années académiques ayant au moins une inscription, de la plus récente à la plus ancienne. */
    public List<String> anneesDisponibles() {
        return em.createQuery("SELECT DISTINCT i.anneeAcademique FROM Inscription i ORDER BY i.anneeAcademique DESC", String.class).getResultList();
    }

    public long countEnAttente(String annee) {
        return em.createQuery("SELECT COUNT(i) FROM Inscription i WHERE i.anneeAcademique = :a "
                        + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.EN_ATTENTE", Long.class)
                .setParameter("a", annee).getSingleResult();
    }

    public long countByEtudiantAvantAnnee(Long etudiantId, String annee) {
        return em.createQuery("SELECT COUNT(i) FROM Inscription i WHERE i.etudiant.id = :e AND i.anneeAcademique <> :a", Long.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getSingleResult();
    }

    public void saveHistorique(com.unimanager.ejb.entity.HistoriqueInscription h) {
        em.persist(h);
    }

    public List<com.unimanager.ejb.entity.HistoriqueInscription> historiqueEtudiant(Long etudiantId) {
        return em.createQuery("SELECT h FROM HistoriqueInscription h WHERE h.inscription.etudiant.id = :e ORDER BY h.dateChangement DESC",
                        com.unimanager.ejb.entity.HistoriqueInscription.class)
                .setParameter("e", etudiantId).getResultList();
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
        return em.createQuery("SELECT COUNT(i) FROM Inscription i WHERE i.anneeAcademique = :a "
                        + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.VALIDEE", Long.class)
                .setParameter("a", annee).getSingleResult();
    }

    public java.math.BigDecimal sumFraisByAnnee(String annee) {
        java.math.BigDecimal r = em.createQuery("SELECT SUM(i.fraisTotal) FROM Inscription i WHERE i.anneeAcademique = :a "
                + "AND i.statut = com.unimanager.ejb.entity.StatutInscription.VALIDEE", java.math.BigDecimal.class)
                .setParameter("a", annee).getSingleResult();
        return r == null ? java.math.BigDecimal.ZERO : r;
    }
}
