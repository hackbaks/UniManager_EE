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

    public Optional<Utilisateur> findByEmail(String email) {
        return first(em.createQuery("SELECT u FROM Utilisateur u WHERE LOWER(u.email) = :e ORDER BY u.id", Utilisateur.class)
                .setParameter("e", email.toLowerCase()).setMaxResults(1).getResultList());
    }

    public List<Utilisateur> findByRole(String code) {
        return em.createQuery("SELECT u FROM Utilisateur u JOIN u.roles r WHERE r.code = :c AND u.actif = true", Utilisateur.class)
                .setParameter("c", code).getResultList();
    }

    public boolean existsByLogin(String login) {
        return em.createQuery("SELECT COUNT(u) FROM Utilisateur u WHERE u.login = :l", Long.class)
                .setParameter("l", login).getSingleResult() > 0;
    }

    public List<Utilisateur> findAllOrdered() {
        return em.createQuery("SELECT u FROM Utilisateur u ORDER BY u.login", Utilisateur.class).getResultList();
    }
}
