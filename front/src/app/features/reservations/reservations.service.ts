import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Reservation } from '../../core/api/modeles';
import { Creneau, versIso } from '../../shared/creneau';

@Injectable({ providedIn: 'root' })
export class ReservationsService {
  private readonly http = inject(HttpClient);

  reserver(espaceId: string, creneau: Creneau): Observable<Reservation> {
    return this.http.post<Reservation>('/api/reservations', { espaceId, ...versIso(creneau) });
  }

  mesReservations(historique: boolean): Observable<Reservation[]> {
    return this.http.get<Reservation[]>('/api/reservations/moi', {
      params: new HttpParams().set('historique', historique),
    });
  }

  annuler(id: string): Observable<Reservation> {
    return this.http.delete<Reservation>(`/api/reservations/${id}`);
  }
}
