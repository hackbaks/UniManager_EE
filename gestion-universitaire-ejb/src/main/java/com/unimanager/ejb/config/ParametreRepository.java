package com.unimanager.ejb.config;

import com.unimanager.ejb.entity.ParametreSysteme;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.HashMap;
import java.util.Map;

/** Bean CDI transactionnel (JTA via @Transactional) : accès aux paramètres persistés. */
@ApplicationScoped
public class ParametreRepository {

    @PersistenceContext(unitName = "UniManagerPU")
    private EntityManager em;

    @Transactional(Transactional.TxType.REQUIRED)
    public Map<String, String> chargerTout() {
        Map<String, String> map = new HashMap<>();
        em.createQuery("SELECT p FROM ParametreSysteme p", ParametreSysteme.class)
                .getResultList().forEach(p -> map.put(p.getCle(), p.getValeur()));
        return map;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public void enregistrer(String cle, String valeur) {
        ParametreSysteme p = em.find(ParametreSysteme.class, cle);
        if (p == null) {
            em.persist(new ParametreSysteme(cle, valeur));
        } else {
            p.setValeur(valeur);
        }
    }
}
