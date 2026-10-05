package com.unimanager.ejb.calcul;

import com.unimanager.ejb.entity.Decision;
import lombok.Value;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcul des moyennes — logique pure, sans dépendance au conteneur (testable en JUnit).
 * <ul>
 *   <li>moyenne d'une UE = somme(note x coefficient) / somme(coefficients)</li>
 *   <li>moyenne générale = somme(moyenne UE x crédits) / somme(crédits)</li>
 *   <li>UE validée si moyenne UE >= seuil ; ADMIS si moyenne générale >= seuil</li>
 * </ul>
 * Une note absente rend l'UE (et donc le résultat) INCOMPLET : aucune moyenne n'est inventée.
 */
public final class MoyenneCalculator {

    private MoyenneCalculator() {
    }

    /**
     * Règles de décision (paramétrables dans les paramètres système) :
     * <ul>
     *   <li>moyenne >= seuilValidation et tous les crédits validés : <b>Admis</b></li>
     *   <li>moyenne >= seuilValidation et crédits validés >= pourcentageCreditsDette % : <b>Admis avec dette</b></li>
     *   <li>moyenne >= seuilValidation mais trop peu de crédits, ou moyenne >= seuilRedoublement : <b>Redouble</b></li>
     *   <li>moyenne < seuilRedoublement : <b>Ajourné</b></li>
     * </ul>
     */
    @Value
    public static class Regles {
        BigDecimal seuilValidation;
        BigDecimal seuilRedoublement;
        int pourcentageCreditsDette;

        public static Regles parDefaut() {
            return new Regles(BigDecimal.TEN, new BigDecimal("8"), 75);
        }
    }

    @Value
    public static class MatiereInput {
        String code;
        String intitule;
        BigDecimal coefficient;
        /** null si la note n'a pas encore été saisie */
        BigDecimal note;
    }

    @Value
    public static class UeInput {
        String code;
        String intitule;
        int credits;
        List<MatiereInput> matieres;
    }

    @Value
    public static class UeResultat {
        String code;
        String intitule;
        int credits;
        /** null si UE incomplète */
        BigDecimal moyenne;
        boolean validee;
        boolean complete;
        List<MatiereInput> matieres;
    }

    @Value
    public static class Resultat {
        /** null si résultat incomplet */
        BigDecimal moyenneGenerale;
        int creditsValides;
        int creditsTotal;
        boolean complet;
        Decision decision;
        String mention;
        List<UeResultat> ues;
    }

    public static Resultat calculer(List<UeInput> ues, BigDecimal seuil) {
        return calculer(ues, new Regles(seuil, Regles.parDefaut().getSeuilRedoublement(), Regles.parDefaut().getPourcentageCreditsDette()));
    }

    public static Resultat calculer(List<UeInput> ues, Regles regles) {
        BigDecimal seuil = regles.getSeuilValidation();
        List<UeResultat> resultats = new ArrayList<>();
        BigDecimal sommePonderee = BigDecimal.ZERO;
        int creditsTotal = 0;
        int creditsValides = 0;
        boolean complet = !ues.isEmpty();

        for (UeInput ue : ues) {
            creditsTotal += ue.getCredits();
            BigDecimal somme = BigDecimal.ZERO;
            BigDecimal coefs = BigDecimal.ZERO;
            boolean ueComplete = !ue.getMatieres().isEmpty();
            for (MatiereInput m : ue.getMatieres()) {
                if (m.getNote() == null) {
                    ueComplete = false;
                    continue;
                }
                somme = somme.add(m.getNote().multiply(m.getCoefficient()));
                coefs = coefs.add(m.getCoefficient());
            }
            BigDecimal moyenneUe = null;
            boolean validee = false;
            if (ueComplete && coefs.signum() > 0) {
                moyenneUe = somme.divide(coefs, 2, RoundingMode.HALF_UP);
                validee = moyenneUe.compareTo(seuil) >= 0;
                sommePonderee = sommePonderee.add(moyenneUe.multiply(BigDecimal.valueOf(ue.getCredits())));
                if (validee) {
                    creditsValides += ue.getCredits();
                }
            } else {
                ueComplete = false;
                complet = false;
            }
            resultats.add(new UeResultat(ue.getCode(), ue.getIntitule(), ue.getCredits(), moyenneUe, validee, ueComplete, ue.getMatieres()));
        }

        if (!complet || creditsTotal == 0) {
            return new Resultat(null, creditsValides, creditsTotal, false, Decision.INCOMPLET, null, resultats);
        }
        BigDecimal moyenneGenerale = sommePonderee.divide(BigDecimal.valueOf(creditsTotal), 2, RoundingMode.HALF_UP);
        Decision decision = decider(moyenneGenerale, creditsValides, creditsTotal, regles);
        return new Resultat(moyenneGenerale, creditsValides, creditsTotal, true, decision, mention(moyenneGenerale), resultats);
    }

    public static Decision decider(BigDecimal moyenne, int creditsValides, int creditsTotal, Regles r) {
        if (moyenne.compareTo(r.getSeuilValidation()) >= 0) {
            if (creditsValides >= creditsTotal) {
                return Decision.ADMIS;
            }
            return creditsValides * 100 >= r.getPourcentageCreditsDette() * creditsTotal
                    ? Decision.ADMIS_AVEC_DETTE : Decision.REDOUBLE;
        }
        return moyenne.compareTo(r.getSeuilRedoublement()) >= 0 ? Decision.REDOUBLE : Decision.AJOURNE;
    }

    public static String mention(BigDecimal moyenne) {
        if (moyenne == null) return null;
        double m = moyenne.doubleValue();
        if (m >= 16) return "Très Bien";
        if (m >= 14) return "Bien";
        if (m >= 12) return "Assez Bien";
        if (m >= 10) return "Passable";
        return "Insuffisant";
    }
}
