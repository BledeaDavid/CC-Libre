# API Cabinet médical — Spring Boot 3, Spring Data JPA, Spring Security (JWT), Oracle XE / MariaDB

Web service REST de gestion des consultations d'un cabinet médical : annuaire des patients et des médecins,
planning des consultations, prescriptions de médicaments et documents joints.

Projet réalisé dans le cadre du module « Projet JEE, Spring, Oracle » (CC-AIBD-10).

---

## Sommaire

1. [Stack technique](#1-stack-technique)
2. [Démarrage rapide](#2-démarrage-rapide)
3. [Base de données : MariaDB (et Oracle XE)](#3-base-de-données--mariadb-et-oracle-xe)
4. [Authentification et comptes de démonstration](#4-authentification-et-comptes-de-démonstration)
5. [Points d'accès de l'API](#5-points-daccès-de-lapi)
6. [Du MCD aux entités JPA](#6-du-mcd-aux-entités-jpa)
7. [Architecture et bonnes pratiques](#7-architecture-et-bonnes-pratiques)
8. [Sécurité](#8-sécurité)
9. [Gestion des erreurs](#9-gestion-des-erreurs)
10. [Configuration et journalisation](#10-configuration-et-journalisation)
11. [Documentation : OpenAPI / Swagger et Javadoc](#11-documentation--openapi--swagger-et-javadoc)
12. [Tests](#12-tests)
13. [Qualité : SonarQube](#13-qualité--sonarqube)
14. [Arborescence](#14-arborescence)
15. [Limites et pistes d'amélioration](#15-limites-et-pistes-damélioration)

---

## 1. Stack technique

| Domaine            | Choix                                                                                       |
|--------------------|---------------------------------------------------------------------------------------------|
| Langage            | Java 21                                                                                     |
| Socle              | Spring Boot 3.5 (Spring Framework 6.2) — dernière branche 3.x                               |
| Web                | Spring Web MVC, Bean Validation, Problem Details (RFC 9457)                                 |
| Persistance        | Spring Data JPA, Hibernate 6.6                                                              |
| Bases              | MariaDB 11 (par défaut), Oracle XE 21 par profil Spring ; H2 en mémoire pour les tests seuls |
| Sécurité           | Spring Security 6.5, OAuth2 Resource Server (JWT signé HS256), mots de passe BCrypt          |
| Documentation API  | springdoc-openapi 2 (OpenAPI 3 + Swagger UI)                                                |
| Supervision        | Spring Boot Actuator (`health`, `info`)                                                     |
| Tests              | JUnit 5, Mockito, AssertJ, MockMvc, `@DataJpaTest`, `@WebMvcTest`, `@SpringBootTest`        |
| Qualité            | JaCoCo (couverture), SonarQube (dette technique)                                            |
| Construction       | Maven (Maven Wrapper fourni : aucune installation de Maven nécessaire)                      |

## 2. Démarrage rapide

Prérequis : **JDK 21** (`java -version`) et **Docker** pour la base MariaDB.

```bash
docker compose up -d mariadb  # MariaDB 11.4 : base « cabinet », utilisateur cabinet / cabinet
# Windows : mvnw.cmd ... ; Linux / macOS : ./mvnw ...
mvnw spring-boot:run
```

L'application démarre sur `http://localhost:8080`, connectée à MariaDB. Au premier démarrage, Hibernate crée le
schéma et un jeu de données de démonstration est inséré (4 médecins, 12 patients, 10 médicaments,
13 consultations passées ou programmées, avec prescriptions) ; les données sont ensuite conservées.

| Ressource                    | URL                                          |
|------------------------------|----------------------------------------------|
| Swagger UI                   | http://localhost:8080/swagger-ui.html        |
| Spécification OpenAPI (JSON) | http://localhost:8080/v3/api-docs            |
| État de santé                | http://localhost:8080/actuator/health        |

Scénario de démonstration complet : [`http/demo.http`](http/demo.http) (extension VS Code *REST Client*),
ou directement dans Swagger UI (bouton **Authorize** après `POST /api/auth/login`).

Construire et lancer le jar :

```bash
mvnw clean package
java -jar target/cabinet-medical-api-1.0.0.jar
```

## 3. Base de données : MariaDB (et Oracle XE)

L'application utilise **MariaDB** : sa connexion est définie dans `application.yml`. Toutes les données y sont
enregistrées, y compris le contenu des documents joints (aucun fichier n'est écrit sur le disque du serveur).

Le code ne dépend pourtant d'aucune base, comme le demande le sujet : passer à **Oracle XE** se fait par simple
changement de configuration, en activant le profil `oracle` (`application-oracle.yml`, qui ne redéfinit que la
connexion ; Hibernate détecte le dialecte). Les deux pilotes JDBC sont embarqués.

```bash
docker compose up -d oracle      # Oracle XE 21 : PDB XEPDB1, utilisateur cabinet / cabinet (1 à 2 min au 1er démarrage)
mvnw spring-boot:run -Dspring-boot.run.profiles=oracle
# ou, avec le jar : java -jar target/cabinet-medical-api-1.0.0.jar --spring.profiles.active=oracle
```

Pour une autre instance, il suffit de surcharger la connexion par variables d'environnement, sans toucher au code :

```bash
CABINET_DB_URL=jdbc:mariadb://serveur:3306/cabinet CABINET_DB_USERNAME=... CABINET_DB_PASSWORD=...
```

Le schéma est créé puis mis à jour par Hibernate (`ddl-auto: update`) et les données sont conservées d'un
démarrage à l'autre ; le jeu de démonstration n'est inséré que si la base est vide. Les noms de tables et de
colonnes évitent les mots réservés d'Oracle et de MariaDB (`date_consultation`, `role_utilisateur`…), et les
identifiants générés utilisent des séquences, disponibles sur les deux bases.

**Vérification** : le même jar a été lancé sur MariaDB 11.4.14 puis, avec le profil `oracle`, sur Oracle Database
XE 21.3 (conteneurs du `docker-compose.yml`). Sur chaque base, le schéma a été généré par Hibernate (clé composée
et clés étrangères de `PRESCRIT`, contenu des documents en `LONGBLOB` / `BLOB`), puis le parcours complet de l'API
a été rejoué avec succès : connexion, recherches paginées, programmation, modification et suppression de
consultations, conflits 409 / 422, prescription, dépôt et téléchargement de documents (dont un fichier de 4 Mo,
restitué à l'identique).

### Variables d'environnement

Toutes les variables sont préfixées `CABINET_` pour éviter toute collision avec celles d'autres applications.

| Variable                                                                    | Rôle                                               | Valeur par défaut                         |
|-----------------------------------------------------------------------------|----------------------------------------------------|-------------------------------------------|
| `CABINET_JWT_SECRET`                                                        | Secret HMAC des jetons, en Base64, ≥ 256 bits      | clé aléatoire générée à chaque démarrage  |
| `CABINET_DB_URL`, `CABINET_DB_USERNAME`, `CABINET_DB_PASSWORD`              | Connexion à la base (MariaDB, ou Oracle)           | base locale, `cabinet` / `cabinet`        |
| `CABINET_ADMIN_PASSWORD`, `CABINET_MEDECIN_PASSWORD`, `CABINET_SECRETAIRE_PASSWORD` | Mots de passe des comptes créés au démarrage | `admin123`, `medecin123`, `secretaire123` |

Générer un secret JWT : `openssl rand -base64 32`. Sans secret configuré, les jetons émis deviennent invalides
à chaque redémarrage (un avertissement est journalisé).

## 4. Authentification et comptes de démonstration

| Login        | Mot de passe     | Rôle         | Droits                                                                |
|--------------|------------------|--------------|-----------------------------------------------------------------------|
| `secretaire` | `secretaire123`  | `SECRETAIRE` | annuaires, consultations des patients, planning                       |
| `medecin`    | `medecin123`     | `MEDECIN`    | droits de la secrétaire + prescriptions et documents                  |
| `admin`      | `admin123`       | `ADMIN`      | tous les droits du médecin                                            |

Les rôles sont hiérarchisés : `ADMIN` ⊃ `MEDECIN` ⊃ `SECRETAIRE`.

```bash
curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"login":"medecin","motDePasse":"medecin123"}'
# {"accessToken":"eyJhbGciOiJIUzI1NiJ9...","tokenType":"Bearer","expiresIn":3600}

curl -s http://localhost:8080/api/patients?recherche=dupont -H "Authorization: Bearer <jeton>"
```

## 5. Points d'accès de l'API

Les listes sont paginées : paramètres `page` (à partir de 0), `size` (20 par défaut, 100 au plus) et
`sort` (par exemple `sort=nom,desc`). Réponse : `{ content, page, size, totalElements, totalPages, first, last }`.

| Méthode  | URL                                                   | Rôle minimal | Besoin couvert                                                   |
|----------|-------------------------------------------------------|--------------|------------------------------------------------------------------|
| `POST`   | `/api/auth/login`                                     | public       | Se connecter avec login / mot de passe et obtenir un JWT         |
| `GET`    | `/api/auth/me`                                        | connecté     | Utilisateur et rôles portés par le jeton                         |
| `GET`    | `/api/patients?recherche=`                            | SECRETAIRE   | Lister les patients, recherche sur le **nom** ou le **n° de sécurité sociale** |
| `GET`    | `/api/patients/{nss}`                                 | SECRETAIRE   | Détail d'un patient                                              |
| `GET`    | `/api/patients/{nss}/consultations`                   | SECRETAIRE   | Lister les consultations d'un patient (paginé, plus récentes d'abord) |
| `GET`    | `/api/medecins?recherche=`                            | SECRETAIRE   | Lister les médecins, recherche sur le **nom** ou le **matricule** |
| `GET`    | `/api/medecins/{matricule}`                           | SECRETAIRE   | Détail d'un médecin                                              |
| `GET`    | `/api/medicaments?recherche=`                         | SECRETAIRE   | Référentiel des médicaments (libellé ou code)                    |
| `GET`    | `/api/consultations/{numero}`                         | SECRETAIRE   | Détail d'une consultation                                        |
| `POST`   | `/api/consultations`                                  | SECRETAIRE   | **Ajouter** une consultation programmée (201 + `Location`)       |
| `PUT`    | `/api/consultations/{numero}`                         | SECRETAIRE   | **Modifier** une consultation programmée                         |
| `DELETE` | `/api/consultations/{numero}`                         | SECRETAIRE   | **Supprimer** une consultation programmée (204)                  |
| `GET`    | `/api/consultations/{numero}/prescriptions`           | MEDECIN      | **Détailler les médicaments** prescrits dans une consultation    |
| `POST`   | `/api/consultations/{numero}/prescriptions`           | MEDECIN      | **Créer la prescription** d'une consultation (201 + `Location`)  |
| `PUT`    | `/api/consultations/{numero}/prescriptions`           | MEDECIN      | **Modifier la prescription** d'une consultation                  |
| `POST`   | `/api/consultations/{numero}/documents`               | MEDECIN      | **Joindre un document** (multipart, partie `fichier`)            |
| `GET`    | `/api/consultations/{numero}/documents`               | MEDECIN      | Lister les documents joints                                      |
| `GET`    | `/api/consultations/{numero}/documents/{id}`          | MEDECIN      | Télécharger un document                                          |
| `DELETE` | `/api/consultations/{numero}/documents/{id}`          | MEDECIN      | Supprimer un document                                            |

Règles métier :

- une consultation ne peut être **programmée** ou **replanifiée** qu'à une date future (sinon `422`) ;
- une consultation **passée** ne peut plus être modifiée ni supprimée (`409`) ;
- un médecin ne peut pas avoir deux consultations au même créneau (`409`) ;
- `POST .../prescriptions` crée la prescription d'une consultation qui n'en a pas encore (`409` sinon) ; elle
  contient au moins un médicament (`422` sinon) ;
- `PUT .../prescriptions` modifie une prescription existante (`404` s'il n'y en a pas) : la liste fournie remplace
  la précédente (ajout, mise à jour du nombre de prises, retrait) et une liste vide supprime la prescription ;
- un médicament en double (`422`) ou inconnu (`404`) est refusé dans les deux cas ;
- documents : PDF, PNG, JPEG ou texte, 5 Mo au plus, fichier non vide (`400` / `413` / `415` sinon).

Exemple de prescription (même corps pour la création en `POST` et la modification en `PUT`) :

```json
POST /api/consultations/1/prescriptions
{ "medicaments": [ { "codeMedicament": "PARA1000", "nombrePrises": 3 },
                   { "codeMedicament": "CETI10",   "nombrePrises": 1 } ] }
```

## 6. Du MCD aux entités JPA

### MCD fourni

```
MEDICAMENT (Code, Libellé) 0,n ── Prescrit (NB prises) ── 0,n CONSULTATION (Numéro, Date)
MEDECIN (Matricule, NomMED)  0,n ── Donne   ── 1,1 CONSULTATION
PATIENT (N°SS, NomPAT)       1,n ── Assiste ── 1,1 CONSULTATION
```

### MLD obtenu

```
PATIENT      (num_ss, nom_pat)
MEDECIN      (matricule, nom_med)
MEDICAMENT   (code, libelle)
CONSULTATION (numero, date_consultation, #num_ss, #matricule, version)
PRESCRIT     (#numero, #code, nb_prises)
```

- **Donne** et **Assiste** (cardinalité 1,1 côté consultation) deviennent des clés étrangères **obligatoires**
  dans `CONSULTATION`.
- **Prescrit** (n,n porteuse de la donnée *NB prises*) devient la table `PRESCRIT`, de clé primaire
  composée (`numero`, `code`).
- La cardinalité minimale 1 de **Assiste** côté patient n'est pas imposée en base, comme c'est l'usage : un
  patient est enregistré avant sa première consultation.
- Tables techniques ajoutées : `DOCUMENT_CONSULTATION` (documents joints), `CONTENU_DOCUMENT` (leur contenu
  binaire, dans une table à part pour que la liste des documents ne charge pas les fichiers) et `UTILISATEUR` (comptes).

### Correspondance JPA (package `entity`)

| Élément du MCD                 | Traduction JPA                                                                                   |
|--------------------------------|--------------------------------------------------------------------------------------------------|
| PATIENT, MEDECIN, MEDICAMENT   | `@Entity Patient`, `Medecin`, `Medicament` — identifiants métier (`@Id` n° SS, matricule, code)  |
| CONSULTATION                   | `@Entity Consultation` — `@Id` séquence `consultation_seq`, `@Version` (verrou optimiste)        |
| Donne (1,1)                    | `Consultation.medecin` : `@ManyToOne(optional = false, fetch = LAZY)`, colonne `matricule`        |
| Assiste (1,1)                  | `Consultation.patient` : `@ManyToOne(optional = false, fetch = LAZY)`, colonne `num_ss`           |
| Prescrit + NB prises           | entité d'association `Prescription` : `@EmbeddedId PrescriptionId` (numéro + code) ; numéro renseigné par `@MapsId` depuis la consultation (généré à son enregistrement), code porté par la clé avec la même longueur que `medicament.code`, jointure `medicament` en lecture seule ; `Consultation.prescriptions` : `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true)` |

`Consultation` est la racine de l'agrégat : les prescriptions ne sont créées, modifiées ou retirées qu'à
travers elle (`prescrire`, `creerPrescription`, `modifierPrescription`), ce qui garantit leurs invariants
(nombre de prises ≥ 1, pas de doublon, une seule prescription par consultation).

## 7. Architecture et bonnes pratiques

### Couches

```
 Client HTTP
     │
     ▼
 Filtres : journalisation (X-Request-Id) ▸ CORS ▸ authentification JWT ▸ autorisations
     │
     ▼
 controller/   REST : routes, codes HTTP, validation des entrées ─────────► dto/ (records)
     │                                                                     ▲
     ▼                                                                     │ mapper/
 service/      interfaces métier + impl/ (transactions, orchestration) ────┘
     │                      │
     ▼                      ▼
 entity/ (règles métier)  repository/ (Spring Data JPA)
                            │
                            ▼
                     MariaDB (ou Oracle XE) : données et contenu des documents
```

| Package        | Responsabilité                                                                                 |
|----------------|------------------------------------------------------------------------------------------------|
| `controller`   | Contrôleurs REST : traduction HTTP ⇄ appels de service, aucune logique métier                  |
| `dto`          | Objets d'échange (records immuables) : les entités JPA ne sortent jamais de la couche service  |
| `mapper`       | Conversion entité → DTO (`DtoMapper<E, D>`)                                                     |
| `service`      | Interfaces des cas d'usage ; `service.impl` : implémentations transactionnelles                 |
| `entity`       | Modèle JPA et règles métier (modèle riche)                                                     |
| `repository`   | Dépôts Spring Data JPA, requêtes dérivées, `@EntityGraph` contre le problème N+1                |
| `security`     | Spring Security, émission et vérification des JWT, chargement des utilisateurs                 |
| `exception`    | Exceptions métier et gestionnaire global (`@RestControllerAdvice`)                             |
| `config`       | OpenAPI, propriétés typées, horloge, initialisation des comptes et des données de démonstration |
| `filter`       | Journalisation des requêtes avec identifiant de corrélation                                    |

### Principes appliqués

- **SOLID**
  - *Responsabilité unique* : le contrôleur gère le HTTP, le service orchestre, l'entité porte les règles,
    le mapper convertit.
  - *Ouvert / fermé* et *inversion des dépendances* : les contrôleurs dépendent des interfaces de service et
    non de leurs implémentations ; les services reçoivent leurs dépendances par constructeur (dépôts, mappers,
    configuration typée comme `DocumentsProperties`). L'heure courante est une `Clock` injectée, ce qui rend les
    règles temporelles testables.
  - *Substitution de Liskov* : les dépôts des patients, médecins et médicaments implémentent tous
    `RechercheParMotCleRepository<E, I>` et sont interchangeables dans la recherche paginée générique.
  - *Ségrégation des interfaces* : une interface de service par ressource, réduite aux cas d'usage exposés.
- **Tell, don't ask** : le service ne lit pas l'état de la consultation pour décider à sa place. Il lui demande
  d'agir (`consultation.replanifier(...)`, `consultation.modifierPrescription(...)`,
  `consultation.verifierSupprimable(...)`) et l'entité refuse elle-même une opération invalide.
- **Généricité** : `PageResponse<T>` (pagination de tous les annuaires), `DtoMapper<E, D>`,
  `RechercheParMotCleRepository<E, I>` et `RechercheParMotCle.rechercher(...)`. Une seule implémentation de
  la recherche paginée sert les trois annuaires.
- **Immutabilité** : DTO et propriétés de configuration sous forme de `record` ; collections exposées en
  lecture seule.
- **Injection par constructeur** uniquement, propriétés typées (`@ConfigurationProperties` validées).
- **Performances** : `open-in-view` désactivé, associations `LAZY`, `@EntityGraph` sur les requêtes de lecture.

## 8. Sécurité

- **Authentification** : `POST /api/auth/login` vérifie le login et le mot de passe
  (`AuthenticationManager`, mots de passe hachés en BCrypt via `DelegatingPasswordEncoder`) puis émet un
  **JWT signé HS256**. Le jeton contient `sub` (login), `roles`, `iss`, `iat` et `exp`, et il est valable
  1 heure (configurable).
- **Vérification** : chaque requête est authentifiée par le *resource server* Spring Security, qui contrôle la
  signature, l'expiration et l'émetteur. Les rôles du jeton deviennent des autorités `ROLE_*`.
- **Autorisations** : règles d'URL (tout `/api/**` exige un jeton, sauf la connexion). Les opérations médicales
  sont réservées au rôle `MEDECIN` par `@PreAuthorize("hasRole('MEDECIN')")`, avec la hiérarchie
  `ADMIN > MEDECIN > SECRETAIRE`.
- **Sans état** : aucune session HTTP (`SessionCreationPolicy.STATELESS`) ; *form login*, *HTTP Basic* et
  *logout* désactivés.
- **CSRF désactivé, et pourquoi** : l'attaque CSRF exploite un identifiant que le navigateur joint
  *automatiquement* à une requête forgée par un site tiers (cookie de session). Ici, le jeton est transmis
  explicitement dans l'en-tête `Authorization` par le client et aucun cookie n'existe. Une requête forgée
  ne porte donc aucune authentification, et la protection CSRF est sans objet.
- **CORS** : seules les origines configurées (`app.cors.origines-autorisees`, par défaut les serveurs de
  développement front `localhost:3000`, `4200`, `5173`) sont autorisées sur `/api/**`. Méthodes et en-têtes
  sont limités, et les en-têtes `Location`, `Content-Disposition` et `X-Request-Id` sont exposés. Une requête
  d'une autre origine est rejetée (`403`).
- **Réponses d'erreur** : `401` avec l'en-tête normalisé `WWW-Authenticate: Bearer` (`error="invalid_token"`
  pour un jeton invalide ou expiré) et `403`, toutes deux au format Problem Details. Le message d'échec de
  connexion est identique pour un login inconnu et pour un mauvais mot de passe, afin de ne pas révéler les
  comptes existants.
- **Documents** : liste blanche de types MIME, taille limitée, nom de fichier assaini. Le contenu est enregistré
  en base et jamais sur le disque du serveur : aucun chemin de fichier n'est construit à partir des données
  reçues, et un document n'est accessible qu'à travers sa consultation.
- **Secrets** : externalisés (variables `CABINET_*`) et masqués dans les `toString()` et les journaux.

## 9. Gestion des erreurs

Toutes les erreurs suivent le format **Problem Details** (RFC 9457, `application/problem+json`), en français,
avec l'URI de la requête et un horodatage :

```json
{
  "type": "about:blank",
  "title": "Conflit",
  "status": 409,
  "detail": "Le médecin MED002 a déjà une consultation le 21/12/2026 à 10:00",
  "instance": "/api/consultations",
  "horodatage": "2026-12-14T16:42:05.123Z"
}
```

Les erreurs de validation détaillent chaque champ :

```json
{ "title": "Requête invalide", "status": 400, "detail": "La requête contient des données invalides.",
  "erreurs": { "dateConsultation": "La date de consultation est obligatoire",
               "matriculeMedecin": "Le matricule du médecin est obligatoire" } }
```

| Statut | Cas                                                                                                   |
|--------|-------------------------------------------------------------------------------------------------------|
| 400    | données invalides (détail par champ), JSON illisible, paramètre mal typé, critère de tri inconnu, fichier vide |
| 401    | jeton absent, invalide ou expiré ; identifiants incorrects                                            |
| 403    | rôle insuffisant                                                                                      |
| 404    | patient, médecin, consultation, médicament ou document introuvable                                    |
| 405 / 413 / 415 | méthode non supportée / fichier trop volumineux / type de fichier refusé                     |
| 409    | créneau déjà pris, consultation passée, modification concurrente (verrou optimiste)                   |
| 422    | règle métier : date non future, médicament en double, nombre de prises < 1                            |
| 500    | erreur interne : journalisée avec sa pile d'appels, jamais détaillée au client                        |

Les exceptions métier (`RessourceIntrouvableException`, `ConflitException`, `RegleMetierException`…) sont
traduites par `GestionnaireExceptions`. Les erreurs techniques de Spring MVC sont traduites via
`messages.properties`.

## 10. Configuration et journalisation

- `application.yml` regroupe la configuration, connexion MariaDB comprise. Le profil `oracle` ne redéfinit que la
  connexion, et le profil `test` (sources de test) fixe secret, comptes et base isolée.
- Propriétés applicatives typées et validées au démarrage : `app.security.jwt.*`, `app.cors.*`, `app.documents.*`,
  `app.initialisation.*`.
- **Journaux** : console et fichier `logs/cabinet-medical-api.log` (rotation à 10 Mo, 7 jours d'historique).
  Chaque requête produit une ligne (méthode, URI, statut, durée). Chaque ligne de journal porte l'identifiant
  de corrélation `X-Request-Id`, repris de la requête s'il est valide (sinon généré) et renvoyé dans la réponse.
  Les opérations métier (programmation, suppression, prescription, ajout de document) et les échecs de
  connexion sont journalisés, sans aucune donnée sensible.

## 11. Documentation : OpenAPI / Swagger et Javadoc

- **Swagger UI** : http://localhost:8080/swagger-ui.html. Toutes les opérations sont décrites (résumé, paramètres,
  exemples, codes de réponse et schéma Problem Details des erreurs), et le schéma de sécurité `bearerAuth` permet
  d'essayer l'API après avoir collé le jeton dans **Authorize**.
- **Javadoc** (en français, sur toutes les classes et méthodes publiques) :

  ```bash
  mvnw javadoc:javadoc        # -> target/reports/apidocs/index.html
  ```

## 12. Tests

```bash
mvnw verify                   # 147 tests + rapport de couverture target/site/jacoco/index.html
```

| Niveau                         | Classes de test                                                                                    | Ce qui est vérifié |
|--------------------------------|----------------------------------------------------------------------------------------------------|--------------------|
| Unitaires — domaine            | `ConsultationTest`, `PrescriptionIdTest`, `DocumentConsultationTest`                               | règles de planning et de prescription, contrat `equals`/`hashCode`, protection du contenu des documents |
| Unitaires — services (Mockito) | `ConsultationServiceImplTest`, `PrescriptionServiceImplTest`, `DocumentServiceImplTest`, `PatientServiceImplTest`, `AuthServiceImplTest` | orchestration, conflits de créneau, erreurs 404/409/422, contrôle des fichiers |
| Unitaires — infrastructure     | `JwtConfigTest`, `JwtServiceTest`, `MasquageDesSecretsTest`                                        | clés de signature, jetons (signature, émetteur, expiration), masquage des secrets |
| Couche JPA (`@DataJpaTest`)    | `RechercheRepositoriesTest`, `ConsultationRepositoryTest`, `InitialisationDonneesDemoTest`         | recherches, pagination, mapping de la clé composée, modification de prescription, contenu des documents en base |
| Couche web (`@WebMvcTest`)     | `AnnuairesControllerTest`, `ConsultationControllerTest`, `PrescriptionControllerTest`, `DocumentControllerTest`, `AuthControllerTest`, `ErreursTechniquesTest` | codes HTTP, validation, sécurité par rôle, format des erreurs, en-têtes |
| Intégration (`@SpringBootTest`)| `ParcoursConsultationIntegrationTest`, `SecuriteIntegrationTest`                                   | parcours complet via l'API réelle : login, planning, prescription, documents, CORS, Swagger |

Résultat : **147 tests, 0 échec** ; couverture JaCoCo : **99,1 % des lignes, 86,7 % des branches**.

Les tests Spring utilisent le profil `test` (`src/test/resources/application-test.yml`) : base H2 en mémoire
dédiée à chaque contexte (à la place de MariaDB), secret JWT et comptes fixes. Ils s'exécutent donc sans serveur
de base de données et ne dépendent ni de la machine ni des variables d'environnement.

## 13. Qualité : SonarQube

```bash
docker compose up -d sonarqube                       # http://localhost:9000 (admin / admin, à changer)
# Mon compte > Sécurité : générer un jeton, puis :
mvnw clean verify sonar:sonar -Dsonar.token=<jeton>
```

La couverture JaCoCo (`target/site/jacoco/jacoco.xml`) est transmise automatiquement à SonarQube
(propriété `sonar.coverage.jacoco.xmlReportPaths` du `pom.xml`). Le jeton peut aussi être fourni par la
variable d'environnement `SONAR_TOKEN`.

Résultat de la dernière analyse (SonarQube Community Build 26.12, profil « Sonar way ») :

| Indicateur                                  | Résultat                                         |
|---------------------------------------------|--------------------------------------------------|
| Quality Gate                                | **Passed**                                       |
| Bugs / vulnérabilités / *security hotspots* | 0 / 0 / 0                                        |
| *Code smells* / dette technique             | 0 / **0 min** (ratio de dette 0,0 %)             |
| Notes fiabilité / sécurité / maintenabilité | A / A / A                                        |
| Couverture                                  | 97,7 % (99,1 % des lignes, 85,9 % des branches)  |
| Duplication                                 | 0,0 %                                            |
| Volume                                      | 2 894 lignes de code, 139 tests                  |

La première analyse avait relevé trois anomalies de fiabilité, corrigées depuis : un `SecureRandom` recréé à
chaque appel dans `JwtConfig` (règle S2119, désormais une instance partagée), et deux assertions de
`PrescriptionIdTest` (S5863 et S5845 : comparaison d'un objet à lui-même hors d'un test nommé `equals`,
comparaison avec un type sans rapport).

## 14. Arborescence

```
cabinet-medical-api/
├── pom.xml, mvnw, mvnw.cmd, .mvn/          construction (Maven Wrapper)
├── docker-compose.yml                      MariaDB, Oracle XE, SonarQube
├── http/demo.http                          scénario de démonstration
└── src/
    ├── main/java/fr/cabinetmedical/api/
    │   ├── CabinetMedicalApplication.java
    │   ├── config/  controller/  dto/  entity/  exception/
    │   ├── filter/  mapper/  repository/  security/  service/ (+ impl/)
    ├── main/resources/
    │   ├── application.yml (MariaDB), application-oracle.yml
    │   └── messages.properties             messages d'erreur techniques en français
    └── test/
        ├── java/fr/cabinetmedical/api/     147 tests (unitaires, slices, intégration)
        └── resources/application-test.yml
```

## 15. Limites et pistes d'amélioration

- **Migrations de schéma** : remplacer `ddl-auto: update` par Flyway ou Liquibase pour une mise en production.
- **Jetons** : ajouter des *refresh tokens* et la révocation. Passer à une signature asymétrique (RS256) si
  d'autres services doivent vérifier les jetons.
- **Documents** : au-delà de quelques Go de fichiers, déplacer les contenus vers un stockage objet (S3, MinIO)
  pour alléger la base, et ajouter une analyse antivirus des fichiers reçus.
- **Tests** : exécuter les tests d'intégration sur MariaDB et Oracle réels avec Testcontainers en intégration continue.
- **Sécurité** : limiter le débit des tentatives de connexion, et journaliser les accès aux données de santé
  (traçabilité RGPD / HDS).
