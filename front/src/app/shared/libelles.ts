import { EtatPoste, EtatZone } from '../core/api/modeles';

/**
 * Libellés et symboles des états. L'état est toujours donné par un texte
 * et un symbole, en plus de la couleur (WCAG 1.4.1, RGAA 3.1).
 * Les symboles sont décoratifs (aria-hidden) : le texte suffit aux lecteurs d'écran.
 */
export const ETATS_ZONE: Record<EtatZone, { libelle: string; symbole: string; classe: string }> = {
  LIBRE: { libelle: 'Libre', symbole: '✓', classe: 'etat-libre' },
  PARTIEL: { libelle: 'Partiel', symbole: '◐', classe: 'etat-partiel' },
  COMPLET: { libelle: 'Complet', symbole: '✕', classe: 'etat-complet' },
};

export const ETATS_POSTE: Record<EtatPoste, { libelle: string; symbole: string; classe: string }> = {
  LIBRE: { libelle: 'Libre', symbole: '✓', classe: 'etat-libre' },
  RESERVE: { libelle: 'Réservé', symbole: '◐', classe: 'etat-partiel' },
  OCCUPE: { libelle: 'Occupé', symbole: '✕', classe: 'etat-complet' },
};

export const POSTE_INACTIF = { libelle: 'Indisponible', symbole: '⊘', classe: 'etat-inactif' };

export const EQUIPEMENTS: Record<string, string> = {
  ecran: 'écran',
  prise: 'prise',
  lampe: 'lampe',
};

export function libelleEquipements(equipements: string[]): string {
  return equipements.map((e) => EQUIPEMENTS[e] ?? e).join(', ');
}

/** « 14 postes libres sur 20 », avec les accords. */
export function libellePostesLibres(libres: number, total: number): string {
  return `${libres} ${libres > 1 ? 'postes libres' : 'poste libre'} sur ${total}`;
}
