package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import com.unimanager.ejb.dao.ClasseDao;
import com.unimanager.ejb.dao.PaiementDao;
import com.unimanager.ejb.dto.ResultatEtudiant;
import com.unimanager.ejb.calcul.MoyenneCalculator.UeResultat;
import com.unimanager.ejb.entity.Classe;
import com.unimanager.ejb.entity.Paiement;
import com.unimanager.ejb.entity.SessionNote;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Exports Excel (Apache POI). */
@Stateless
public class ExportService {

    @Inject
    private CalculMoyenneService calcul;
    @Inject
    private ClasseDao classeDao;
    @Inject
    private PaiementDao paiementDao;
    @Inject
    private ConfigurationSystem config;

    /** Colonnes et lignes de la délibération (partagées par les exports Excel et PDF). */
    private com.unimanager.ejb.dto.Rapport tableauDeliberation(Long classeId, SessionNote session, int semestre) {
        Classe classe = classeDao.require(classeId);
        List<ResultatEtudiant> resultats = calcul.pourClasse(classeId, config.anneeAcademique(), session, semestre);
        if (resultats.isEmpty()) {
            throw new BusinessException("Aucun étudiant inscrit dans cette classe");
        }
        List<String> colonnes = new java.util.ArrayList<>(List.of("Rang", "Matricule", "Nom", "Prénom"));
        for (UeResultat ue : resultats.get(0).getCalcul().getUes()) colonnes.add(ue.getCode());
        colonnes.addAll(List.of("Moyenne", "Crédits validés", "Mention", "Décision"));
        List<List<String>> lignes = new java.util.ArrayList<>();
        for (ResultatEtudiant re : resultats) {
            List<String> l = new java.util.ArrayList<>();
            l.add(re.getRang() > 0 ? String.valueOf(re.getRang()) : "");
            l.add(re.getEtudiant().getMatricule());
            l.add(re.getEtudiant().getNom());
            l.add(re.getEtudiant().getPrenom());
            for (UeResultat ue : re.getCalcul().getUes()) l.add(ue.getMoyenne() == null ? "" : ue.getMoyenne().toPlainString());
            l.add(re.getCalcul().getMoyenneGenerale() == null ? "" : re.getCalcul().getMoyenneGenerale().toPlainString());
            l.add(re.getCalcul().getCreditsValides() + "/" + re.getCalcul().getCreditsTotal());
            l.add(re.getCalcul().getMention() == null ? "" : re.getCalcul().getMention());
            l.add(re.getCalcul().getDecision().getLibelle());
            lignes.add(l);
        }
        String periode = semestre == 0 ? "année complète" : "semestre " + semestre;
        return new com.unimanager.ejb.dto.Rapport(null, "Délibération " + classe.getCode() + " — " + periode + " — "
                + session.getLibelle().toLowerCase() + " — " + config.anneeAcademique(), colonnes, lignes);
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public byte[] deliberationXlsx(Long classeId, SessionNote session, int semestre) {
        var t = tableauDeliberation(classeId, session, semestre);
        return com.unimanager.ejb.report.TableExport.xlsx(t.getTitre(), t.getColonnes(), t.getLignes());
    }

    @RolesAllowed(Roles.DIRECTEUR)
    public byte[] deliberationPdf(Long classeId, SessionNote session, int semestre) {
        var t = tableauDeliberation(classeId, session, semestre);
        return com.unimanager.ejb.report.TableExport.pdf(t.getTitre(), config.get(ConfigurationSystem.UNIVERSITE)
                + " — procès-verbal de délibération", t.getColonnes(), t.getLignes());
    }

    @RolesAllowed({Roles.COMPTABLE, Roles.ADMIN, Roles.DIRECTEUR})
    public byte[] paiementsXlsx() {
        String annee = config.anneeAcademique();
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Paiements " + annee);
            CellStyle header = headerStyle(wb);
            Row h = sheet.createRow(0);
            String[] titres = {"Référence", "Date", "Matricule", "Étudiant", "Motif", "Mode", "Montant (" + config.devise() + ")", "Caissier"};
            for (int i = 0; i < titres.length; i++) cell(h, i, titres[i], header);
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            int r = 1;
            for (Paiement p : paiementDao.findByAnnee(annee)) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(p.getReference());
                row.createCell(1).setCellValue(p.getDatePaiement().format(f));
                row.createCell(2).setCellValue(p.getEtudiant().getMatricule());
                row.createCell(3).setCellValue(p.getEtudiant().getNomComplet());
                row.createCell(4).setCellValue(p.getMotif().name());
                row.createCell(5).setCellValue(p.getMode().name());
                row.createCell(6).setCellValue(p.getMontant().doubleValue());
                row.createCell(7).setCellValue(p.getEnregistrePar());
            }
            for (int i = 0; i < titres.length; i++) sheet.autoSizeColumn(i);
            return toBytes(wb);
        } catch (IOException e) {
            throw new IllegalStateException("Export Excel impossible", e);
        }
    }

    private static CellStyle headerStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        CellStyle s = wb.createCellStyle();
        s.setFont(font);
        s.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private static void cell(Row row, int col, String value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(value);
        c.setCellStyle(style);
    }

    private static byte[] toBytes(Workbook wb) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return out.toByteArray();
    }
}
