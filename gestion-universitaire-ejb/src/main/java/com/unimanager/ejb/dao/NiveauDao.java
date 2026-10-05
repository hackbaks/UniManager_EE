package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.Niveau;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class NiveauDao extends AbstractDao<Niveau> {
    public NiveauDao() {
        super(Niveau.class);
    }

    public List<Niveau> findAllOrdered() {
        return em.createQuery("SELECT n FROM Niveau n ORDER BY n.ordre, n.code", Niveau.class).getResultList();
    }

    public Optional<Niveau> findByCode(String code) {
        return first(em.createQuery("SELECT n FROM Niveau n WHERE n.code = :c", Niveau.class)
                .setParameter("c", code).getResultList());
    }
}
