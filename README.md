# UniManager EE — Plateforme de gestion universitaire

Application Jakarta EE 10 (WildFly 37, PostgreSQL) : inscriptions, paiements, notes, délibérations,
bulletins PDF, notifications email asynchrones.

## Architecture MVC en 4 couches

```
Vue (JSP)  →  Contrôleur (Servlet / JAX-RS)  →  Modèle : EJB métier  →  JPA/Hibernate  →  PostgreSQL
```

```
gestion-universitaire/                     (parent Maven)
├── gestion-universitaire-ejb/             ── MODÈLE
│   └── com.unimanager.ejb
│       ├── entity/      Entités JPA (Utilisateur, Role, Etudiant, Enseignant, Filiere, Classe, UE, Matiere,
│       │                Inscription, Paiement, Note, Bulletin, AuditLog...)
│       ├── dao/         Accès aux données (JPQL)
│       ├── service/     Services EJB @Stateless (règles métier, sécurité @RolesAllowed, audit)
│       ├── session/     @Stateful  InscriptionSession (panier d'inscription)
│       ├── config/      @Singleton ConfigurationSystem (paramètres + cache), DataInitializer
│       ├── mdb/         @MessageDriven BulletinGeneratorMDB, NotificationMDB
│       ├── calcul/      MoyenneCalculator (calcul pur, testé en JUnit)
│       ├── report/      PdfGenerator (JasperReports)   +   resources/reports/*.jrxml
│       └── dto, util, exception, security
├── gestion-universitaire-web/
│   ├── com.unimanager.web.controller/     ── CONTRÔLEURS  (servlets MVC : Login, Dashboard, Etudiant, FicheEtudiant, Photo,
│   │                                         Inscription, Paiement, Referentiel, Enseignant, Cours, Note, Deliberation,
│   │                                         Resultat, Rapport, Notification, Utilisateur, Parametre, Audit)
│   ├── com.unimanager.web.controller.api/ ── CONTRÔLEURS REST (JAX-RS : /api/auth, etudiants, notes, paiements, bulletins)
│   ├── com.unimanager.web.filter/         Filtres : encodage UTF-8, en-têtes de sécurité, CSRF, pastille de notifications
│   └── webapp/WEB-INF/views/              ── VUES (JSP + JSTL, mise en page layout/header|footer)
└── gestion-universitaire-ear/             Assemblage → gestion-universitaire.ear
```

Un contrôleur lit la requête, appelle un service EJB (le modèle), dépose le résultat en attribut de requête
puis délègue l'affichage à une vue JSP. Les vues n'appellent jamais le modèle directement.

## Fonctionnalités (15 modules)

