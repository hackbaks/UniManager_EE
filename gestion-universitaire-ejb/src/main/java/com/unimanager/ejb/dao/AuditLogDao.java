package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.AuditLog;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.util.List;

@Stateless
@PermitAll
public class AuditLogDao {

    @PersistenceContext(unitName = "UniManagerPU")
    private EntityManager em;

    public void save(AuditLog log) {
        em.persist(log);
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    public List<AuditLog> search(String utilisateur, String action, LocalDateTime du, LocalDateTime au, int max) {
        StringBuilder jpql = new StringBuilder("SELECT a FROM AuditLog a WHERE 1=1");
        if (!vide(utilisateur)) jpql.append(" AND LOWER(a.utilisateur) LIKE :u");
        if (!vide(action)) jpql.append(" AND LOWER(a.action) LIKE :a");
        if (du != null) jpql.append(" AND a.dateAction >= :du");
        if (au != null) jpql.append(" AND a.dateAction < :au");
        jpql.append(" ORDER BY a.dateAction DESC, a.id DESC");
        var q = em.createQuery(jpql.toString(), AuditLog.class);
        if (!vide(utilisateur)) q.setParameter("u", "%" + utilisateur.trim().toLowerCase() + "%");
        if (!vide(action)) q.setParameter("a", "%" + action.trim().toLowerCase() + "%");
        if (du != null) q.setParameter("du", du);
        if (au != null) q.setParameter("au", au);
        return q.setMaxResults(max).getResultList();
    }

    /** Historique d'un étudiant : actions sur sa fiche, ou citant son matricule. */
    public List<AuditLog> historiqueEtudiant(Long etudiantId, String matricule, int max) {
        boolean avecMatricule = !vide(matricule);
        var q = em.createQuery("SELECT a FROM AuditLog a WHERE (a.entite = 'Etudiant' AND a.entiteId = :id)"
                + (avecMatricule ? " OR LOWER(a.details) LIKE :like" : "") + " ORDER BY a.dateAction DESC, a.id DESC", AuditLog.class)
                .setParameter("id", String.valueOf(etudiantId));
        if (avecMatricule) q.setParameter("like", "%" + matricule.toLowerCase() + "%");
        return q.setMaxResults(max).getResultList();
    }
}
