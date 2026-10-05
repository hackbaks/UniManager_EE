package com.unimanager.ejb.config;

import com.unimanager.ejb.calcul.MoyenneCalculator;
import com.unimanager.ejb.exception.BusinessException;
import com.unimanager.ejb.service.AuditService;
import com.unimanager.ejb.security.Roles;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Singleton Session Bean : cache applicatif.
 * <ul>
 *   <li>paramètres système (année académique, frais universitaires...) chargés une fois en mémoire</li>
 *   <li>cache générique à durée de vie (statistiques du tableau de bord) pour réduire les accès BD</li>
 * </ul>
 */
@Singleton
@Startup
@Lock(LockType.READ)
@PermitAll
public class ConfigurationSystem {

    public static final String ANNEE_ACADEMIQUE = "annee.academique";
    public static final String FRAIS_INSCRIPTION = "frais.inscription";
    public static final String FRAIS_SCOLARITE = "frais.scolarite";
    public static final String SEUIL_VALIDATION = "seuil.validation";
    public static final String SEUIL_REDOUBLEMENT = "seuil.redoublement";
    public static final String CREDITS_DETTE_PCT = "dette.credits.pct";
    public static final String URL_APPLICATION = "application.url";
    public static final String LOGIN_MAX_ECHECS = "login.max.echecs";
    public static final String LOGIN_VERROUILLAGE_MIN = "login.verrouillage.minutes";
    public static final String DEVISE = "devise";
    public static final String UNIVERSITE = "universite.nom";
    public static final String MAIL_EXPEDITEUR = "mail.expediteur";

    private static final Logger LOG = Logger.getLogger(ConfigurationSystem.class.getName());

    private final Map<String, String> parametres = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @Inject
    private ParametreRepository repository;

    @Inject
    private AuditService audit;

    private static final class CacheEntry {
        final Object value;
        final long expiresAt;

