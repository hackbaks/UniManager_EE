package com.unimanager.ejb.session;

import com.unimanager.ejb.entity.Classe;
import com.unimanager.ejb.entity.Etudiant;
import com.unimanager.ejb.entity.TypeInscription;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import com.unimanager.ejb.service.EtudiantService;
import com.unimanager.ejb.service.InscriptionService;
import com.unimanager.ejb.service.ReferentielService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateful;
import jakarta.ejb.StatefulTimeout;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;
import lombok.Value;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Stateful Session Bean : « panier d'inscription académique ».
 * L'agent de scolarité compose un lot d'inscriptions/réinscriptions puis le valide en une fois.
 * L'état vit autant que la session HTTP (@SessionScoped CDI) ou 30 minutes d'inactivité.
 */
@Stateful
@SessionScoped
@StatefulTimeout(value = 30, unit = TimeUnit.MINUTES)
@RolesAllowed(Roles.SCOLARITE)
public class InscriptionSession implements Serializable {
    private static final long serialVersionUID = 1L;

    @Value
    public static class Ligne implements Serializable {
        private static final long serialVersionUID = 1L;
        Long etudiantId;
        String matricule;
        String etudiantNom;
        Long classeId;
        String classeLibelle;
        TypeInscription type;
        /** message d'erreur de la dernière validation, null si aucune */
        String erreur;
    }

    private final List<Ligne> panier = new ArrayList<>();

    @Inject
    private InscriptionService inscriptionService;
    @Inject
    private EtudiantService etudiantService;
    @Inject
    private ReferentielService referentielService;

    public void ajouter(Long etudiantId, Long classeId, TypeInscription type) {
        if (etudiantId == null || classeId == null || type == null) {
            throw new BusinessException("Étudiant, classe et type sont obligatoires");
        }
        if (panier.stream().anyMatch(l -> l.getEtudiantId().equals(etudiantId))) {
            throw new BusinessException("Cet étudiant est déjà dans le panier");
        }
        Etudiant e = etudiantService.trouver(etudiantId);
        Classe c = referentielService.trouverClasse(classeId);
        panier.add(new Ligne(e.getId(), e.getMatricule(), e.getNomComplet(), c.getId(), c.getLibelle(), type, null));
    }

    public void retirer(Long etudiantId) {
        panier.removeIf(l -> l.getEtudiantId().equals(etudiantId));
    }

    public List<Ligne> contenu() {
        return new ArrayList<>(panier);
    }

    public int taille() {
        return panier.size();
    }

    public void vider() {
        panier.clear();
    }

    /**
     * Valide le panier. Chaque inscription a sa propre transaction : une ligne en erreur
     * n'annule pas les autres, elle reste dans le panier avec son message.
     *
     * @return nombre d'inscriptions enregistrées
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public int valider() {
        int ok = 0;
        List<Ligne> restantes = new ArrayList<>();
        Iterator<Ligne> it = panier.iterator();
        while (it.hasNext()) {
            Ligne l = it.next();
            try {
                inscriptionService.inscrire(l.getEtudiantId(), l.getClasseId(), l.getType());
                ok++;
            } catch (BusinessException ex) {
                restantes.add(new Ligne(l.getEtudiantId(), l.getMatricule(), l.getEtudiantNom(), l.getClasseId(),
                        l.getClasseLibelle(), l.getType(), ex.getMessage()));
            }
        }
        panier.clear();
        panier.addAll(restantes);
        return ok;
    }
}
