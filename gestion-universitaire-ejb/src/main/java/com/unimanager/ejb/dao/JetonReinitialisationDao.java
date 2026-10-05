package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.JetonReinitialisation;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class JetonReinitialisationDao {

    @PersistenceContext(unitName = "UniManagerPU")
    private EntityManager em;

    public void save(JetonReinitialisation j) {
        em.persist(j);
    }

    public Optional<JetonReinitialisation> findByHash(String hash) {
        return em.createQuery("SELECT j FROM JetonReinitialisation j WHERE j.jetonHash = :h", JetonReinitialisation.class)
                .setParameter("h", hash).getResultList().stream().findFirst();
    }

    /** Jetons créés depuis la date donnée (limitation du nombre de demandes). */
    public long countDepuis(Long utilisateurId, LocalDateTime depuis) {
        return em.createQuery("SELECT COUNT(j) FROM JetonReinitialisation j WHERE j.utilisateur.id = :u AND j.dateCreation > :d", Long.class)
                .setParameter("u", utilisateurId).setParameter("d", depuis).getSingleResult();
    }

    public List<JetonReinitialisation> actifs(Long utilisateurId) {
        return em.createQuery("SELECT j FROM JetonReinitialisation j WHERE j.utilisateur.id = :u AND j.utilise = false", JetonReinitialisation.class)
                .setParameter("u", utilisateurId).getResultList();
    }
}
