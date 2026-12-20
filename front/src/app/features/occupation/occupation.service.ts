import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Historique, OccupationDirecte, Periode } from '../../core/api/modeles';

@Injectable({ providedIn: 'root' })
export class OccupationService {
  private readonly http = inject(HttpClient);

  direct(siteId: string): Observable<OccupationDirecte> {
    return this.http.get<OccupationDirecte>(`/api/occupation/sites/${siteId}`);
  }

  historique(siteId: string, periode: Periode, au: string): Observable<Historique> {
    return this.http.get<Historique>(`/api/occupation/sites/${siteId}/historique`, {
      params: new HttpParams().set('periode', periode).set('au', au),
    });
  }

  /** Le fichier passe par HttpClient : un simple lien n'enverrait pas le jeton d'accès. */
  exportCsv(siteId: string, periode: Periode, au: string): Observable<Blob> {
    return this.http.get(`/api/occupation/sites/${siteId}/export.csv`, {
      params: new HttpParams().set('periode', periode).set('au', au),
      responseType: 'blob',
    });
  }
}
