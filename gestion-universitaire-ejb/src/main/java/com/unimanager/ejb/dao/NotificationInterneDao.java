package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.NotificationInterne;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
@PermitAll
public class NotificationInterneDao {

    @PersistenceContext(unitName = "UniManagerPU")
    private EntityManager em;

    public void save(NotificationInterne n) {
        em.persist(n);
    }

    public List<NotificationInterne> recentes(String login, int max) {
        return em.createQuery("SELECT n FROM NotificationInterne n WHERE n.login = :l ORDER BY n.dateCreation DESC, n.id DESC", NotificationInterne.class)
                .setParameter("l", login).setMaxResults(max).getResultList();
    }

    public long nonLues(String login) {
        return em.createQuery("SELECT COUNT(n) FROM NotificationInterne n WHERE n.login = :l AND n.lue = false", Long.class)
                .setParameter("l", login).getSingleResult();
    }

    public int marquerToutesLues(String login) {
        return em.createQuery("UPDATE NotificationInterne n SET n.lue = true WHERE n.login = :l AND n.lue = false")
                .setParameter("l", login).executeUpdate();
    }

    public int marquerLue(String login, Long id) {
        return em.createQuery("UPDATE NotificationInterne n SET n.lue = true WHERE n.login = :l AND n.id = :id")
                .setParameter("l", login).setParameter("id", id).executeUpdate();
    }
}
