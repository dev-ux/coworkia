# Accessibilité de l'interface Coworkia

Ce document décrit les exigences d'accessibilité appliquées dans le front Angular du MVP (site pilote Paris République), comment elles sont mises en œuvre, comment elles ont été vérifiées et ce qui reste à faire.

- **Objectif** : conformité **WCAG 2.2 niveau AA**, contrôlée avec la grille **RGAA 4.1**.
- **Périmètre** : les 7 écrans du MVP : connexion, plan du site, vue liste, détail d'une salle, réservation, mes réservations, tableau de bord d'occupation.
- **État au 20 décembre 2026** : 0 erreur détectée par axe-core sur les 15 états d'écran contrôlés. Les vérifications au clavier, au zoom, à 320 px, en couleurs forcées et avec l'espacement de texte augmenté sont réussies. Les tests avec de vrais lecteurs d'écran restent à faire (voir [§ 6](#6-limites-connues-et-écarts-avec-le-dossier)).

## Sommaire

1. [Besoins par profil d'utilisateur](#1-besoins-par-profil-dutilisateur)
2. [Exigences appliquées, critère par critère](#2-exigences-appliquées-critère-par-critère)
3. [Écran par écran](#3-écran-par-écran)
4. [Briques réutilisées dans toute l'application](#4-briques-réutilisées-dans-toute-lapplication)
5. [Vérifications effectuées](#5-vérifications-effectuées)
6. [Limites connues et écarts avec le dossier](#6-limites-connues-et-écarts-avec-le-dossier)
7. [Refaire les vérifications](#7-refaire-les-vérifications)

---

## 1. Besoins par profil d'utilisateur

| Profil | Obstacle principal | Réponse dans l'interface |
|---|---|---|
| Personne aveugle (lecteur d'écran) | Un plan graphique ne transmet rien | Chaque salle et chaque poste est un bouton qui porte un nom complet (« Poste AT-07, Libre, accessible PMR, équipements : écran, prise, lampe »). Une **vue liste** donne les mêmes informations sous forme de tableau. |
| Personne malvoyante, zoom | Textes trop petits, perte de repères | Contrastes de 4,5:1 au moins, page utilisable à 200 % et à 320 px de large sans défilement horizontal, focus très visible (3 px) |
| Personne daltonienne | États distingués seulement par la couleur | Chaque état est donné par une couleur, un symbole et un mot (✓ Libre, ◐ Partiel, ✕ Complet), et les salles complètes sont en plus hachurées. |
| Handicap moteur (clavier seul, commande vocale) | Petites cibles, gestes complexes | Tout se fait au clavier, dans un ordre logique. Grandes cibles, sans glisser-déposer. Le texte visible des boutons est repris dans leur nom accessible, donc on peut les appeler à la voix. |
| Personne en fauteuil roulant | Poste physiquement inadapté | Chaque poste indique s'il est accessible PMR, et un filtre « Postes accessibles PMR » existe sur le plan et dans le parcours de réservation. |
| Handicap cognitif, troubles de l'attention | Parcours longs, erreurs incomprises | La réservation se fait en 3 étapes avec un récapitulatif. Les messages d'erreur disent quoi faire, rien n'est à ressaisir et aucune limite de temps n'est imposée. |
| Sensibilité aux animations | Mouvements gênants | `prefers-reduced-motion` respecté, y compris par le graphique ; aucun clignotement lors des mises à jour en direct |
| Personne sourde ou malentendante | Information sonore | Aucune information n'est donnée par le son. |

## 2. Exigences appliquées, critère par critère

| Critère WCAG 2.2 | Thème RGAA 4.1 | Mise en œuvre |
|---|---|---|
| 1.1.1 Contenu non textuel | 1. Images | Les symboles d'état (✓ ◐ ✕) sont décoratifs (`aria-hidden`) : le mot qui suit suffit. Le graphique d'historique (`canvas role="img"`) a pour nom un résumé visible (moyenne, pic) et toutes ses valeurs sont dans un tableau de données. |
| 1.3.1 Information et relations | 5. Tableaux, 9. Structuration, 11. Formulaires | Un seul `h1` par page et des titres hiérarchisés. Repères `header`, `nav`, `main`. Tableaux avec `caption`, `th scope="col"` et `scope="row"`. Champs regroupés dans des `fieldset` avec une `legend` (créneau, poste, période). |
| 1.3.5 Identifier la finalité des champs | 11. Formulaires | `autocomplete="email"` et `autocomplete="current-password"` sur la connexion |
| 1.4.1 Utilisation de la couleur | 3. Couleurs | État = couleur + symbole + texte, partout (plan, détail, liste, statuts de réservation). Les courbes du graphique se distinguent aussi par le trait (plein ou pointillé) et la forme des points (ronds ou triangles). |
| 1.4.3 Contraste (minimum) | 3. Couleurs | Palette mesurée et documentée dans `styles.scss`. Le texte des états va de 8,5:1 à 9,7:1 sur son fond, le texte secondaire fait 9,4:1 et le bleu principal 8,6:1 sur blanc. |
| 1.4.10 Redistribution | 10. Présentation | Pas de défilement horizontal à 320 px. Les tableaux longs passent en blocs (historique des réservations). Le tableau de données de l'occupation défile dans une zone dédiée, ce que le critère autorise pour les tableaux. |
| 1.4.11 Contraste du contenu non textuel | 3. Couleurs | Bordures des champs et des boutons, contour de focus et courbes du graphique : 3:1 au moins |
| 1.4.12 Espacement du texte | 10. Présentation | Aucun texte coupé quand on applique les espacements du critère (interligne 1,5, lettres 0,12 em, mots 0,16 em, paragraphes 2 em). |
| 1.4.13 Contenu au survol ou au focus | 10. Présentation | Pas d'infobulle porteuse d'information. L'infobulle du graphique ne fait que répéter le tableau. |
| 2.1.1 Clavier | 7. Scripts, 12. Navigation | Toutes les fonctions marchent au clavier. Sur le plan, les flèches passent d'une salle à l'autre, avec Début et Fin pour aller aux extrémités ; la grille ne compte que pour **un seul arrêt** de tabulation (technique du *roving tabindex*). |
| 2.1.2 Pas de piège au clavier | 7. Scripts | La boîte de dialogue de confirmation garde le focus tant qu'elle est ouverte, mais Échap la ferme. |
| 2.2.1 Délai ajustable | 13. Consultation | Aucune limite de temps n'est imposée pendant un parcours. Le jeton d'accès (15 min) est renouvelé automatiquement, et la session reste ouverte 7 jours. |
| 2.3.3 Animation suite à une interaction | 13. Consultation | `prefers-reduced-motion` coupe les transitions et l'animation du graphique. |
| 2.4.1 Contourner des blocs | 12. Navigation | Un lien « Aller au contenu », premier élément de la page, qui place le focus sur le titre de la page |
| 2.4.2 Titre de page | 8. Éléments obligatoires | Un titre unique par écran (« Plan du site – Coworkia »). Il change aussi à chaque étape de la réservation (« Réserver – étape 2 sur 3 : Choisir le poste – Coworkia »). |
| 2.4.3 Parcours du focus | 12. Navigation | Après chaque changement de page, le focus va sur le `h1` : le lecteur d'écran annonce la nouvelle page. Après chaque étape de la réservation, il va sur le titre de l'étape. Après une annulation, il va sur la réservation suivante. |
| 2.4.6 En-têtes et étiquettes | 9. Structuration, 11. Formulaires | Libellés explicites (« Jusqu'au (inclus) », « Comparer avec une salle ») ; boutons nommés par leur action |
| 2.4.7 Focus visible | 10. Présentation | Contour de 3 px avec décalage. Il est blanc sur l'en-tête bleu, sinon il serait invisible. |
| 2.4.11 Focus non masqué (nouveau en 2.2) | 10. Présentation | L'en-tête reste en haut de l'écran : `scroll-padding-top` réserve sa hauteur pour qu'il ne recouvre jamais l'élément qui a le focus. |
| 2.5.3 Étiquette dans le nom | 7. Scripts | Le nom accessible des boutons commence par leur texte visible. Les compléments pour le lecteur d'écran sont ajoutés en texte masqué, et non par un `aria-label` qui remplacerait ce texte. |
| 2.5.8 Taille des cibles (nouveau en 2.2) | 10. Présentation | Le critère demande 24 × 24 px. Les boutons, champs et lignes de choix font 40 à 44 px de haut, les salles du plan 104 px et les postes 104 × 64 px. |
| 3.1.1 Langue de la page | 8. Éléments obligatoires | `<html lang="fr">`, et les dates et nombres sont au format français (« 45,3 % », « lundi 21 décembre »). |
| 3.2.2 Au changement de saisie | 7. Scripts | Changer un champ ne change jamais de page et ne déplace pas le focus. |
| 3.3.1 Identification des erreurs | 11. Formulaires | Les erreurs sont écrites en clair, précédées de ⚠, et reliées au champ par `aria-describedby` et `aria-invalid`. Les erreurs du serveur sont dans une zone `role="alert"`. |
| 3.3.3 Suggestion après une erreur | 11. Formulaires | Les messages disent quoi faire (« Choisissez un poste dans la liste »). Si un poste vient d'être pris par quelqu'un d'autre, d'autres postes libres sont proposés directement. |
| 3.3.4 Prévention des erreurs | 11. Formulaires | La réservation est vérifiée sur un récapitulatif avant d'être confirmée, et l'annulation demande une confirmation. |
| 3.3.7 Saisie redondante (nouveau en 2.2) | 11. Formulaires | En revenant à une étape précédente, le créneau et le poste choisis sont conservés. |
| 3.3.8 Authentification accessible (nouveau en 2.2) | 11. Formulaires | Connexion par e-mail et mot de passe, sans test cognitif. Le collage et les gestionnaires de mots de passe fonctionnent. |
| 4.1.2 Nom, rôle, valeur | 7. Scripts | États exposés : `aria-expanded` (salle ouverte), `aria-sort` (tri de la liste), `aria-current` (page et étape en cours), `aria-disabled` (poste non réservable). |
| 4.1.3 Messages de statut | 7. Scripts | Annonces via `LiveAnnouncer` (`aria-live="polite"`), sans déplacer le focus : poste réservé en direct, réservation confirmée, annulée, fichier exporté. |

## 3. Écran par écran

### Coquille de l'application ([`app`](../front/src/app/app.html))

- **Liens et repères** : le lien d'évitement est le premier élément de la page. Viennent ensuite les repères `header`, `nav` (« Navigation principale ») et `main`.
- **Menu adapté au rôle** : le lien de la page en cours porte `aria-current="page"`.
- **En-tête** : il reste en haut de l'écran sans masquer le focus, et passe sur deux lignes sur petit écran.
- **Changement de page** : le titre de l'onglet change (stratégie `TitreStrategy`), et le focus va sur le `h1`.

### Connexion ([`features/connexion`](../front/src/app/features/connexion))

- **Champs** : étiquetés, avec `autocomplete`, et les erreurs sont reliées au champ.
- **Envoi d'un formulaire invalide** : le focus va sur le premier champ en erreur.
- **Erreurs du serveur** : identifiants incorrects ou trop de tentatives, elles sont annoncées par `role="alert"`.
- **Session expirée** : un message l'explique, au lieu d'un simple retour à l'écran de connexion.

### Plan du site ([`features/plan`](../front/src/app/features/plan))

- **Les 8 salles** :
  - ce sont des boutons dont le nom reprend le texte visible : « Atlas · AT, 14 postes libres sur 20, Partiel » ;
  - les flèches passent d'une salle à l'autre, Début et Fin vont aux extrémités, Entrée ouvre la salle ;
  - `aria-expanded` indique la salle ouverte.
- **Détail d'une salle** :
  - chaque poste est un bouton de 104 × 64 px qui donne son code, son état, son accessibilité PMR et ses équipements ;
  - un poste non réservable reste atteignable au clavier, avec `aria-disabled` : on peut toujours lire son état, ce que `disabled` empêcherait.
- **Vue liste** :
  - c'est une alternative complète au plan : un tableau Salle · Poste · État · PMR · Équipements ;
  - le tri se fait par des boutons placés dans les en-têtes, et `aria-sort` indique l'ordre ;
  - le bouton « Plan / Liste » permet de passer de l'un à l'autre à tout moment.
- **Mises à jour en direct** : quand quelqu'un réserve, le plan se met à jour sans rechargement. Le changement est annoncé (« Poste AT-05 réservé de 17 h 30 à 20 h ») sans déplacer le focus. Les annonces sont regroupées, au plus une toutes les 5 secondes.

### Réservation ([`features/reservations/reserver`](../front/src/app/features/reservations/reserver))

- **Un parcours en 3 étapes**, une décision par écran : créneau, puis poste, puis vérification.
- **Repères** : un indicateur « Étape X sur 3 » marque l'étape en cours (`aria-current="step"`) et les étapes terminées. Le titre de l'onglet change et le focus va sur le titre de l'étape.
- **Créneau** : il se choisit dans des listes qui ne proposent que des heures valides (après le début, 10 h au plus), donc on ne peut pas saisir un créneau impossible.
- **Poste** : boutons radio regroupés par salle. Si aucun poste n'est choisi, un message relié au groupe s'affiche et le focus va sur le premier poste.
- **Récapitulatif** : une liste de définitions (`dl`), avec « Changer de poste » et « Changer de créneau » qui ne perdent rien de ce qui a été saisi.
- **Conflit** (poste pris entre-temps) : le message est annoncé, et les postes libres proposés par l'API sont des boutons qui mettent le récapitulatif à jour.
- **Confirmation** : elle est annoncée, et le focus va sur le titre « Réservation confirmée ».

### Mes réservations ([`features/reservations/mes-reservations`](../front/src/app/features/reservations/mes-reservations))

- **Réservations à venir** : une liste de cartes avec un titre par réservation. Le bouton s'affiche « Annuler », et le lecteur d'écran entend « Annuler la réservation du poste AT-07, lundi 21 décembre, de 9 h à 12 h ».
- **Confirmation d'annulation** : une boîte de dialogue qui garde le focus. Il est d'abord placé sur « Non, la garder », pour que l'action destructrice ne soit jamais celle par défaut. Échap ferme la boîte et rend le focus au bouton qui l'a ouverte.
- **Après l'annulation** : elle est annoncée, et le focus va sur la réservation suivante, ou sur le titre de la section s'il n'en reste plus.
- **Historique** : un tableau qui passe en blocs sur petit écran.

### Tableau de bord d'occupation ([`features/occupation/tableau-bord`](../front/src/app/features/occupation/tableau-bord))

- **En ce moment** :
  - le taux global est écrit en toutes lettres : « 42 % des postes sont occupés : 42 sur 99 » ;
  - un tableau donne le détail par salle, et la petite barre n'est qu'une illustration (`aria-hidden`), masquée sur petit écran.
- **Historique** :
  - la période se choisit par des boutons radio dans un `fieldset`, avec une date de fin et une salle à comparer ;
  - le graphique (`canvas role="img"`) prend pour nom le résumé affiché dessous ;
  - le **tableau de données** qui suit contient toutes les valeurs du graphique et celles de toutes les salles ;
  - sa zone de défilement est atteignable au clavier (`tabindex="0"`, `role="region"`).
- **Export CSV** : le bouton est décrit par une aide (« lisible dans Excel »), et la fin du téléchargement est annoncée.

## 4. Briques réutilisées dans toute l'application

| Brique | Rôle |
|---|---|
| [`shared/annonceur.service.ts`](../front/src/app/shared/annonceur.service.ts) | `annoncer()` sert pour le résultat d'une action de l'utilisateur et parle immédiatement. `signalerChangement()` sert pour les changements qui viennent du temps réel : les messages sont regroupés, au plus un toutes les 5 secondes, pour ne pas saturer le lecteur d'écran. |
| [`core/layout/titre.strategy.ts`](../front/src/app/core/layout/titre.strategy.ts) | Titre de page « X – Coworkia » à partir du `title` de chaque route |
| [`shared/libelles.ts`](../front/src/app/shared/libelles.ts) | Une seule source pour les libellés et symboles d'état, pour garantir « couleur + symbole + texte » partout |
| [`shared/selecteur-creneau`](../front/src/app/shared/selecteur-creneau) | Choix du créneau avec des champs natifs étiquetés dans un `fieldset`. Les heures de fin proposées sont toujours valides. |
| [`styles.scss`](../front/src/styles.scss) | Palette avec contrastes mesurés, `:focus-visible`, classe `.sr-only`, lien d'évitement, `scroll-padding-top`, `prefers-reduced-motion` |
| Angular CDK a11y | `LiveAnnouncer`, et le piège à focus de la boîte de dialogue (`MatDialog`) |

Règles suivies dans le code :
- les **éléments HTML natifs** d'abord (`button`, `input type="radio"`, `select`, `table`, `fieldset`), les attributs ARIA seulement en complément ;
- **pas d'`aria-label` qui remplace un texte visible** : on ajoute du texte masqué à la suite (critère 2.5.3) ;
- un poste non réservable reste focalisable, avec `aria-disabled` plutôt que `disabled`.

## 5. Vérifications effectuées

Vérifications faites le 20 décembre 2026, sur l'application lancée en local avec les données de test (`V2__donnees_test.sql`).

Outils :
- **Navigateur** : Chrome 159, piloté par Puppeteer.
- **Audit automatique** : axe-core 4.14.1, avec les règles WCAG 2.0, 2.1 et 2.2, niveaux A et AA.

### Audit automatique (axe-core)

| Écran et état | Erreurs |
|---|---|
| Connexion, vide puis avec erreurs | 0 |
| Plan du site, détail d'une salle, vue liste | 0 |
| Réservation : étape 1, étape 2, étape 2 avec erreur, étape 3, confirmation, conflit avec postes proposés | 0 |
| Mes réservations, boîte de dialogue d'annulation | 0 |
| Tableau de bord : 7 jours, 30 jours avec comparaison d'une salle | 0 |

En cours de développement, axe a relevé un défaut : le nom accessible des postes ne commençait pas par leur texte visible (critère 2.5.3). Il est corrigé, voir § 4.

### Vérifications manuelles (scénarios scriptés)

| Vérification | Résultat |
|---|---|
| Parcours complet au clavier seul : connexion → plan → salle → réservation → confirmation → mes réservations → annulation | Réussi |
| Ordre de tabulation sur le plan : lien d'évitement, menu, créneau, filtres, bascule Plan/Liste, **un seul arrêt** pour toute la grille de salles | Logique |
| Focus après changement de page, après chaque étape, après une erreur, après une annulation, après la fermeture de la boîte de dialogue | Toujours placé au bon endroit |
| Annonces des lecteurs d'écran : contenu de la région `aria-live` après une réservation en direct, une confirmation, une annulation, un export | Messages attendus |
| Largeur de 320 px (équivalent d'un zoom à 400 %) sur toutes les pages | Pas de défilement horizontal |
| Zoom 200 % (fenêtre de 640 px CSS) : plan, réservation, mes réservations | Pas de défilement horizontal |
| Espacement du texte du critère 1.4.12 | Aucun texte coupé |
| Couleurs forcées (mode contraste élevé de Windows, émulé) | États lisibles grâce aux symboles et au texte, bordures et focus visibles |
| Focus non masqué par l'en-tête (2.4.11), en tabulant dans une page qu'on fait défiler | Réussi, après correction (voir ci-dessous) |

**Défaut trouvé et corrigé.** L'élément racine d'Angular (`app-root`) s'affiche par défaut en ligne (`display: inline`). Pour cette raison, l'en-tête cessait de rester en haut de l'écran au-delà d'environ 450 px de défilement, et pouvait recouvrir l'élément qui avait le focus. Corrigé par `:host { display: block; }` dans `app.scss`.

## 6. Limites connues et écarts avec le dossier

**Ce qui reste à faire avant la mise en service du site pilote :**

| Point | Pourquoi c'est important | Action prévue |
|---|---|---|
| **Pas encore de test avec un vrai lecteur d'écran** (NVDA + Firefox, VoiceOver + Safari) | Les vérifications ci-dessus contrôlent ce qui est exposé aux technologies d'assistance, mais pas la façon dont chaque lecteur le restitue. En particulier, les champs de date natifs sont lus différemment selon le navigateur. | Campagne de tests manuels sur les 7 écrans |
| **Pas d'audit RGAA complet** (106 critères) | axe-core ne détecte qu'une partie des défauts | Audit avant mise en pilote, puis publication de la déclaration d'accessibilité |
| **Pas de déclaration d'accessibilité ni de moyen de contact** | Exigés par le RGAA pour un service en production | À publier avec l'audit |
| **Pas encore d'atelier avec des utilisateurs** | Les vérifications techniques ne remplacent pas un usage réel | Atelier avec 3 à 5 membres du site République, comme prévu au dossier |

**Écarts assumés avec le dossier de conception :**

| Prévu au dossier | Réalisé | Raison |
|---|---|---|
| Plan en SVG avec `role` et `aria-label` | Plan en grille CSS de boutons HTML | Les boutons natifs sont focalisables, nommés par leur texte et compatibles avec la commande vocale sans ARIA supplémentaire. La disposition reprend celle du site. |
| Deux liens d'évitement (« Aller au contenu », « Aller au plan ») | Un seul (« Aller au contenu ») | Sur la page du plan, le contenu commence par le plan : le second lien aurait mené au même endroit. |
| Thème à fort contraste | Compatibilité avec le mode couleurs forcées du système | Le mode du système est celui que les personnes concernées utilisent déjà ; l'interface y reste lisible. |
| Motifs hachurés sur le plan | Hachures sur les salles et postes complets uniquement | Les autres états sont déjà distingués par le symbole et le texte. |

**Points à connaître :**
- **Graphique d'historique** : l'infobulle ne s'ouvre qu'à la souris. Toutes ses informations sont dans le tableau de données qui suit le graphique.
- **Tableau de données du tableau de bord** : sur petit écran, il défile horizontalement (10 colonnes), dans une zone atteignable au clavier. C'est une exception prévue par le critère 1.4.10.
- **Annonces en direct** : les changements faits par les autres utilisateurs ne sont annoncés que sur la page du plan, la seule où ils comptent pour la personne. Ailleurs, les données se mettent à jour sans être annoncées.

## 7. Refaire les vérifications

À faire à chaque nouvelle fonctionnalité :

1. **Audit automatique** : extension axe DevTools sur chaque écran et chaque état (erreur, confirmation, boîte de dialogue ouverte). Objectif : 0 erreur.
2. **Clavier seul**, sans souris :
   - suivre tout le parcours ;
   - vérifier que le focus est toujours visible, jamais caché par l'en-tête, et qu'il arrive au bon endroit après chaque action.
3. **Zoom et petit écran** : zoom à 200 % puis 400 % (ou une fenêtre de 320 px de large), sans défilement horizontal de la page ni texte coupé.
4. **Lecteur d'écran** :
   - NVDA + Firefox sous Windows, VoiceOver + Safari sous macOS ;
   - chaque élément est annoncé avec son nom, son rôle et son état ;
   - les messages (erreur, confirmation, changement en direct) sont lus sans que le focus bouge.
5. **Préférences du système** :
   - mode contraste élevé de Windows (ou émulation « forced-colors » dans les outils de développement de Chrome) ;
   - réduction des animations.

Comptes de test : voir la section « Comptes de démonstration » du [README](../README.md).
