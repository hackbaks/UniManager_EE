package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.entity.StatutDossier;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class EtudiantDao extends AbstractDao<Etudiant> {
    public EtudiantDao() {
        super(Etudiant.class);
    }

    /** Recherche par nom, prénom, matricule ou email (insensible à la casse). */
    public List<Etudiant> search(String q, int max) {
        if (q == null || q.isBlank()) {
            return em.createQuery("SELECT e FROM Etudiant e ORDER BY e.dateCreation DESC, e.id DESC", Etudiant.class)
                    .setMaxResults(max).getResultList();
        }
        return em.createQuery("SELECT e FROM Etudiant e WHERE LOWER(e.nom) LIKE :q OR LOWER(e.prenom) LIKE :q "
                        + "OR LOWER(e.matricule) LIKE :q OR LOWER(e.email) LIKE :q ORDER BY e.nom, e.prenom", Etudiant.class)
                .setParameter("q", "%" + q.trim().toLowerCase() + "%")
                .setMaxResults(max).getResultList();
    }

    public Optional<Etudiant> findByLogin(String login) {
        return first(em.createQuery("SELECT e FROM Etudiant e WHERE e.utilisateur.login = :l", Etudiant.class)
                .setParameter("l", login).getResultList());
    }

    public boolean existsByEmail(String email) {
        return em.createQuery("SELECT COUNT(e) FROM Etudiant e WHERE LOWER(e.email) = :m", Long.class)
                .setParameter("m", email.toLowerCase()).getSingleResult() > 0;
    }

    public long countByStatut(StatutDossier statut) {
        return em.createQuery("SELECT COUNT(e) FROM Etudiant e WHERE e.statut = :s", Long.class)
                .setParameter("s", statut).getSingleResult();
    }
}
