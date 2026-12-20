-- =====================================================================
-- Coworkia - MVP Paris République
-- V1 : création du schéma de la base
-- =====================================================================
-- Nécessaire pour la contrainte d'exclusion (espace_id WITH =) sur un index GiST.
-- btree_gist est une extension "trusted" : le propriétaire de la base peut la créer.
CREATE EXTENSION IF NOT EXISTS btree_gist;


-- ---------------------------------------------------------------------
-- Site : un lieu Coworkia (un seul pour le MVP : Paris République)
-- ---------------------------------------------------------------------
CREATE TABLE site (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nom             VARCHAR(100) NOT NULL,
    adresse         VARCHAR(255) NOT NULL,
    fuseau_horaire  VARCHAR(50)  NOT NULL DEFAULT 'Europe/Paris',
    CONSTRAINT uk_site_nom UNIQUE (nom)
);


-- ---------------------------------------------------------------------
-- Zone : une salle du site (Atlas, Boréal, ...)
-- plan_x / plan_y : position de la salle dans la grille du plan
-- ---------------------------------------------------------------------
CREATE TABLE zone (
    id        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    site_id   UUID         NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    code      VARCHAR(2)   NOT NULL,
    nom       VARCHAR(50)  NOT NULL,
    capacite  INTEGER      NOT NULL,
    plan_x    INTEGER      NOT NULL DEFAULT 0,
    plan_y    INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT uk_zone_site_code UNIQUE (site_id, code),
    CONSTRAINT uk_zone_id_site   UNIQUE (id, site_id),   -- cible des FK composites
    CONSTRAINT ck_zone_code      CHECK (code ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_zone_capacite  CHECK (capacite > 0)
);

CREATE INDEX idx_zone_site ON zone (site_id);


-- ---------------------------------------------------------------------
-- Espace : un poste de travail réservable par une seule personne
-- Le code reprend celui de la salle : AT-01, AT-02, ...
-- site_id est dupliqué volontairement (filtrage par site, futur multi-sites) ;
-- la FK composite garantit qu'il reste cohérent avec celui de la zone.
-- ---------------------------------------------------------------------
CREATE TABLE espace (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    site_id         UUID         NOT NULL,
    zone_id         UUID         NOT NULL,
    code            VARCHAR(10)  NOT NULL,
    numero          INTEGER      NOT NULL,
    accessible_pmr  BOOLEAN      NOT NULL DEFAULT FALSE,
    equipements     TEXT[]       NOT NULL DEFAULT '{}',
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    plan_x          INTEGER      NOT NULL DEFAULT 0,
    plan_y          INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT fk_espace_zone FOREIGN KEY (zone_id, site_id)
        REFERENCES zone (id, site_id) ON DELETE CASCADE,
    CONSTRAINT uk_espace_site_code UNIQUE (site_id, code),
    CONSTRAINT uk_espace_zone_numero UNIQUE (zone_id, numero),
    CONSTRAINT uk_espace_id_site UNIQUE (id, site_id),
    CONSTRAINT ck_espace_code CHECK (code ~ '^[A-Z]{2}-[0-9]{2}$'),
    CONSTRAINT ck_espace_numero CHECK (numero > 0)
);

CREATE INDEX idx_espace_site ON espace (site_id);
CREATE INDEX idx_espace_zone ON espace (zone_id);


-- ---------------------------------------------------------------------
-- Utilisateur : membre, gestionnaire ou administrateur
-- Le mot de passe est stocké haché (Argon2id), jamais en clair.
-- ---------------------------------------------------------------------
CREATE TABLE utilisateur (
    id                 UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    site_id            UUID          NOT NULL REFERENCES site (id),
    email              VARCHAR(255)  NOT NULL,
    mot_de_passe_hash  VARCHAR(255)  NOT NULL,
    nom                VARCHAR(100)  NOT NULL,
    prenom             VARCHAR(100)  NOT NULL,
    role               VARCHAR(20)   NOT NULL,
    cree_le            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_utilisateur_role CHECK (role IN ('MEMBRE', 'GESTIONNAIRE', 'ADMIN'))
);

-- E-mail unique sans tenir compte de la casse
CREATE UNIQUE INDEX uk_utilisateur_email ON utilisateur (lower(email));
CREATE INDEX idx_utilisateur_site ON utilisateur (site_id);


-- ---------------------------------------------------------------------
-- Reservation : un utilisateur réserve un espace sur un créneau
-- ---------------------------------------------------------------------
CREATE TABLE reservation (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    site_id         UUID         NOT NULL,
    espace_id       UUID         NOT NULL,
    utilisateur_id  UUID         NOT NULL REFERENCES utilisateur (id),
    debut           TIMESTAMPTZ  NOT NULL,
    fin             TIMESTAMPTZ  NOT NULL,
    statut          VARCHAR(20)  NOT NULL DEFAULT 'CONFIRMEE',
    cree_le         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    annulee_le      TIMESTAMPTZ,
    version         BIGINT       NOT NULL DEFAULT 0,   -- verrouillage optimiste (@Version)
    CONSTRAINT fk_reservation_espace FOREIGN KEY (espace_id, site_id)
        REFERENCES espace (id, site_id),
    CONSTRAINT ck_reservation_creneau CHECK (fin > debut),
    CONSTRAINT ck_reservation_statut  CHECK (statut IN ('CONFIRMEE', 'ANNULEE', 'TERMINEE')),
    CONSTRAINT ck_reservation_annulation CHECK (
        (statut = 'ANNULEE' AND annulee_le IS NOT NULL)
        OR (statut <> 'ANNULEE' AND annulee_le IS NULL)
    ),
    -- Règle centrale du MVP : un poste ne peut pas avoir deux réservations
    -- confirmées qui se chevauchent, même si deux requêtes arrivent en même temps.
    -- '[)' : un créneau 9h-12h et un créneau 12h-14h ne se chevauchent pas.
    CONSTRAINT pas_de_chevauchement EXCLUDE USING gist (
        espace_id WITH =,
        tstzrange(debut, fin, '[)') WITH &&
    ) WHERE (statut = 'CONFIRMEE')
);

-- Recherche de disponibilité d'un poste
CREATE INDEX idx_reservation_espace_debut ON reservation (espace_id, debut);
-- "Mes réservations"
CREATE INDEX idx_reservation_utilisateur ON reservation (utilisateur_id, debut DESC);
-- Occupation en cours / historique par site
CREATE INDEX idx_reservation_site_creneau ON reservation USING gist (site_id, tstzrange(debut, fin, '[)'));


-- ---------------------------------------------------------------------
-- RefreshToken : jeton de rafraîchissement opaque, stocké haché,
-- à usage unique (rotation) et révocable
-- ---------------------------------------------------------------------
CREATE TABLE refresh_token (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    utilisateur_id  UUID         NOT NULL REFERENCES utilisateur (id) ON DELETE CASCADE,
    token_hash      VARCHAR(64)  NOT NULL,   -- SHA-256 en hexadécimal
    expire_le       TIMESTAMPTZ  NOT NULL,
    revoque         BOOLEAN      NOT NULL DEFAULT FALSE,
    cree_le         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_token_utilisateur ON refresh_token (utilisateur_id);


-- ---------------------------------------------------------------------
-- OccupationSnapshot : relevé agrégé par salle, calculé toutes les 15 min.
-- Les graphiques d'historique lisent cette table plutôt que les réservations.
-- ---------------------------------------------------------------------
CREATE TABLE occupation_snapshot (
    id           UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    site_id      UUID          NOT NULL,
    zone_id      UUID          NOT NULL,
    horodatage   TIMESTAMPTZ   NOT NULL,
    nb_occupes   INTEGER       NOT NULL,
    nb_total     INTEGER       NOT NULL,
    taux         NUMERIC(5, 2) NOT NULL,   -- en pourcentage, 0.00 à 100.00
    CONSTRAINT fk_snapshot_zone FOREIGN KEY (zone_id, site_id)
        REFERENCES zone (id, site_id) ON DELETE CASCADE,
    CONSTRAINT uk_snapshot_zone_horodatage UNIQUE (zone_id, horodatage),
    CONSTRAINT ck_snapshot_valeurs CHECK (
        nb_total >= 0 AND nb_occupes >= 0 AND nb_occupes <= nb_total
        AND taux BETWEEN 0 AND 100
    )
);

CREATE INDEX idx_snapshot_site_horodatage ON occupation_snapshot (site_id, horodatage);
