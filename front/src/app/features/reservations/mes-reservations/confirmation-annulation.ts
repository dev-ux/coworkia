import { Component, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';

/**
 * Confirmation avant d'annuler : la boîte de dialogue du CDK garde le focus à l'intérieur,
 * se ferme avec Échap et rend le focus au bouton « Annuler » qui l'a ouverte.
 * Le focus initial est sur « Non, la garder » : l'action destructrice n'est jamais celle par défaut.
 */
@Component({
  selector: 'app-confirmation-annulation',
  imports: [MatDialogModule],
  template: `
    <h2 mat-dialog-title>Annuler la réservation ?</h2>
    <mat-dialog-content>
      <p>{{ message }}</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button type="button" class="bouton-secondaire" [mat-dialog-close]="false" cdkFocusInitial>Non, la garder</button>
      <button type="button" class="bouton-danger" [mat-dialog-close]="true">Oui, annuler</button>
    </mat-dialog-actions>
  `,
  styles: `
    button {
      min-height: 2.75rem;
      padding: 0.5rem 1rem;
      border-radius: 4px;
      font: inherit;
      font-weight: 600;
      cursor: pointer;
    }
    .bouton-secondaire {
      border: 2px solid var(--cw-bleu);
      background: #fff;
      color: var(--cw-bleu);
    }
    .bouton-danger {
      border: 2px solid var(--cw-complet-bord);
      background: var(--cw-complet-bord);
      color: #fff;
    }
  `,
})
export class ConfirmationAnnulation {
  protected readonly message = inject<string>(MAT_DIALOG_DATA);
}
