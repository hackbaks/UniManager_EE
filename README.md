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
│   ├── com.unimanager.web.controller/     ── CONTRÔLEURS  (servlets MVC : Login, Dashboard, Etudiant, Inscription,
│   │                                         Paiement, Referentiel, Deliberation, Note, Resultat, Utilisateur...)
│   ├── com.unimanager.web.controller.api/ ── CONTRÔLEURS REST (JAX-RS : /api/auth, etudiants, notes, paiements, bulletins)
│   ├── com.unimanager.web.filter/         Filtres : encodage UTF-8, en-têtes de sécurité, CSRF
│   └── webapp/WEB-INF/views/              ── VUES (JSP + JSTL, mise en page layout/header|footer)
└── gestion-universitaire-ear/             Assemblage → gestion-universitaire.ear
```

Un contrôleur lit la requête, appelle un service EJB (le modèle), dépose le résultat en attribut de requête
puis délègue l'affichage à une vue JSP. Les vues n'appellent jamais le modèle directement.

## Rôles et droits

| Rôle | Accès |
|---|---|
| ADMIN | utilisateurs, rôles, paramètres système (année, frais, seuil...), journal d'audit |
| SCOLARITE | création/validation des dossiers, inscriptions et réinscriptions (panier) |
| COMPTABLE | enregistrement des paiements, historique, reçus PDF, export Excel |
| DIRECTEUR | filières/classes/UE/matières, délibérations, validation des résultats, export Excel |
| ENSEIGNANT | saisie des notes de **ses** matières |
| ETUDIANT | consultation de **ses** résultats, bulletins PDF, paiements |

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

1. Configurer le serveur (arrêté) : datasource + pool, driver, Elytron (jdbc-realm BCrypt), JMS, mail, pools EJB :
   ```bash
   export PG_DRIVER_JAR=/chemin/postgresql-42.7.4.jar
   export DB_HOST=localhost DB_NAME=unimanager DB_USER=unimanager DB_PASSWORD=unimanager
   # optionnel : SMTP_HOST SMTP_PORT MAIL_FROM
   $WILDFLY_HOME/bin/jboss-cli.sh --file=wildfly/setup-wildfly.cli
   ```
2. Démarrer en profil complet (JMS requis) :
   ```bash
   export DB_HOST=localhost DB_NAME=unimanager DB_USER=unimanager DB_PASSWORD=unimanager
   $WILDFLY_HOME/bin/standalone.sh -c standalone-full.xml -Dunimanager.admin.password='UnMotDePasseSolide!'
   ```
3. Déployer :
   ```bash
   $WILDFLY_HOME/bin/jboss-cli.sh --connect
   deploy gestion-universitaire-ear/target/gestion-universitaire.ear
   ```
4. Ouvrir <http://localhost:8080/unimanager> — compte initial `admin` (mot de passe `Admin@2025!` si
   `unimanager.admin.password` n'est pas fourni : **à changer**, menu « Mon profil »).

Le schéma est créé par Hibernate au déploiement (`hibernate.hbm2ddl.auto=update`, voir `persistence.xml`) ;
passer à `validate` en production.

## Flux asynchrone

* Le Directeur valide les résultats → un message JMS par bulletin (`BulletinQueue`) → `BulletinGeneratorMDB` génère le
  PDF (Jasper), le stocke et l'envoie par email. Échec : 5 redistributions puis dead-letter queue.
* Paiement enregistré → message sur `NotificationTopic` (abonnement durable) → `NotificationMDB` → email avec reçu PDF.
* Les envois JMS sont dans la transaction JTA : le message n'est publié qu'après le commit des données.

## API REST (`/unimanager/api`)

Session par cookie après `POST /api/auth/login` ; les requêtes d'écriture doivent porter l'en-tête
`X-Requested-With` (protection CSRF).

| Méthode | Chemin |
|---|---|
| POST / GET | `/auth/login` (`{login, motDePasse}`) · `/auth/logout` · `/auth/me` |
| GET POST PUT DELETE | `/etudiants[/{id}]` (+ `POST /{id}/valider`, `/{id}/rejeter`) |
| POST / GET | `/notes` (`{matiereId, etudiantId, valeur}`) · `/notes/{etudiant}` |
| POST / GET | `/paiements` · `/paiements/{id}` · `/paiements/{id}/recu` (PDF) · `/paiements?etudiantId=` |
| GET | `/bulletins/{id}` (PDF) · `/bulletins/{id}/releve` (PDF) · `/bulletins?etudiantId=` |

## Tests

* `mvn test` : calcul des moyennes, génération PDF Jasper (accents), BCrypt.
* `python3 tests/e2e_smoke.py` : scénario complet contre un serveur déployé (comptes des 5 rôles, panier d'inscription,
  paiement, notes, délibération, MDB, bulletins PDF, contrôles d'accès, CSRF).

## Sécurité

BCrypt (coût 12) · Elytron jdbc-realm · sessions régénérées à la connexion · cookie HttpOnly · CSRF (formulaires + API) ·
en-têtes CSP / X-Frame-Options · sortie JSP échappée (`c:out`) · audit des actions (qui, quand, quoi).
