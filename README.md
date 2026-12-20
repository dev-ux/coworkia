# Coworkia – MVP Paris République

Application de réservation de postes de travail pour le site Coworkia de Paris République.
Ce dépôt correspond à la question 2 de l'étude de cas : il contient l'API Spring Boot, le front Angular et les scripts SQL de la base. Les choix d'architecture sont expliqués dans le dossier de conception (question 1).

Le MVP couvre trois besoins :

- **consulter** les 8 salles et leurs 100 postes, sur un plan interactif ou sous forme de liste ;
- **réserver** un poste sur un créneau, sans double réservation possible ;
- **suivre l'occupation** en temps réel, et sur l'historique (jour, semaine, mois) pour les gestionnaires.

La facturation, le multi-sites et le reporting avancé ne font pas partie du MVP. Comme demandé dans la consigne, il n'y a ni tests automatisés ni fichier Docker.

---

## Sommaire

1. [Stack technique](#1-stack-technique)
2. [Organisation du dépôt](#2-organisation-du-dépôt)
3. [Prérequis](#3-prérequis)
4. [Installation et lancement](#4-installation-et-lancement)
5. [Base de données et données de test](#5-base-de-données-et-données-de-test)
6. [Comptes de test](#6-comptes-de-test)
7. [Plan du site et codes des postes](#7-plan-du-site-et-codes-des-postes)
8. [API REST et temps réel](#8-api-rest-et-temps-réel)
9. [Sécurité](#9-sécurité)
10. [Accessibilité](#10-accessibilité)
11. [Conventions de travail](#11-conventions-de-travail)

---

## 1. Stack technique

| Couche | Technologie | Version |
|---|---|---|
| Back-end | Java | 21 (LTS) |
| | Spring Boot (Web MVC, Data JPA, Validation, WebSocket, Security, OAuth2 Resource Server) | 4.2 |
| | Flyway (migrations SQL) | version gérée par Spring Boot |
| | springdoc-openapi (Swagger UI) | 3.3 |
| Base de données | PostgreSQL | 16 |
| Front-end | Angular (composants standalone, signals, sans zone.js) | 22 |
| | Angular Material + CDK a11y | 22 |
| | Chart.js (ng2-charts) | 4 (11) |
| | @stomp/rx-stomp + SockJS | – |
| Build | Maven (wrapper fourni), npm | – |

## 2. Organisation du dépôt

```
coworkia/
├── api/                                  # API Spring Boot
│   ├── src/main/java/fr/coworkia/api/
│   │   ├── auth/                         # connexion, jetons JWT, refresh token
│   │   ├── zones/                        # sites, salles (Zone), postes (Espace)
│   │   ├── reservations/                 # réservation, annulation, contrôle des conflits
│   │   ├── occupation/                   # temps réel, agrégation, historique, export CSV
│   │   ├── config/                       # Spring Security, WebSocket, CORS, OpenAPI
│   │   └── common/                       # gestion des erreurs, utilitaires
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/
│           ├── V1__schema.sql            # création de la base
│           └── V2__donnees_test.sql      # 8 salles, 100 postes, comptes, historique
├── front/                                # application Angular
│   └── src/app/
│       ├── core/                         # AuthService, intercepteur JWT, gardes de route
│       ├── shared/                       # composants accessibles réutilisables
│       └── features/
│           ├── plan/                     # plan du site + vue liste
│           ├── reservations/             # réserver, mes réservations
│           └── occupation/               # tableau de bord gestionnaire
├── docs/
│   └── accessibilite.md                  # document sur la prise en compte de l'accessibilité
└── README.md
```

Chaque module de l'API suit le même découpage en couches :
`controller` (points d'entrée REST et DTO) → `service` (règles métier, transactions) → `repository` (Spring Data JPA) → `domain` (entités).

## 3. Prérequis

| Outil | Version minimale | Vérification |
|---|---|---|
| JDK | 21 | `java -version` |
| Node.js | 22.22 ou plus (24 et 26 conviennent aussi) | `node -v` |
| npm | 10 | `npm -v` |
| Angular CLI | 22 (installé avec le projet) | `npx ng version` |
| PostgreSQL | 16 | `psql --version` |
| OpenSSL | – | `openssl version` (pour générer les clés JWT) |

Maven n'a pas besoin d'être installé : le wrapper `./mvnw` est fourni dans `api/`.

## 4. Installation et lancement

### 4.1 Récupérer le projet

```bash
git clone https://github.com/dev-ux/coworkia.git
cd coworkia
```

### 4.2 Créer la base PostgreSQL

```bash
psql -U postgres -c "CREATE USER coworkia WITH PASSWORD 'coworkia';"
psql -U postgres -c "CREATE DATABASE coworkia OWNER coworkia;"
psql -U postgres -d coworkia -c "CREATE EXTENSION IF NOT EXISTS btree_gist;"
```

L'extension `btree_gist` est nécessaire pour la contrainte qui empêche les doubles réservations (voir [section 5](#5-base-de-données-et-données-de-test)).

### 4.3 Générer les clés de signature JWT

Les jetons sont signés en RS256. La paire de clés n'est **jamais** versionnée (le dossier `api/keys/` est dans le `.gitignore`).

```bash
mkdir -p api/keys
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out api/keys/private.pem
openssl rsa -in api/keys/private.pem -pubout -out api/keys/public.pem
```

### 4.4 Configurer et lancer l'API

Les paramètres sont lus dans des variables d'environnement. Les valeurs ci-dessous sont celles du poste de développement :

| Variable | Valeur par défaut | Rôle |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/coworkia` | URL de la base |
| `DB_USER` | `coworkia` | utilisateur PostgreSQL |
| `DB_PASSWORD` | `coworkia` | mot de passe PostgreSQL |
| `JWT_PRIVATE_KEY` | `file:./keys/private.pem` | clé privée de signature |
| `JWT_PUBLIC_KEY` | `file:./keys/public.pem` | clé publique de vérification |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` | origine autorisée (front) |

```bash
cd api
./mvnw spring-boot:run
```

Au démarrage, Flyway crée le schéma puis insère les données de test. L'API répond sur **http://localhost:8080**.

- Documentation de l'API (Swagger UI) : http://localhost:8080/swagger-ui.html
- État de l'application : http://localhost:8080/actuator/health

### 4.5 Lancer le front Angular

Dans un second terminal :

```bash
cd front
npm install
npm start
```

L'application est disponible sur **http://localhost:4200**. Le fichier `proxy.conf.json` redirige `/api` et `/ws` vers l'API, il n'y a donc rien à configurer côté front.

### 4.6 Build de production

```bash
cd api && ./mvnw clean package      # produit api/target/coworkia-api.jar
cd front && npm run build           # produit front/dist/coworkia/browser
```

## 5. Base de données et données de test

Les deux scripts SQL se trouvent dans `api/src/main/resources/db/migration/` et sont exécutés automatiquement par Flyway au lancement de l'API.

| Script | Contenu |
|---|---|
| `V1__schema.sql` | tables `site`, `zone`, `espace`, `utilisateur`, `reservation`, `refresh_token`, `occupation_snapshot` ; clés étrangères, index, contrainte d'exclusion |
| `V2__donnees_test.sql` | le site République, ses 8 salles et 100 postes, un compte par rôle, des réservations sur les 30 derniers jours et les relevés d'occupation associés |

Pour les exécuter à la main sans passer par l'API :

```bash
psql -U coworkia -d coworkia -f api/src/main/resources/db/migration/V1__schema.sql
psql -U coworkia -d coworkia -f api/src/main/resources/db/migration/V2__donnees_test.sql
```

Pour repartir d'une base vide :

```bash
psql -U postgres -c "DROP DATABASE coworkia;"
# puis reprendre l'étape 4.2
```

Quelques règles portées directement par la base :

- **pas de double réservation** : contrainte d'exclusion sur `(espace_id, tstzrange(debut, fin))` pour les réservations confirmées ;
  ```sql
  ALTER TABLE reservation ADD CONSTRAINT pas_de_chevauchement
    EXCLUDE USING gist (espace_id WITH =, tstzrange(debut, fin) WITH &&)
    WHERE (statut = 'CONFIRMEE');
  ```
- **créneau cohérent** : `CHECK (fin > debut)` ;
- **e-mail unique** pour chaque utilisateur ;
- **verrouillage optimiste** : colonne `version` sur `reservation` ;
- **colonne `site_id` indexée** sur les tables principales, pour préparer l'arrivée des autres sites.

## 6. Comptes de test

Créés par `V2__donnees_test.sql`. Ils ne doivent servir qu'en développement.

| Rôle | E-mail | Mot de passe | Accès |
|---|---|---|---|
| Membre | `membre@coworkia.test` | `Membre2027!` | plan, réservation, mes réservations |
| Gestionnaire | `gestionnaire@coworkia.test` | `Gestion2027!` | + tableau de bord d'occupation, historique, export CSV |
| Administrateur | `admin@coworkia.test` | `Admin2027!` | + activation / désactivation des postes |

Les mots de passe sont stockés hachés (Argon2id) dans le script.

## 7. Plan du site et codes des postes

Le site compte **100 postes répartis dans 8 salles**. Chaque salle a un code de deux lettres, repris dans le code de ses postes (salle + numéro sur deux chiffres).

| Salle | Code | Postes | Codes des postes |
|---|---|---|---|
| Atlas | AT | 20 | AT-01 à AT-20 |
| Boréal | BO | 20 | BO-01 à BO-20 |
| Calypso | CA | 15 | CA-01 à CA-15 |
| Delta | DE | 15 | DE-01 à DE-15 |
| Echo | EC | 10 | EC-01 à EC-10 |
| Fjord | FJ | 10 | FJ-01 à FJ-10 |
| Gaïa | GA | 5 | GA-01 à GA-05 |
| Hélios | HE | 5 | HE-01 à HE-05 |
| **Total** | | **100** | |

La position des salles et des postes sur le plan est stockée en base (`plan_x`, `plan_y`) et non dans une image. Si l'emplacement réel d'un poste change, il suffit de mettre à jour la donnée, sans toucher au code.

## 8. API REST et temps réel

Tous les points d'entrée sont documentés dans Swagger UI. Les principaux :

| Méthode | Route | Rôle requis | Description |
|---|---|---|---|
| `POST` | `/api/auth/login` | – | connexion, renvoie le jeton d'accès |
| `POST` | `/api/auth/refresh` | cookie refresh | renouvelle le jeton d'accès |
| `POST` | `/api/auth/logout` | cookie refresh | révoque le refresh token et supprime le cookie |
| `GET` | `/api/sites/{siteId}` | authentifié | informations du site |
| `GET` | `/api/sites/{siteId}/zones?debut=&fin=&pmr=` | authentifié | salles du plan et nombre de postes libres sur le créneau |
| `GET` | `/api/sites/{siteId}/zones/{zoneId}?debut=&fin=&pmr=` | authentifié | détail d'une salle et état de chacun de ses postes |
| `GET` | `/api/sites/{siteId}/espaces?debut=&fin=&pmr=&disponibles=` | authentifié | tous les postes du site (vue liste) |
| `POST` | `/api/reservations` | MEMBRE | réserver un poste (`{espaceId, debut, fin}`, 10 h maximum) |
| `GET` | `/api/reservations/moi?historique=` | MEMBRE | mes réservations à venir, ou passées et annulées |
| `DELETE` | `/api/reservations/{id}` | propriétaire, ou gestionnaire / admin du site | annuler une réservation |
| `GET` | `/api/occupation/sites/{siteId}` | GESTIONNAIRE, ADMIN | occupation en cours par salle |
| `GET` | `/api/occupation/sites/{siteId}/historique?periode=JOUR\|SEMAINE\|MOIS&au=` | GESTIONNAIRE, ADMIN | historique d'occupation : la journée heure par heure, ou les 7 / 30 derniers jours jour par jour (`au` = dernier jour inclus, aujourd'hui par défaut) |
| `GET` | `/api/occupation/sites/{siteId}/export.csv?periode=&au=` | GESTIONNAIRE, ADMIN | export CSV de l'historique (séparateur `;`, virgule décimale, UTF-8 avec BOM : s'ouvre directement dans Excel) |
| `PATCH` | `/api/admin/espaces/{id}` | ADMIN | activer / désactiver un poste (`{"actif": false}`) |

Pour la consultation, `debut` et `fin` sont au format ISO 8601 avec fuseau (`2027-01-07T09:00:00+01:00`, avec `+` encodé en `%2B` dans l'URL). Sans créneau, l'état renvoyé est celui de l'instant présent. Un poste est `LIBRE`, `RESERVE` (réservation sur le créneau) ou `OCCUPE` (réservation en cours en ce moment) ; une salle est `LIBRE`, `PARTIEL` ou `COMPLET`. Un membre ou un gestionnaire ne peut consulter que son propre site (`403` sinon).

**Historique d'occupation** : une tâche planifiée enregistre toutes les 15 minutes, pendant les heures d'ouverture, le taux d'occupation de chaque salle (table `occupation_snapshot`). Les graphiques lisent ces relevés plutôt que toutes les réservations. La même tâche passe au statut `TERMINEE` les réservations dont le créneau est fini. Réglages : `coworkia.occupation.cron`, `ouverture` (08:00), `fermeture` (20:00) et `jours-ouvres` (du lundi au vendredi).

Codes de retour à connaître : `400` donnée invalide, `401` jeton absent ou expiré, `403` droits insuffisants, `409` poste déjà réservé sur ce créneau (la réponse contient `alternatives` : jusqu'à 5 postes libres, de la même salle en priorité), `429` trop de tentatives de connexion.

**Temps réel** : le front se connecte en STOMP sur `/ws` (SockJS) ou `/ws/websocket` (WebSocket natif) en transmettant le JWT dans l'en-tête `Authorization` de la trame `CONNECT`, puis s'abonne à `/topic/sites/{siteId}/occupation` (son propre site uniquement). Chaque réservation, annulation ou (dés)activation de poste y est publiée une fois la transaction validée, ce qui met à jour le plan de tous les écrans ouverts sans rechargement. Le canal est en lecture seule.

```json
{ "type": "RESERVATION_CREEE", "espaceId": "…", "espaceCode": "CA-05", "zoneCode": "CA",
  "debut": "2027-01-07T08:00:00Z", "fin": "2027-01-07T11:00:00Z", "horodatage": "…" }
```

`type` vaut `RESERVATION_CREEE`, `RESERVATION_ANNULEE`, `POSTE_ACTIVE` ou `POSTE_DESACTIVE` (sans `debut` ni `fin` pour ces deux derniers). Le message ne contient aucune donnée personnelle.

## 9. Sécurité

En résumé (le détail est dans le dossier de conception) :

- API sans état protégée par Spring Security ; jeton d'accès JWT signé RS256, valable 15 minutes, gardé **en mémoire** côté Angular (jamais dans le `localStorage`) ;
- refresh token opaque de 7 jours dans un cookie `HttpOnly; Secure; SameSite=Strict` limité au chemin `/api/auth`, à usage unique et stocké haché (SHA-256) en base. S'il est réutilisé après rotation, toutes les sessions de l'utilisateur sont révoquées ;
- mots de passe hachés en Argon2id ;
- limitation des échecs de connexion avec Bucket4j : 5 par compte et 20 par adresse IP sur 15 minutes, puis réponse `429` avec l'en-tête `Retry-After`. La limite par IP est plus haute parce que tous les membres présents sur le site partagent la même IP publique. Les valeurs se règlent avec `coworkia.auth.limite.par-compte`, `par-ip` et `fenetre` ;
- droits par rôle (`@PreAuthorize`) et contrôle de propriété dans les services (un membre ne peut pas annuler la réservation d'un autre) ;
- validation de chaque DTO (Bean Validation), requêtes paramétrées JPA ;
- en-têtes CSP, `X-Frame-Options: DENY`, CORS limité à l'origine du front ;
- aucun secret dans le dépôt : clés et mots de passe passent par des variables d'environnement.

> En local, le cookie `Secure` est accepté par les navigateurs sur `localhost`. En production, l'application doit être servie en HTTPS derrière un reverse proxy.
> Dans ce cas, lancer l'API avec `SERVER_FORWARD_HEADERS_STRATEGY=native` pour que la limite par IP utilise l'adresse du client transmise par le proxy, et non celle du proxy.

## 10. Accessibilité

L'interface vise la conformité **WCAG 2.2 niveau AA**, contrôlée avec la grille **RGAA 4.1**. La démarche complète (besoins par profil, critères, outils et résultats des vérifications) est décrite dans [`docs/accessibilite.md`](docs/accessibilite.md).

Le point le plus délicat est le plan : un plan graphique seul est inutilisable avec un lecteur d'écran. Le plan, une grille de boutons disposés comme les salles du site, est donc doublé d'une **vue liste** qui donne exactement les mêmes informations, et l'utilisateur peut basculer de l'un à l'autre à tout moment.

Correspondance entre les écrans, les composants Angular et les critères respectés :

| Écran | Composant Angular | Ce qui est fait | Critères WCAG |
|---|---|---|---|
| Plan du site | `features/plan/plan-salles` | 8 salles en boutons nommés (« Atlas, 14 postes libres sur 20 ») ; navigation aux flèches ; bascule Plan / Liste | 1.1.1, 2.1.1, 2.4.7 |
| Vue liste | `features/plan/liste-postes` | tableau Salle · Poste · État · PMR avec `th scope`, tri au clavier | 1.3.1 |
| Détail d'une salle | `features/plan/detail-salle` | grille de postes, chaque poste est un bouton de 44 × 44 px minimum avec son état écrit | 2.5.8, 1.4.1 |
| Réservation | `features/reservations/reserver` | 3 étapes (créneau → poste → confirmation), champs étiquetés, erreurs reliées au champ, récapitulatif | 3.3.1, 3.3.3, 3.3.7 |
| Mises à jour en direct | `shared/annonceur.service` | annonce via `LiveAnnouncer` (`aria-live="polite"`), sans déplacer le focus, au plus une fois toutes les 5 s | 4.1.3 |
| Tableau de bord gestionnaire | `features/occupation/tableau-bord` | graphique doublé d'un tableau de données, export CSV | 1.1.1, 1.3.1 |
| Toutes les pages | `app` (coquille) et `core/layout/titre.strategy` | liens d'évitement, landmarks, `lang="fr"`, titre unique par page, en-tête qui ne masque pas le focus | 2.4.1, 2.4.11, 3.1.1 |

Autres mesures appliquées partout : état d'un poste toujours indiqué par la couleur **et** une icône **et** un texte, contrastes de 4,5:1 minimum, page utilisable à 200 % de zoom et sur 320 px de large, respect de `prefers-reduced-motion`, filtre « Postes accessibles PMR ».

Vérification : audit axe-core sur les 15 états d'écran (0 erreur), parcours au clavier seul, 320 px, zoom 200 %, espacement du texte et couleurs forcées. Les tests avec NVDA et VoiceOver et l'audit RGAA complet restent à faire avant la mise en pilote (voir [`docs/accessibilite.md`](docs/accessibilite.md#6-limites-connues-et-écarts-avec-le-dossier)).

## 11. Conventions de travail

- Branche principale `main`, protégée ; une branche par fonctionnalité (`feature/plan-site`, `feature/reservation`…), fusionnée par pull request après relecture.
- Messages de commit au format `type(portée): description` (`feat`, `fix`, `docs`, `refactor`, `chore`).
- Une tâche est considérée comme terminée quand le code est relu et fusionné, que les scénarios de recette passent, que l'audit axe ne remonte aucune erreur bloquante et que ce README est à jour.
