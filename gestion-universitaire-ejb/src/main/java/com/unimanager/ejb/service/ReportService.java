package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.BulletinDao;
import com.unimanager.ejb.dao.InscriptionDao;
import com.unimanager.ejb.dao.PaiementDao;
import com.unimanager.ejb.dto.LigneBulletin;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.Inscription;
import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.entity.TypeBulletin;
import com.unimanager.ejb.entity.Paiement;
import com.unimanager.ejb.report.PdfGenerator;
import com.unimanager.ejb.report.TableExport;
import com.unimanager.ejb.calcul.MoyenneCalculator.MatiereInput;
import com.unimanager.ejb.calcul.MoyenneCalculator.UeResultat;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Prépare les données des documents PDF (bulletins, relevés, reçus). Bean interne : accès contrôlé en amont. */
@Stateless
@PermitAll
public class ReportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Inject
    private BulletinDao bulletinDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private InscriptionDao inscriptionDao;
    @Inject
    private CalculMoyenneService calcul;
    @Inject
    private ConfigurationSystem config;

    /** Bulletin semestriel ou annuel selon le type du bulletin. */
    public byte[] bulletinPdf(Long bulletinId) {
        Bulletin b = bulletinDao.require(bulletinId);
        String titre = b.getType() == TypeBulletin.SEMESTRIEL
                ? "BULLETIN SEMESTRIEL — SEMESTRE " + b.getSemestre() : "BULLETIN ANNUEL";
        return document(b, titre);
    }

    /** Relevé de notes de l'année (tous semestres) pour la session du bulletin. */
    public byte[] relevePdf(Long bulletinId) {
        Bulletin b = bulletinDao.require(bulletinId);
        // le relevé porte sur l'année complète : on s'appuie sur le bulletin annuel de la même session
        Bulletin annuel = bulletinDao.findByEtudiantAnnee(b.getEtudiant().getId(), b.getAnneeAcademique()).stream()
                .filter(x -> x.getType() == TypeBulletin.ANNUEL && x.getSession() == b.getSession())
                .findFirst().orElse(b);
        return document(annuel, "RELEVÉ DE NOTES");
    }

    private byte[] document(Bulletin b, String titre) {
        if (b.getSession() == SessionNote.RATTRAPAGE) {
            titre += " — SESSION DE RATTRAPAGE";
        }
        // les notes sont verrouillées après validation : le recalcul redonne les mêmes valeurs
        boolean releve = titre.startsWith("RELEVÉ");
        ResultatEtudiant r = calcul.pourEtudiant(b.getEtudiant().getId(), b.getAnneeAcademique(), b.getSession(),
                releve ? 0 : b.getSemestre());

        List<LigneBulletin> lignes = new ArrayList<>();
        for (UeResultat ue : r.getCalcul().getUes()) {
            String moyUe = ue.getMoyenne() == null ? "—" : ue.getMoyenne().toPlainString();
            String credits = ue.isValidee() ? ue.getCredits() + "" : "0/" + ue.getCredits();
            for (MatiereInput m : ue.getMatieres()) {
                lignes.add(new LigneBulletin(ue.getCode() + " " + ue.getIntitule(), m.getIntitule(),
                        m.getCoefficient().stripTrailingZeros().toPlainString(),
                        m.getNote() == null ? "—" : m.getNote().toPlainString(), moyUe, credits));
            }
        }
        Map<String, Object> p = new HashMap<>();
        p.put("universite", config.get(ConfigurationSystem.UNIVERSITE));
        p.put("titre", titre);
        p.put("etudiantNom", b.getEtudiant().getNomComplet());
        p.put("matricule", b.getEtudiant().getMatricule());
        p.put("classe", b.getClasse().getLibelle());
        p.put("annee", b.getAnneeAcademique());
        p.put("moyenne", releve ? r.getCalcul().getMoyenneGenerale().toPlainString() : b.getMoyenneGenerale().toPlainString());
        p.put("mention", b.getMention());
        p.put("decision", b.getDecision().getLibelle());
        p.put("rang", b.getRang() + " / " + b.getEffectif());
        p.put("credits", b.getCreditsValides() + " / " + b.getCreditsTotal());
        p.put("dateEdition", LocalDate.now().format(DATE));
        p.put("signataire", "Le Directeur des Études");
        return PdfGenerator.bulletin(p, lignes);
    }

    public byte[] recuPdf(Long paiementId) {
        Paiement pay = paiementDao.require(paiementId);
        Long etudiantId = pay.getEtudiant().getId();
        BigDecimal paye = paiementDao.sumByEtudiantAnnee(etudiantId, pay.getAnneeAcademique());
        BigDecimal du = inscriptionDao.findByEtudiantAnnee(etudiantId, pay.getAnneeAcademique())
                .map(Inscription::getFraisTotal).orElse(BigDecimal.ZERO);
        Map<String, Object> p = new HashMap<>();
        p.put("universite", config.get(ConfigurationSystem.UNIVERSITE));
        p.put("reference", pay.getReference());
        p.put("date", pay.getDatePaiement().format(DATE_HEURE));
        p.put("etudiantNom", pay.getEtudiant().getNomComplet());
        p.put("matricule", pay.getEtudiant().getMatricule());
        p.put("motif", pay.getMotif().name());
        p.put("mode", pay.getMode().name());
        p.put("tranche", "Versement n°" + pay.getTranche());
        p.put("montantTotal", TableExport.montant(du));
        p.put("montant", TableExport.montant(pay.getMontant()));
        p.put("devise", config.devise());
        p.put("annee", pay.getAnneeAcademique());
        p.put("totalPaye", TableExport.montant(paye));
        p.put("solde", TableExport.montant(du.subtract(paye).max(BigDecimal.ZERO)));
        p.put("caissier", pay.getEnregistrePar());
        return PdfGenerator.recu(p);
    }
}
