package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Role;
import jakarta.ejb.Stateless;

import java.util.Optional;

@Stateless
@PermitAll
public class RoleDao extends AbstractDao<Role> {
    public RoleDao() {
        super(Role.class);
    }

    public Optional<Role> findByCode(String code) {
        return first(em.createQuery("SELECT r FROM Role r WHERE r.code = :c", Role.class)
                .setParameter("c", code).getResultList());
    }
}
