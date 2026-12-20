-- =====================================================================
-- Coworkia - MVP Paris République
-- V2 : données de test (développement et recette uniquement)
-- =====================================================================
-- Contenu :
--   - le site Paris République
--   - ses 8 salles et 100 postes (cf. plan fourni)
--   - un compte par rôle + 20 membres fictifs
--   - des réservations sur les 30 derniers jours et les 7 prochains
--   - les relevés d'occupation (toutes les 15 min) des 30 derniers jours
--
-- Les dates sont calculées à partir du jour où le script est exécuté,
-- pour que l'application ait toujours des données "récentes".
--
-- Mots de passe (hachés en Argon2id, mêmes paramètres que Spring Security) :
--   membre@coworkia.test        Membre2027!   (et tous les membres fictifs)
--   gestionnaire@coworkia.test  Gestion2027!
--   admin@coworkia.test         Admin2027!
-- =====================================================================


-- ---------------------------------------------------------------------
-- Site (identifiant fixe pour pouvoir l'utiliser directement côté front)
-- ---------------------------------------------------------------------
INSERT INTO site (id, nom, adresse, fuseau_horaire)
VALUES ('00000000-0000-0000-0000-000000000001',
        'Paris République',
        'Place de la République, 75011 Paris',
        'Europe/Paris');


-- ---------------------------------------------------------------------
-- Salles : disposition du plan en 4 colonnes x 2 lignes
-- ---------------------------------------------------------------------
INSERT INTO zone (site_id, code, nom, capacite, plan_x, plan_y)
VALUES ('00000000-0000-0000-0000-000000000001', 'AT', 'Atlas',   20, 0, 0),
       ('00000000-0000-0000-0000-000000000001', 'BO', 'Boréal',  20, 1, 0),
       ('00000000-0000-0000-0000-000000000001', 'CA', 'Calypso', 15, 2, 0),
       ('00000000-0000-0000-0000-000000000001', 'DE', 'Delta',   15, 3, 0),
       ('00000000-0000-0000-0000-000000000001', 'EC', 'Echo',    10, 0, 1),
       ('00000000-0000-0000-0000-000000000001', 'FJ', 'Fjord',   10, 1, 1),
       ('00000000-0000-0000-0000-000000000001', 'GA', 'Gaïa',     5, 2, 1),
       ('00000000-0000-0000-0000-000000000001', 'HE', 'Hélios',   5, 3, 1);


-- ---------------------------------------------------------------------
-- Postes : AT-01 à AT-20, BO-01 à BO-20, ... (100 au total)
-- - placés dans la salle sur des rangées de 5
-- - les postes 01 et 02 de chaque salle sont accessibles PMR
-- - la première moitié des postes d'une salle a un écran externe
-- ---------------------------------------------------------------------
INSERT INTO espace (site_id, zone_id, code, numero, accessible_pmr, equipements, plan_x, plan_y)
SELECT z.site_id,
       z.id,
       z.code || '-' || lpad(n::text, 2, '0'),
       n,
       n <= 2,
       CASE WHEN n <= z.capacite / 2
            THEN ARRAY['ecran', 'prise', 'lampe']
            ELSE ARRAY['prise', 'lampe']
       END,
       (n - 1) % 5,
       (n - 1) / 5
FROM zone z
CROSS JOIN LATERAL generate_series(1, z.capacite) AS n;

-- Un poste désactivé (en maintenance) pour tester la fonctionnalité admin
UPDATE espace SET actif = FALSE WHERE code = 'HE-05';


-- ---------------------------------------------------------------------
-- Utilisateurs
-- ---------------------------------------------------------------------
INSERT INTO utilisateur (site_id, email, mot_de_passe_hash, nom, prenom, role)
VALUES ('00000000-0000-0000-0000-000000000001', 'membre@coworkia.test',
        '$argon2id$v=19$m=16384,t=2,p=1$8/pspVgMdKNeXH8BeyGAPg$40Ljspg+utDiPBTWR/oy9dzIp58F6kwn/ZE1Zj3XHlU',
        'Martin', 'Léa', 'MEMBRE'),
       ('00000000-0000-0000-0000-000000000001', 'gestionnaire@coworkia.test',
        '$argon2id$v=19$m=16384,t=2,p=1$fXIfPdWtg4rVD78Dw21ZIw$uU5Il6l/PWpLRVnKJu5k88ITdGeggubsaHB/zsjk3YE',
        'Bernard', 'Karim', 'GESTIONNAIRE'),
       ('00000000-0000-0000-0000-000000000001', 'admin@coworkia.test',
        '$argon2id$v=19$m=16384,t=2,p=1$rbOk8z9+AnDg/a5H6qQV+w$v31NsrtoVfq+YfhBK+gHYjrLB6mS+srK4q6c55RveJo',
        'Dubois', 'Sophie', 'ADMIN');

-- 20 membres fictifs pour alimenter l'historique (mot de passe : Membre2027!)
INSERT INTO utilisateur (site_id, email, mot_de_passe_hash, nom, prenom, role)
SELECT '00000000-0000-0000-0000-000000000001',
       lower(unaccent_prenom) || '.' || lower(unaccent_nom) || '@coworkia.test',
       '$argon2id$v=19$m=16384,t=2,p=1$8/pspVgMdKNeXH8BeyGAPg$40Ljspg+utDiPBTWR/oy9dzIp58F6kwn/ZE1Zj3XHlU',
       nom, prenom, 'MEMBRE'
FROM (VALUES
        ('Thomas',  'Thomas',  'Petit',    'Petit'),
        ('Camille', 'Camille', 'Durand',   'Durand'),
        ('Hugo',    'Hugo',    'Leroy',    'Leroy'),
        ('Chloé',   'Chloe',   'Moreau',   'Moreau'),
        ('Lucas',   'Lucas',   'Simon',    'Simon'),
        ('Inès',    'Ines',    'Laurent',  'Laurent'),
        ('Nathan',  'Nathan',  'Lefebvre', 'Lefebvre'),
        ('Manon',   'Manon',   'Michel',   'Michel'),
        ('Yanis',   'Yanis',   'Garcia',   'Garcia'),
        ('Emma',    'Emma',    'David',    'David'),
        ('Mehdi',   'Mehdi',   'Bertrand', 'Bertrand'),
        ('Sarah',   'Sarah',   'Roux',     'Roux'),
        ('Julien',  'Julien',  'Vincent',  'Vincent'),
        ('Aïcha',   'Aicha',   'Fournier', 'Fournier'),
        ('Antoine', 'Antoine', 'Morel',    'Morel'),
        ('Clara',   'Clara',   'Girard',   'Girard'),
        ('Maxime',  'Maxime',  'André',    'Andre'),
        ('Fatou',   'Fatou',   'Mercier',  'Mercier'),
        ('Paul',    'Paul',    'Blanc',    'Blanc'),
        ('Zoé',     'Zoe',     'Guerin',   'Guerin')
     ) AS m(prenom, unaccent_prenom, nom, unaccent_nom);


-- ---------------------------------------------------------------------
-- Réservations du membre de test (visibles dans "Mes réservations")
-- Insérées en premier pour être prioritaires sur les données générées.
-- ---------------------------------------------------------------------
WITH jours_ouvres AS (
    SELECT d::date AS jour,
           row_number() OVER (ORDER BY d) AS rang
    FROM generate_series(current_date + 1, current_date + 10, interval '1 day') AS d
    WHERE extract(isodow FROM d) < 6
),
membre AS (
    SELECT id FROM utilisateur WHERE email = 'membre@coworkia.test'
)
INSERT INTO reservation (site_id, espace_id, utilisateur_id, debut, fin, statut, annulee_le, cree_le)
SELECT e.site_id, e.id, membre.id,
       (j.jour + r.heure_debut) AT TIME ZONE 'Europe/Paris',
       (j.jour + r.heure_fin)   AT TIME ZONE 'Europe/Paris',
       r.statut,
       CASE WHEN r.statut = 'ANNULEE' THEN now() END,
       now() - interval '2 days'
FROM (VALUES
        ('AT-07', 1, time '09:00', time '12:00', 'CONFIRMEE'),
        ('EC-03', 2, time '14:00', time '18:00', 'CONFIRMEE'),
        ('BO-01', 3, time '09:00', time '13:00', 'CONFIRMEE'),
        ('CA-10', 4, time '09:00', time '18:00', 'ANNULEE')
     ) AS r(code, rang, heure_debut, heure_fin, statut)
JOIN jours_ouvres j ON j.rang = r.rang
JOIN espace e ON e.code = r.code
CROSS JOIN membre;


-- ---------------------------------------------------------------------
-- Réservations générées : jours ouvrés de J-30 à J+7,
-- deux créneaux par jour (matin 9h-13h, après-midi 14h-18h).
-- Le taux de remplissage varie selon la salle pour avoir un historique
-- un peu réaliste. Le tirage utilise hashtext() : le résultat est donc
-- toujours le même d'une exécution à l'autre pour une même date.
-- ---------------------------------------------------------------------
WITH taux_salle (code, taux) AS (
    VALUES ('AT', 70), ('BO', 55), ('CA', 80), ('DE', 60),
           ('EC', 45), ('FJ', 65), ('GA', 85), ('HE', 40)
),
membres AS (
    SELECT id, row_number() OVER (ORDER BY email) - 1 AS idx
    FROM utilisateur
    WHERE role = 'MEMBRE' AND email <> 'membre@coworkia.test'
),
nb_membres AS (
    SELECT count(*) AS n FROM membres
),
jours AS (
    SELECT d::date AS jour
    FROM generate_series(current_date - 30, current_date + 7, interval '1 day') AS d
    WHERE extract(isodow FROM d) < 6
),
creneaux (libelle, heure_debut, heure_fin) AS (
    VALUES ('matin', time '09:00', time '13:00'),
           ('aprem', time '14:00', time '18:00')
),
tirage AS (
    SELECT e.id AS espace_id,
           e.site_id,
           (j.jour + c.heure_debut) AT TIME ZONE 'Europe/Paris' AS debut,
           (j.jour + c.heure_fin)   AT TIME ZONE 'Europe/Paris' AS fin,
           abs(hashtext(e.code || j.jour::text || c.libelle)::bigint) % 100        AS de_remplissage,
           abs(hashtext(e.code || j.jour::text || c.libelle || 'm')::bigint)       AS de_membre,
           abs(hashtext(e.code || j.jour::text || c.libelle || 'a')::bigint) % 100 AS de_annulation,
           t.taux
    FROM espace e
    JOIN zone z        ON z.id = e.zone_id
    JOIN taux_salle t  ON t.code = z.code
    CROSS JOIN jours j
    CROSS JOIN creneaux c
    WHERE e.actif
)
INSERT INTO reservation (site_id, espace_id, utilisateur_id, debut, fin, statut, annulee_le, cree_le)
SELECT tr.site_id,
       tr.espace_id,
       m.id,
       tr.debut,
       tr.fin,
       CASE
           WHEN tr.de_annulation < 5 THEN 'ANNULEE'      -- environ 5 % d'annulations
           WHEN tr.fin <= now()      THEN 'TERMINEE'
           ELSE 'CONFIRMEE'
       END,
       CASE WHEN tr.de_annulation < 5 THEN least(tr.debut - interval '1 day', now()) END,
       least(tr.debut - interval '3 days', now() - interval '1 day')
FROM tirage tr
CROSS JOIN nb_membres nb
JOIN membres m ON m.idx = tr.de_membre % nb.n
WHERE tr.de_remplissage < tr.taux
-- Un créneau déjà pris par le membre de test est simplement ignoré
-- (la contrainte d'exclusion pas_de_chevauchement sert d'arbitre).
ON CONFLICT DO NOTHING;


-- ---------------------------------------------------------------------
-- Relevés d'occupation : toutes les 15 min, de 8h à 20h, jours ouvrés,
-- sur les 30 derniers jours. C'est le même calcul que celui de la tâche
-- planifiée de l'API, qui prendra le relais pour la suite.
-- ---------------------------------------------------------------------
WITH instants AS (
    SELECT (d::date + t::time) AT TIME ZONE 'Europe/Paris' AS horodatage
    FROM generate_series(current_date - 30, current_date, interval '1 day') AS d
    CROSS JOIN generate_series(timestamp '2000-01-01 08:00',
                               timestamp '2000-01-01 20:00',
                               interval '15 minutes') AS t
    WHERE extract(isodow FROM d) < 6
),
postes_actifs AS (
    SELECT zone_id, count(*) AS nb_total
    FROM espace
    WHERE actif
    GROUP BY zone_id
)
INSERT INTO occupation_snapshot (site_id, zone_id, horodatage, nb_occupes, nb_total, taux)
SELECT z.site_id,
       z.id,
       i.horodatage,
       count(DISTINCT r.espace_id),
       pa.nb_total,
       round(100.0 * count(DISTINCT r.espace_id) / pa.nb_total, 2)
FROM zone z
JOIN postes_actifs pa ON pa.zone_id = z.id
CROSS JOIN instants i
LEFT JOIN espace e      ON e.zone_id = z.id
LEFT JOIN reservation r ON r.espace_id = e.id
                       AND r.statut IN ('CONFIRMEE', 'TERMINEE')
                       AND r.debut <= i.horodatage
                       AND r.fin   >  i.horodatage
WHERE i.horodatage <= now()
GROUP BY z.site_id, z.id, i.horodatage, pa.nb_total;
