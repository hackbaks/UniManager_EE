package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.AuditLog;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
@PermitAll
public class AuditLogDao {

    @PersistenceContext(unitName = "UniManagerPU")
    private EntityManager em;

    public void save(AuditLog log) {
        em.persist(log);
    }

    public List<AuditLog> search(String utilisateur, String action, int max) {
        StringBuilder jpql = new StringBuilder("SELECT a FROM AuditLog a WHERE 1=1");
        if (utilisateur != null && !utilisateur.isBlank()) jpql.append(" AND LOWER(a.utilisateur) LIKE :u");
        if (action != null && !action.isBlank()) jpql.append(" AND LOWER(a.action) LIKE :a");
        jpql.append(" ORDER BY a.dateAction DESC, a.id DESC");
        var q = em.createQuery(jpql.toString(), AuditLog.class);
        if (utilisateur != null && !utilisateur.isBlank()) q.setParameter("u", "%" + utilisateur.trim().toLowerCase() + "%");
        if (action != null && !action.isBlank()) q.setParameter("a", "%" + action.trim().toLowerCase() + "%");
        return q.setMaxResults(max).getResultList();
    }
}
