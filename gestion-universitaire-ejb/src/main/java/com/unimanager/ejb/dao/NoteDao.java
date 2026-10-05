package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.entity.Note;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class NoteDao extends AbstractDao<Note> {
    public NoteDao() {
        super(Note.class);
    }

    public Optional<Note> find(Long etudiantId, Long matiereId, String annee) {
        return first(em.createQuery("SELECT n FROM Note n WHERE n.etudiant.id = :e AND n.matiere.id = :m AND n.anneeAcademique = :a", Note.class)
                .setParameter("e", etudiantId).setParameter("m", matiereId).setParameter("a", annee).getResultList());
    }

    public List<Note> findByMatiere(Long matiereId, String annee) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.etudiant WHERE n.matiere.id = :m AND n.anneeAcademique = :a", Note.class)
                .setParameter("m", matiereId).setParameter("a", annee).getResultList();
    }

    public List<Note> findByEtudiant(Long etudiantId) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.matiere WHERE n.etudiant.id = :e ORDER BY n.anneeAcademique DESC, n.matiere.code", Note.class)
                .setParameter("e", etudiantId).getResultList();
    }

    public List<Note> findByEtudiantAnnee(Long etudiantId, String annee) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.matiere WHERE n.etudiant.id = :e AND n.anneeAcademique = :a", Note.class)
                .setParameter("e", etudiantId).setParameter("a", annee).getResultList();
    }

    public List<Note> findByClasseAnnee(Long classeId, String annee) {
        return em.createQuery("SELECT n FROM Note n JOIN FETCH n.etudiant JOIN FETCH n.matiere "
                        + "WHERE n.matiere.ue.classe.id = :c AND n.anneeAcademique = :a", Note.class)
                .setParameter("c", classeId).setParameter("a", annee).getResultList();
    }

    public long countByMatiere(Long matiereId) {
        return em.createQuery("SELECT COUNT(n) FROM Note n WHERE n.matiere.id = :m", Long.class)
                .setParameter("m", matiereId).getSingleResult();
    }
}
