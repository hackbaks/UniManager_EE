package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Classe;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class ClasseDao extends AbstractDao<Classe> {
    public ClasseDao() {
        super(Classe.class);
    }

    public List<Classe> findAllOrdered() {
        return em.createQuery("SELECT c FROM Classe c ORDER BY c.code", Classe.class).getResultList();
    }

    public boolean existsByCode(String code) {
        return em.createQuery("SELECT COUNT(c) FROM Classe c WHERE c.code = :c", Long.class)
                .setParameter("c", code).getSingleResult() > 0;
    }
}
