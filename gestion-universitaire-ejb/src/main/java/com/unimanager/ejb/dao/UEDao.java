package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.UE;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class UEDao extends AbstractDao<UE> {
    public UEDao() {
        super(UE.class);
    }

    public List<UE> findByClasse(Long classeId) {
        return em.createQuery("SELECT u FROM UE u WHERE u.classe.id = :c ORDER BY u.semestre, u.code", UE.class)
                .setParameter("c", classeId).getResultList();
    }

    public List<UE> findAllOrdered() {
        return em.createQuery("SELECT u FROM UE u ORDER BY u.classe.code, u.semestre, u.code", UE.class).getResultList();
    }

    public java.util.Optional<com.unimanager.ejb.entity.UE> findByCode(String code) {
        return first(em.createQuery("SELECT u FROM UE u WHERE u.code = :c", UE.class).setParameter("c", code).getResultList());
    }

    public boolean existsByCode(String code) {
        return em.createQuery("SELECT COUNT(u) FROM UE u WHERE u.code = :c", Long.class)
                .setParameter("c", code).getSingleResult() > 0;
    }
}