| Module | Contenu |
|---|---|
| 1. Authentification et rôles | création et modification de comptes, connexion/déconnexion (Elytron + BCrypt), **verrouillage après 5 échecs** (15 min, appliqué aussi par Elytron), changement de mot de passe, **« mot de passe oublié » par lien à usage unique**, politique de mot de passe, attribution des rôles, désactivation d'un compte |
| 2. Étudiants | enregistrement, modification, fiche, **recherche avancée** (matricule, nom, filière, classe, année, statut d'inscription), **archivage/restauration**, **photo d'identité** (JPEG/PNG ≤ 1 Mo), sexe, adresse |
| 3. Filières et classes | filières, **niveaux L1 à M2**, classes (frais propres à la classe optionnels), affectation des étudiants via les inscriptions, **effectifs** |
| 4. Enseignants | enregistrement, affectation aux matières, cours enseignés, classes attribuées (vue Directeur et vue Enseignant) |
| 5. Matières et UE | UE (crédits, semestre), matières, coefficients, affectation à une classe (via l'UE) et à un enseignant |
| 6. Inscriptions | inscription et réinscription (panier Stateful), **validation**, **annulation**, **changement de classe**, **historique**, **clôture d'année** (pré-inscription des admis dans la classe suivante, redoublants, dettes UE) |
| 7. Paiements | frais par classe, **paiement en plusieurs tranches** (échéancier : versement n°, cumul, reste), **annulation de paiement**, **échéancier prévisionnel avec suivi des retards**, reçus PDF, soldes |
| 8. Notes | saisie, modification et **import Excel** par l'enseignant, **validation des notes** (verrouillage), déverrouillage par le Directeur, **sessions normale et de rattrapage** (réservée aux non-admis, meilleure note retenue), moyennes et crédits automatiques |
| 9. Délibération | moyennes **semestrielles** et **annuelles**, décision automatique (Admis / Admis avec dette / Ajourné / Redouble), classement |
| 10. Bulletins PDF | bulletin semestriel, bulletin annuel, relevé de notes (infos étudiant, notes, moyennes, rang, décision) ; **archive ZIP** de tous les bulletins d'une classe ; délibération exportable en Excel et **PDF** |
| 11. Tableaux de bord | Admin (étudiants, enseignants, utilisateurs, inscriptions) · Comptabilité (encaissé, reste, recettes par mois/motif) · Direction (taux de réussite, classement des filières, effectifs par niveau) |
| 12. Notifications | confirmation d'inscription, validation de paiement, publication des résultats, disponibilité du bulletin — par **email** et **notification interne** (cloche 🔔) |
| 13. Recherche avancée | écran Étudiants et `GET /api/etudiants?q&filiereId&classeId&annee&statut&archives` |
| 14. Audit | qui, quand, quelle action, **ancienne valeur → nouvelle valeur** (notes, fiches, rôles, classes, paramètres...) ; filtres utilisateur/action/**période** ; **historique d'un étudiant** |
| 15. Rapports | étudiants inscrits / non inscrits / débiteurs, taux de réussite par classe et par filière, recettes ; export **PDF** et **Excel**, pour **toute année académique** |

### Décision du jury (règles par défaut, modifiables dans *Paramètres*)

| Décision | Condition |
|---|---|
| Admis | moyenne ≥ `seuil.validation` (10) et tous les crédits validés |
| Admis avec dette | moyenne ≥ 10, au moins `dette.credits.pct` % (75) des crédits validés |
| Redouble | moyenne ≥ 10 mais trop peu de crédits, ou moyenne ≥ `seuil.redoublement` (8) |
| Ajourné | moyenne < 8 |

Une UE est validée si sa moyenne ≥ 10. Moyenne d'UE = Σ(note × coef) / Σ coef ; moyenne générale = Σ(moyenne UE × crédits) / Σ crédits.
Une note manquante rend le résultat *Incomplet* : rien n'est calculé ni validé. Pour le **taux de réussite**, « réussite » =
Admis ou Admis avec dette ; un étudiant passé par le rattrapage est compté sur son résultat de rattrapage.

### Workflow des notes
saisie (modifiable) → **validation par l'enseignant** (verrouillée) → **validation des résultats par le Directeur** (bulletins,
notifications) → session de rattrapage possible (saisie, validation, délibération) → résultats finaux.

## Rôles et droits

| Rôle | Accès |
|---|---|
| ADMIN | utilisateurs, rôles, paramètres système, audit, tableau de bord, rapports |
| SCOLARITE | dossiers étudiants, photos, archivage, inscriptions et validation, changement de classe, rapports (inscrits / non-inscrits) |
| COMPTABLE | paiements par tranches, reçus, rapports financiers (débiteurs, recettes) |
| DIRECTEUR | filières/niveaux/classes/UE/matières, enseignants, délibérations, déverrouillage des notes, rapports de réussite |
| ENSEIGNANT | cours et classes attribués, saisie et validation des notes de **ses** matières |
| ETUDIANT | **sa** fiche, résultats, bulletins PDF, paiements, notifications |

Contrôle à trois niveaux : `security-constraint` (web.xml) → `@RolesAllowed` (EJB) → vérification de propriété
(un étudiant ne lit que ses données, un enseignant ne note que ses matières).

## Prérequis

JDK 17+, Maven 3.9+, PostgreSQL 16 (`docker compose up -d` démarre une base de dev), WildFly 37 et le driver
`postgresql-42.x.jar`.

## Build

```bash
mvn clean package          # tests unitaires + gestion-universitaire-ear/target/gestion-universitaire.ear
```

## Installation sur WildFly 37

1. Configurer le serveur (arrêté) : datasource + pool, driver, Elytron (jdbc-realm BCrypt), JMS, mail, pools EJB, mode du schéma :
   ```bash
   export PG_DRIVER_JAR=/chemin/postgresql-42.7.4.jar
   export DB_HOST=localhost DB_NAME=unimanager DB_USER=unimanager DB_PASSWORD=unimanager
   # optionnel : SMTP_HOST SMTP_PORT MAIL_FROM  ·  HBM2DDL=update (défaut) ou validate
   $WILDFLY_HOME/bin/jboss-cli.sh --file=wildfly/setup-wildfly.cli
   ```
2. Démarrer en profil complet (JMS requis) :
   ```bash
   export DB_HOST=localhost DB_NAME=unimanager DB_USER=unimanager DB_PASSWORD=unimanager
   $WILDFLY_HOME/bin/standalone.sh -c standalone-full.xml -Dunimanager.admin.password='UnMotDePasseSolide1!'
   ```
3. Déployer :
   ```bash
   $WILDFLY_HOME/bin/jboss-cli.sh --connect
   deploy gestion-universitaire-ear/target/gestion-universitaire.ear
   ```
4. Ouvrir <http://localhost:8080/unimanager> — compte initial `admin` (mot de passe `Admin@2025!` si
   `unimanager.admin.password` n'est pas fourni : **à changer**, menu « Mon profil »).
5. Renseigner dans *Paramètres* `application.url` (URL publique, utilisée dans les liens des emails de réinitialisation).

### Schéma de base : développement et production

| Mode | Réglage | Fonctionnement |
|---|---|---|
| Développement | `HBM2DDL=update` (défaut du script CLI) | Hibernate crée/ajuste les tables au déploiement |
| Production | `HBM2DDL=validate` | schéma géré par **Flyway** ; Hibernate se contente de le vérifier (un schéma incorrect fait échouer le déploiement) |

```bash
# migration Flyway (fichiers dans db/migration, V1 = schéma de référence)
mvn -N -Pdb flyway:migrate -Ddb.url=jdbc:postgresql://localhost:5432/unimanager -Ddb.user=unimanager -Ddb.password=...
```
Toute évolution de schéma s'ajoute sous forme de `V2__*.sql`, `V3__*.sql`… Une base créée par Hibernate (`update`) avant l'adoption
de Flyway se rattache avec `flyway baseline` à la version 1 si son schéma est identique à `V1__schema_initial.sql`.

### Docker (pile complète)

```bash
ADMIN_PASSWORD='UnMotDePasseSolide1!' docker compose up -d --build
# application : http://localhost:8080/unimanager · emails capturés : http://localhost:8025
docker compose up -d postgres        # seulement la base pour développer en local
```
`docker-compose.yml` enchaîne PostgreSQL → migration Flyway → application (`HBM2DDL=validate`) + Mailpit. **Non testé** : l'environnement
de développement n'avait pas de démon Docker (le compose est validé syntaxiquement ; le Dockerfile reprend les étapes de
`tests/run-e2e.sh`, qui, elles, ont été exécutées).

## Flux asynchrone

* Le Directeur valide les résultats → un message JMS par bulletin (annuel et semestriels, `BulletinQueue`) →
  `BulletinGeneratorMDB` génère le PDF (Jasper) et le stocke ; pour le bulletin annuel : email avec PDF + notification interne.
  Échec : 5 redistributions puis dead-letter queue.
* Inscription validée, paiement enregistré, résultats publiés → message sur `NotificationTopic` (abonnement durable) →
  `NotificationMDB` → notification interne + email (avec le reçu PDF pour un paiement).
* Les envois JMS sont dans la transaction JTA : le message n'est publié qu'après le commit des données.

## API REST (`/unimanager/api`)

Session par cookie après `POST /api/auth/login` ; les requêtes d'écriture doivent porter l'en-tête
`X-Requested-With` (protection CSRF).

| Méthode | Chemin |
|---|---|
| POST / GET | `/auth/login` (`{login, motDePasse}`) · `/auth/logout` · `/auth/me` |
| GET POST PUT DELETE | `/etudiants[/{id}]` — recherche : `?q&filiereId&classeId&annee&statut=INSCRIT\|EN_ATTENTE\|NON_INSCRIT&archives` (+ `POST /{id}/valider`, `/{id}/rejeter`, `/{id}/archiver`) |
| POST / GET | `/notes` (`{matiereId, etudiantId, valeur, session?}`, session = NORMALE ou RATTRAPAGE) · `/notes/{etudiant}` |
| POST / GET | `/paiements` · `/paiements/{id}` · `/paiements/{id}/recu` (PDF) · `/paiements?etudiantId=` |
| GET | `/bulletins/{id}` (PDF) · `/bulletins/{id}/releve` (PDF) · `/bulletins?etudiantId=` |

## Tests

* `mvn test` (22 tests) : règles de décision et calcul des moyennes, états de l'échéancier, génération PDF Jasper (accents),
  exports Excel/PDF, BCrypt.
* `tests/run-e2e.sh` : lance tout seul le scénario ci-dessous (télécharge WildFly, applique le script CLI, SMTP de capture,
  déploie, exécute, arrête) sur une base PostgreSQL **vide** — c'est ce que lancent aussi les workflows GitHub (`.github/workflows`).
* `python3 tests/e2e_smoke.py` (220 vérifications) : scénario complet contre un serveur déployé — comptes des rôles, niveaux/
  classes/UE, photos, recherche et archivage, panier, validation et changement de classe, paiements en tranches, notes
  (modification, validation, import Excel, rattrapage), délibération (4 décisions, classement), bulletins PDF et ZIP,
  notifications, tableaux de bord, rapports, audit (période, historique d'un étudiant), verrouillage de compte et mot de passe
  oublié, annulations, échéancier prévisionnel, clôture d'année, API REST, contrôles d'accès, CSRF. `MAIL_DIR=<dossier>` vérifie aussi les emails d'un SMTP de capture.
  À lancer sur une base **vide** (certains totaux sont globaux).

## Sécurité

BCrypt (coût 12) · Elytron jdbc-realm · sessions régénérées à la connexion · cookie HttpOnly · CSRF (formulaires + API) ·
en-têtes CSP / X-Frame-Options · sortie JSP échappée (`c:out`) · audit des actions (qui, quand, quoi).
