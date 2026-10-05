package com.unimanager.ejb.report;

import com.unimanager.ejb.dto.LigneBulletin;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Génération PDF avec JasperReports (templates .jrxml dans /reports, compilés une seule fois).
 * Classe sans dépendance au conteneur : testable en JUnit.
 */
public final class PdfGenerator {

    private static final Map<String, JasperReport> COMPILED = new ConcurrentHashMap<>();

    static {
        // Évite les erreurs sur les serveurs sans polices système
        System.setProperty("java.awt.headless", "true");
        System.setProperty("net.sf.jasperreports.awt.ignore.missing.font", "true");
    }

    private PdfGenerator() {
    }

    /** Bulletin ou relevé de notes. Le paramètre "titre" distingue les deux documents. */
    public static byte[] bulletin(Map<String, Object> parametres, List<LigneBulletin> lignes) {
        return generer("bulletin.jrxml", parametres, new JRBeanCollectionDataSource(lignes));
    }

    /** Reçu de paiement. */
    public static byte[] recu(Map<String, Object> parametres) {
        return generer("recu.jrxml", parametres, new JREmptyDataSource(1));
    }

    private static byte[] generer(String template, Map<String, Object> parametres,
                                  net.sf.jasperreports.engine.JRDataSource source) {
        try {
            JasperReport report = COMPILED.computeIfAbsent(template, PdfGenerator::compile);
            JasperPrint print = JasperFillManager.fillReport(report, new HashMap<>(parametres), source);
            return JasperExportManager.exportReportToPdf(print);
        } catch (JRException e) {
            throw new IllegalStateException("Génération PDF impossible (" + template + ")", e);
        }
    }

    private static JasperReport compile(String template) {
        try (InputStream in = PdfGenerator.class.getResourceAsStream("/reports/" + template)) {
            if (in == null) {
                throw new IllegalStateException("Template introuvable : " + template);
            }
            return JasperCompileManager.compileReport(in);
        } catch (IOException | JRException e) {
            throw new IllegalStateException("Compilation du template impossible : " + template, e);
        }
    }
}
