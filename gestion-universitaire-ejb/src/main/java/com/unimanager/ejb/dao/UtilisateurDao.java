package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Utilisateur;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class UtilisateurDao extends AbstractDao<Utilisateur> {
    public UtilisateurDao() {
        super(Utilisateur.class);
    }

    public Optional<Utilisateur> findByLogin(String login) {
        return first(em.createQuery("SELECT u FROM Utilisateur u WHERE u.login = :l", Utilisateur.class)
                .setParameter("l", login).getResultList());
    }

    public boolean existsByLogin(String login) {
        return em.createQuery("SELECT COUNT(u) FROM Utilisateur u WHERE u.login = :l", Long.class)
                .setParameter("l", login).getSingleResult() > 0;
    }

    public List<Utilisateur> findAllOrdered() {
        return em.createQuery("SELECT u FROM Utilisateur u ORDER BY u.login", Utilisateur.class).getResultList();
    }
}
