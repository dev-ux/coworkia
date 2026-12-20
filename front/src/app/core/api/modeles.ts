/**
 * Types des réponses de l'API (miroir des DTO Java).
 * Les dates arrivent en chaîne ISO 8601 (UTC pour les instants).
 */

export type Role = 'MEMBRE' | 'GESTIONNAIRE' | 'ADMIN';

export interface UtilisateurConnecte {
  id: string;
  prenom: string;
  nom: string;
  role: Role;
  siteId: string;
}

export interface JetonReponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  utilisateur: UtilisateurConnecte;
}

export interface Site {
  id: string;
  nom: string;
  adresse: string;
  fuseauHoraire: string;
  capaciteTotale: number;
}

export type EtatZone = 'LIBRE' | 'PARTIEL' | 'COMPLET';
export type EtatPoste = 'LIBRE' | 'RESERVE' | 'OCCUPE';

export interface Zone {
  id: string;
  code: string;
  nom: string;
  capacite: number;
  postesReservables: number;
  postesLibres: number;
  etat: EtatZone;
  planX: number;
  planY: number;
}

export interface Espace {
  id: string;
  code: string;
  numero: number;
  zoneCode: string;
  zoneNom: string;
  accessiblePmr: boolean;
  equipements: string[];
  actif: boolean;
  etat: EtatPoste;
  reservable: boolean;
  planX: number;
  planY: number;
}

export interface ZoneDetail {
  zone: Zone;
  espaces: Espace[];
}

export type StatutReservation = 'CONFIRMEE' | 'ANNULEE' | 'TERMINEE';

export interface Reservation {
  id: string;
  espaceId: string;
  espaceCode: string;
  zoneCode: string;
  zoneNom: string;
  debut: string;
  fin: string;
  statut: StatutReservation;
  creeLe: string;
  annuleeLe: string | null;
}

export interface PosteAlternatif {
  espaceId: string;
  code: string;
  zoneNom: string;
  accessiblePmr: boolean;
}

/** Corps d'erreur de l'API (RFC 9457). */
export interface Probleme {
  status: number;
  title: string;
  detail: string;
  erreurs?: Record<string, string>;
  alternatives?: PosteAlternatif[];
}

export type TypeMessageOccupation =
  | 'RESERVATION_CREEE'
  | 'RESERVATION_ANNULEE'
  | 'POSTE_ACTIVE'
  | 'POSTE_DESACTIVE';

export interface MessageOccupation {
  type: TypeMessageOccupation;
  espaceId: string;
  espaceCode: string;
  zoneCode: string;
  debut: string | null;
  fin: string | null;
  horodatage: string;
}

export interface OccupationDirecte {
  horodatage: string;
  postesOccupes: number;
  postesActifs: number;
  taux: number;
  salles: { code: string; nom: string; postesOccupes: number; postesActifs: number; taux: number }[];
}

export type Periode = 'JOUR' | 'SEMAINE' | 'MOIS';

export interface PointHistorique {
  debut: string;
  tauxMoyen: number;
  tauxMax: number | null;
}

export interface Historique {
  periode: Periode;
  du: string;
  au: string;
  granularite: 'HEURE' | 'JOUR';
  site: PointHistorique[];
  salles: { code: string; nom: string; points: PointHistorique[] }[];
}
