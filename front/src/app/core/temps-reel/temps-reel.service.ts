import { Injectable, effect, inject } from '@angular/core';
import { RxStomp } from '@stomp/rx-stomp';
import { Observable, defer, firstValueFrom, map } from 'rxjs';
import SockJS from 'sockjs-client';

import { MessageOccupation } from '../api/modeles';
import { AuthService } from '../auth/auth.service';

/**
 * Connexion temps réel à l'API (STOMP sur SockJS : WebSocket, avec repli
 * automatique si un proxy le bloque).
 *
 * Le jeton JWT est transmis dans la trame CONNECT ; il est relu à chaque
 * (re)connexion pour toujours envoyer un jeton valide. La connexion est fermée
 * à la déconnexion de l'utilisateur.
 */
@Injectable({ providedIn: 'root' })
export class TempsReelService {
  private readonly auth = inject(AuthService);
  private stomp: RxStomp | null = null;

  constructor() {
    effect(() => {
      if (!this.auth.connecte()) {
        this.fermer();
      }
    });
  }

  /** Changements d'occupation du site, au fil de l'eau. */
  occupation(siteId: string): Observable<MessageOccupation> {
    return defer(() => this.client().watch(`/topic/sites/${siteId}/occupation`)).pipe(
      map((message) => JSON.parse(message.body) as MessageOccupation),
    );
  }

  private client(): RxStomp {
    if (!this.stomp) {
      const stomp = new RxStomp();
      stomp.configure({
        webSocketFactory: () => new SockJS('/ws'),
        reconnectDelay: 5000,
        heartbeatIncoming: 0,
        heartbeatOutgoing: 20000,
        beforeConnect: async (client: RxStomp) => {
          const jeton = this.auth.jeton ?? (await firstValueFrom(this.auth.rafraichir()));
          client.configure({ connectHeaders: jeton ? { Authorization: `Bearer ${jeton}` } : {} });
        },
      });
      stomp.activate();
      this.stomp = stomp;
    }
    return this.stomp;
  }

  private fermer(): void {
    if (this.stomp) {
      void this.stomp.deactivate();
      this.stomp = null;
    }
  }
}