        CacheEntry(Object value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    @PostConstruct
    void init() {
        parametres.putAll(valeursParDefaut());
        try {
            parametres.putAll(repository.chargerTout());
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Chargement des paramètres impossible, valeurs par défaut utilisées", e);
        }
        LOG.info("ConfigurationSystem initialisé : année académique " + anneeAcademique());
    }

    private static Map<String, String> valeursParDefaut() {
        LocalDate now = LocalDate.now();
        int debut = now.getMonthValue() >= 9 ? now.getYear() : now.getYear() - 1;
        Map<String, String> d = new LinkedHashMap<>();
        d.put(ANNEE_ACADEMIQUE, debut + "-" + (debut + 1));
        d.put(FRAIS_INSCRIPTION, "50000");
        d.put(FRAIS_SCOLARITE, "300000");
        d.put(SEUIL_VALIDATION, "10");
        d.put(SEUIL_REDOUBLEMENT, "8");
        d.put(CREDITS_DETTE_PCT, "75");
        d.put(URL_APPLICATION, "http://localhost:8080/unimanager");
        d.put(LOGIN_MAX_ECHECS, "5");
        d.put(LOGIN_VERROUILLAGE_MIN, "15");
        d.put(DEVISE, "FCFA");
        d.put(UNIVERSITE, "UniManager University");
        d.put(MAIL_EXPEDITEUR, "no-reply@unimanager.local");
        return d;
    }

    public String get(String cle) {
        return parametres.get(cle);
    }

    public Map<String, String> tous() {
        return new LinkedHashMap<>(new java.util.TreeMap<>(parametres));
    }

    public String anneeAcademique() {
        return parametres.get(ANNEE_ACADEMIQUE);
    }

    public BigDecimal fraisInscription() {
        return decimal(FRAIS_INSCRIPTION);
    }

    public BigDecimal fraisScolarite() {
        return decimal(FRAIS_SCOLARITE);
    }

    public BigDecimal fraisTotal() {
        return fraisInscription().add(fraisScolarite());
    }

    /** Frais totaux dus pour une classe : valeurs propres à la classe, sinon valeurs par défaut des paramètres. */
    public BigDecimal fraisTotal(com.unimanager.ejb.entity.Classe c) {
        BigDecimal ins = c.getFraisInscription() != null ? c.getFraisInscription() : fraisInscription();
        BigDecimal sco = c.getFraisScolarite() != null ? c.getFraisScolarite() : fraisScolarite();
        return ins.add(sco);
    }

    public BigDecimal seuilValidation() {
        return decimal(SEUIL_VALIDATION);
    }

    /** Règles de décision du jury (admis / admis avec dette / redouble / ajourné). */
    public MoyenneCalculator.Regles regles() {
        return new MoyenneCalculator.Regles(seuilValidation(), decimal(SEUIL_REDOUBLEMENT),
                decimal(CREDITS_DETTE_PCT).intValue());
    }

    /** URL publique de l'application (liens des emails) : fixée par l'administrateur, jamais déduite d'une requête. */
    public String urlApplication() {
        String u = parametres.get(URL_APPLICATION);
        return u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }

    public int maxEchecsConnexion() {
        return Math.max(1, decimal(LOGIN_MAX_ECHECS).intValue());
    }

    public int dureeVerrouillageMinutes() {
        return Math.max(1, decimal(LOGIN_VERROUILLAGE_MIN).intValue());
    }

    public String devise() {
        return parametres.get(DEVISE);
    }

    private BigDecimal decimal(String cle) {
        try {
            return new BigDecimal(parametres.get(cle));
        } catch (NumberFormatException | NullPointerException e) {
            return new BigDecimal(valeursParDefaut().get(cle));
        }
    }

    @RolesAllowed(Roles.ADMIN)
    @Lock(LockType.WRITE)
    public void definir(String cle, String valeur) {
        if (!valeursParDefaut().containsKey(cle)) {
            throw new BusinessException("Paramètre inconnu : " + cle);
        }
        if (valeur == null || valeur.isBlank()) {
            throw new BusinessException("La valeur de '" + cle + "' est obligatoire");
        }
        String v = valeur.trim();
        if (ANNEE_ACADEMIQUE.equals(cle) && !v.matches("\\d{4}-\\d{4}")) {
            throw new BusinessException("L'année académique doit avoir la forme 2025-2026");
        }
        if (FRAIS_INSCRIPTION.equals(cle) || FRAIS_SCOLARITE.equals(cle) || SEUIL_VALIDATION.equals(cle)
                || SEUIL_REDOUBLEMENT.equals(cle) || CREDITS_DETTE_PCT.equals(cle)
                || LOGIN_MAX_ECHECS.equals(cle) || LOGIN_VERROUILLAGE_MIN.equals(cle)) {
            try {
                if (new BigDecimal(v).signum() < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                throw new BusinessException("'" + cle + "' doit être un nombre positif");
            }
        }
        String ancienne = parametres.get(cle);
        repository.enregistrer(cle, v);
        parametres.put(cle, v);
        audit.logChange("PARAMETRE_MODIFIE", "ParametreSysteme", cle, "Modification du paramètre " + cle, ancienne, v);
        invalidate("");
    }

    /** Ouvre une nouvelle année académique (clôture de l'année précédente par le Directeur). */
    @RolesAllowed({Roles.DIRECTEUR, Roles.ADMIN})
    @Lock(LockType.WRITE)
    public void ouvrirAnnee(String nouvelleAnnee) {
        if (nouvelleAnnee == null || !nouvelleAnnee.matches("\\d{4}-\\d{4}")) {
            throw new BusinessException("L'année académique doit avoir la forme 2026-2027");
        }
        String ancienne = parametres.get(ANNEE_ACADEMIQUE);
        repository.enregistrer(ANNEE_ACADEMIQUE, nouvelleAnnee);
        parametres.put(ANNEE_ACADEMIQUE, nouvelleAnnee);
        audit.logChange("ANNEE_OUVERTE", "ParametreSysteme", ANNEE_ACADEMIQUE, "Ouverture de l'année académique", ancienne, nouvelleAnnee);
        invalidate("");
    }

    /** Retourne la valeur en cache ou la calcule (durée de vie en secondes). */
    @SuppressWarnings("unchecked")
    public <T> T cached(String key, long ttlSeconds, Supplier<T> loader) {
        long now = System.currentTimeMillis();
        CacheEntry e = cache.get(key);
        if (e != null && e.expiresAt > now) {
            return (T) e.value;
        }
        T value = loader.get();
        cache.put(key, new CacheEntry(value, now + ttlSeconds * 1000));
        return value;
    }

    /** Invalide toutes les entrées dont la clé commence par le préfixe donné. */
    public void invalidate(String prefix) {
        cache.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
