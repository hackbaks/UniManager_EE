package com.unimanager.ejb.dao;

import jakarta.annotation.security.PermitAll;
import com.unimanager.ejb.dto.CritereRecherche;
import com.unimanager.ejb.entity.*;
import jakarta.ejb.Stateless;

import java.util.List;
import java.util.Optional;

@Stateless
@PermitAll
public class EtudiantDao extends AbstractDao<Etudiant> {
    public EtudiantDao() {
        super(Etudiant.class);
    }

    /**
     * Recherche avancée. Les filtres filière / classe / statut d'inscription portent sur les inscriptions
     * de l'année demandée (année courante par défaut, fournie par l'appelant).
     */
    public List<Etudiant> rechercher(CritereRecherche c, String anneeCourante, int max) {
        return this.<Etudiant>requete(c, anneeCourante, false, 0, max).getResultList();
    }

    /** Page de résultats (page à partir de 1) avec le nombre total de correspondances. */
    public com.unimanager.ejb.dto.PageResultat<Etudiant> rechercherPage(CritereRecherche c, String anneeCourante, int page, int taille) {
        int p = Math.max(1, page);
        long total = this.<Long>requete(c, anneeCourante, true, 0, 0).getSingleResult();
        List<Etudiant> elements = this.<Etudiant>requete(c, anneeCourante, false, (p - 1) * taille, taille).getResultList();
        return new com.unimanager.ejb.dto.PageResultat<>(elements, total, p, taille);
    }

    @SuppressWarnings("unchecked")
    private <T> jakarta.persistence.TypedQuery<T> requete(CritereRecherche c, String anneeCourante, boolean compter, int debut, int max) {
        String annee = c.getAnnee() == null || c.getAnnee().isBlank() ? anneeCourante : c.getAnnee().trim();
        StringBuilder jpql = new StringBuilder(compter ? "SELECT COUNT(e) FROM Etudiant e WHERE 1=1" : "SELECT e FROM Etudiant e WHERE 1=1");
        if (!c.isInclureArchives()) {
            jpql.append(" AND e.archive = false");
        }
        boolean q = c.getQ() != null && !c.getQ().isBlank();
        if (q) {
            jpql.append(" AND (LOWER(e.nom) LIKE :q OR LOWER(e.prenom) LIKE :q OR LOWER(e.matricule) LIKE :q OR LOWER(e.email) LIKE :q)");
        }
        CritereRecherche.StatutRecherche st = c.getStatutInscription();
        String base = " FROM Inscription i WHERE i.etudiant = e AND i.anneeAcademique = :annee";
        if (c.getClasseId() != null) base += " AND i.classe.id = :classe";
        if (c.getFiliereId() != null) base += " AND i.classe.filiere.id = :filiere";
        boolean filtreStructure = c.getClasseId() != null || c.getFiliereId() != null;
        boolean utiliseAnnee = st != null || filtreStructure;
        if (st == CritereRecherche.StatutRecherche.NON_INSCRIT) {
            jpql.append(" AND NOT EXISTS (SELECT i.id").append(base).append(")");
        } else if (st != null) {
            jpql.append(" AND EXISTS (SELECT i.id").append(base).append(" AND i.statut = :statut)");
        } else if (filtreStructure) {
            jpql.append(" AND EXISTS (SELECT i.id").append(base).append(")");
        }
        if (!compter) {
            jpql.append(" ORDER BY e.nom, e.prenom, e.id");
        }
        jakarta.persistence.TypedQuery<T> query = (jakarta.persistence.TypedQuery<T>) (compter
                ? em.createQuery(jpql.toString(), Long.class) : em.createQuery(jpql.toString(), Etudiant.class));
        if (q) query.setParameter("q", "%" + c.getQ().trim().toLowerCase() + "%");
        if (utiliseAnnee) query.setParameter("annee", annee);
        if (c.getClasseId() != null) query.setParameter("classe", c.getClasseId());
        if (c.getFiliereId() != null) query.setParameter("filiere", c.getFiliereId());
        if (st == CritereRecherche.StatutRecherche.INSCRIT) query.setParameter("statut", StatutInscription.VALIDEE);
        if (st == CritereRecherche.StatutRecherche.EN_ATTENTE) query.setParameter("statut", StatutInscription.EN_ATTENTE);
        if (!compter) {
            query.setFirstResult(debut);
            query.setMaxResults(max);
        }
        return query;
    }

    /** Étudiants au dossier validé, non archivés, sans aucune inscription pour l'année. */
    public List<Etudiant> nonInscrits(String annee) {
        return em.createQuery("SELECT e FROM Etudiant e WHERE e.archive = false AND e.statut = com.unimanager.ejb.entity.StatutDossier.VALIDE "
                        + "AND NOT EXISTS (SELECT i.id FROM Inscription i WHERE i.etudiant = e AND i.anneeAcademique = :a) "
                        + "ORDER BY e.nom, e.prenom", Etudiant.class)
                .setParameter("a", annee).getResultList();
    }

    public Optional<EtudiantPhoto> findPhoto(Long etudiantId) {
        return first(em.createQuery("SELECT p FROM EtudiantPhoto p WHERE p.etudiant.id = :e", EtudiantPhoto.class)
                .setParameter("e", etudiantId).getResultList());
    }

    public void savePhoto(EtudiantPhoto p) {
        if (p.getId() == null) em.persist(p); else em.merge(p);
    }

    public void removePhoto(EtudiantPhoto p) {
        em.remove(em.contains(p) ? p : em.merge(p));
    }

    public long countActifs() {
        return em.createQuery("SELECT COUNT(e) FROM Etudiant e WHERE e.archive = false", Long.class).getSingleResult();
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
