import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Espace, Zone, ZoneDetail } from '../../core/api/modeles';
import { Creneau, versIso } from '../../shared/creneau';

@Injectable({ providedIn: 'root' })
export class PlanService {
  private readonly http = inject(HttpClient);

  zones(siteId: string, creneau: Creneau, pmr: boolean): Observable<Zone[]> {
    return this.http.get<Zone[]>(`/api/sites/${siteId}/zones`, { params: this.params(creneau, pmr) });
  }

  zone(siteId: string, zoneId: string, creneau: Creneau, pmr: boolean): Observable<ZoneDetail> {
    return this.http.get<ZoneDetail>(`/api/sites/${siteId}/zones/${zoneId}`, { params: this.params(creneau, pmr) });
  }

  espaces(siteId: string, creneau: Creneau, pmr: boolean, disponibles: boolean): Observable<Espace[]> {
    return this.http.get<Espace[]>(`/api/sites/${siteId}/espaces`, {
      params: this.params(creneau, pmr).set('disponibles', disponibles),
    });
  }

  private params(creneau: Creneau, pmr: boolean): HttpParams {
    const { debut, fin } = versIso(creneau);
    return new HttpParams().set('debut', debut).set('fin', fin).set('pmr', pmr);
  }
}
