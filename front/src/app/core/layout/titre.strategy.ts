import { Injectable, inject } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';

/**
 * Titre unique pour chaque page (RGAA 8.6, WCAG 2.4.2) : « Plan du site – Coworkia ».
 * C'est la première chose qu'annonce un lecteur d'écran après un changement de page.
 */
@Injectable({ providedIn: 'root' })
export class TitreStrategy extends TitleStrategy {
  private readonly titre = inject(Title);

  override updateTitle(etat: RouterStateSnapshot): void {
    const titrePage = this.buildTitle(etat);
    this.titre.setTitle(titrePage ? `${titrePage} – Coworkia` : 'Coworkia');
  }
}
