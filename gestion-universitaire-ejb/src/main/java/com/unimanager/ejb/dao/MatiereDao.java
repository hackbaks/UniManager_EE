package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Matiere;
import jakarta.ejb.Stateless;

import java.util.List;

@Stateless
@PermitAll
public class MatiereDao extends AbstractDao<Matiere> {
    public MatiereDao() {
        super(Matiere.class);
    }

    public List<Matiere> findByClasse(Long classeId) {
        return em.createQuery("SELECT m FROM Matiere m WHERE m.ue.classe.id = :c ORDER BY m.ue.semestre, m.ue.code, m.code", Matiere.class)
                .setParameter("c", classeId).getResultList();
    }

    public List<Matiere> findByEnseignant(Long enseignantId) {
        return em.createQuery("SELECT m FROM Matiere m WHERE m.enseignant.id = :e ORDER BY m.ue.classe.code, m.code", Matiere.class)
                .setParameter("e", enseignantId).getResultList();
    }

    public List<Matiere> findAllOrdered() {
        return em.createQuery("SELECT m FROM Matiere m ORDER BY m.ue.classe.code, m.ue.code, m.code", Matiere.class).getResultList();
    }

    public long countByUe(Long ueId) {
        return em.createQuery("SELECT COUNT(m) FROM Matiere m WHERE m.ue.id = :u", Long.class)
                .setParameter("u", ueId).getSingleResult();
    }

    public boolean existsByCode(String code) {
        return em.createQuery("SELECT COUNT(m) FROM Matiere m WHERE m.code = :c", Long.class)
                .setParameter("c", code).getSingleResult() > 0;
    }
}
