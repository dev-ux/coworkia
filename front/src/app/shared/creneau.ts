/**
 * Créneau choisi par l'utilisateur, en heure locale (le site est à Paris,
 * comme les utilisateurs). Converti en instants ISO pour l'API.
 */
export interface Creneau {
  /** AAAA-MM-JJ */
  date: string;
  /** HH:mm */
  debut: string;
  /** HH:mm */
  fin: string;
}

export const HEURE_OUVERTURE = 8;
export const HEURE_FERMETURE = 20;
export const DUREE_MAX_HEURES = 10;

/** Heures proposées : toutes les demi-heures de 8 h à 20 h. */
export const HEURES: string[] = Array.from(
  { length: (HEURE_FERMETURE - HEURE_OUVERTURE) * 2 + 1 },
  (_, i) => `${String(HEURE_OUVERTURE + Math.floor(i / 2)).padStart(2, '0')}:${i % 2 ? '30' : '00'}`,
);

/** Créneau proposé par défaut : de la prochaine demi-heure à +3 h, ou demain matin si le site est fermé. */
export function creneauParDefaut(maintenant = new Date()): Creneau {
  const minutes = maintenant.getHours() * 60 + maintenant.getMinutes();
  const prochaineDemiHeure = Math.ceil(minutes / 30) * 30;
  if (prochaineDemiHeure < HEURE_OUVERTURE * 60) {
    return { date: dateIso(maintenant), debut: '09:00', fin: '12:00' };
  }
  if (prochaineDemiHeure >= HEURE_FERMETURE * 60) {
    const demain = new Date(maintenant);
    demain.setDate(demain.getDate() + 1);
    return { date: dateIso(demain), debut: '09:00', fin: '12:00' };
  }
  const fin = Math.min(prochaineDemiHeure + 180, HEURE_FERMETURE * 60);
  return { date: dateIso(maintenant), debut: heure(prochaineDemiHeure), fin: heure(fin) };
}

/** Instants ISO (UTC) attendus par l'API. */
export function versIso(c: Creneau): { debut: string; fin: string } {
  return {
    debut: new Date(`${c.date}T${c.debut}:00`).toISOString(),
    fin: new Date(`${c.date}T${c.fin}:00`).toISOString(),
  };
}

/** Le créneau affiché est-il concerné par une réservation [debut, fin[ ? */
export function chevauche(c: Creneau, debutIso: string, finIso: string): boolean {
  const { debut, fin } = versIso(c);
  return new Date(debutIso) < new Date(fin) && new Date(debut) < new Date(finIso);
}

/** « jeudi 7 janvier, de 9 h à 12 h 30 » */
export function libelleCreneau(c: Creneau): string {
  const jour = new Date(`${c.date}T12:00:00`).toLocaleDateString('fr-FR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });
  return `${jour}, de ${heureLisible(c.debut)} à ${heureLisible(c.fin)}`;
}

/** « 9 h », « 12 h 30 » : plus naturel à l'oral pour un lecteur d'écran que « 09:00 ». */
export function heureLisible(hhmm: string): string {
  const [h, m] = hhmm.split(':').map(Number);
  return m ? `${h} h ${m}` : `${h} h`;
}

/** Heure locale « HH:mm » d'un instant ISO. */
export function heureLocale(iso: string): string {
  const d = new Date(iso);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

export function dateIso(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function heure(minutes: number): string {
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;
}
