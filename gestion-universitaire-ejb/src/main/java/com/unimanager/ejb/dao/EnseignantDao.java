package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Enseignant;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class EnseignantDao extends AbstractDao<Enseignant> {
    public EnseignantDao() {
        super(Enseignant.class);
    }

    public List<Enseignant> findAllOrdered() {
        return em.createQuery("SELECT e FROM Enseignant e ORDER BY e.nomComplet", Enseignant.class).getResultList();
    }

    public Optional<Enseignant> findByLogin(String login) {
        return first(em.createQuery("SELECT e FROM Enseignant e WHERE e.utilisateur.login = :l", Enseignant.class)
                .setParameter("l", login).getResultList());
    }
}
