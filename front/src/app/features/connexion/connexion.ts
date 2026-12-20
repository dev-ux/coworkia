import { Component, ElementRef, inject, input, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { versProbleme } from '../../core/erreurs/probleme';

@Component({
  selector: 'app-connexion',
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  templateUrl: './connexion.html',
  styleUrl: './connexion.scss',
})
export class Connexion {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  /** Paramètres d'URL (liaison automatique par le routeur). */
  readonly retour = input<string>();
  readonly expiree = input<string>();

  private readonly champEmail = viewChild.required<ElementRef<HTMLInputElement>>('champEmail');
  private readonly champMotDePasse = viewChild.required<ElementRef<HTMLInputElement>>('champMotDePasse');

  protected readonly formulaire = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', Validators.required],
  });

  protected readonly envoiEnCours = signal(false);
  protected readonly erreurServeur = signal<string | null>(null);

  protected valider(): void {
    this.erreurServeur.set(null);
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      // Focus sur le premier champ en erreur : son message est lu grâce à aria-describedby (RGAA 11.10)
      const premier = this.formulaire.controls.email.invalid ? this.champEmail() : this.champMotDePasse();
      premier.nativeElement.focus();
      return;
    }

    const { email, motDePasse } = this.formulaire.getRawValue();
    this.envoiEnCours.set(true);
    this.auth.connecter(email.trim(), motDePasse).subscribe({
      next: () => void this.router.navigateByUrl(this.destination()),
      error: (erreur: unknown) => {
        this.envoiEnCours.set(false);
        this.erreurServeur.set(versProbleme(erreur).detail);
        this.formulaire.controls.motDePasse.reset();
      },
    });
  }

  /** On ne redirige que vers une page interne (pas de redirection ouverte vers un autre site). */
  private destination(): string {
    const retour = this.retour();
    return retour && retour.startsWith('/') && !retour.startsWith('//') ? retour : '/plan';
  }
}
