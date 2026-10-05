package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Filiere;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class FiliereDao extends AbstractDao<Filiere> {
    public FiliereDao() {
        super(Filiere.class);
    }

    public List<Filiere> findAllOrdered() {
        return em.createQuery("SELECT f FROM Filiere f ORDER BY f.code", Filiere.class).getResultList();
    }

    public boolean existsByCode(String code) {
        return em.createQuery("SELECT COUNT(f) FROM Filiere f WHERE f.code = :c", Long.class)
                .setParameter("c", code).getSingleResult() > 0;
    }
}
