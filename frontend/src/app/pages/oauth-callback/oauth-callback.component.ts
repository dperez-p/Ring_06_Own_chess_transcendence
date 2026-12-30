import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth.service';

// Error codes sent by the backend in the URL fragment -> text for the user.
const MESSAGES: Record<string, string> = {
  access_denied: 'You cancelled the login.',
  invalid_state: 'The login request could not be verified. Please try again.',
  email_in_use: 'That email is already registered with another login method.',
  provider_unavailable: 'This login method is not available.',
  oauth_failed: 'The login failed. Please try again.',
};

@Component({
  selector: 'app-oauth-callback',
  standalone: true,
  imports: [RouterLink],
  template: `
    <main class="mx-auto w-full max-w-md p-4 text-center">
      @if (error()) {
        <p class="mb-4 text-red-600">{{ error() }}</p>
        <a class="text-blue-600 underline" routerLink="/login">Back to login</a>
      } @else {
        <p>Signing you in...</p>
      }
    </main>
  `,
})
export class OAuthCallbackComponent {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private auth = inject(AuthService);

  protected error = signal('');

  constructor() {
    // The backend sends "#token=..." or "#error=..." (the part after the "#").
    const params = new URLSearchParams(this.route.snapshot.fragment ?? '');
    const token = params.get('token');

    if (token) {
      this.auth.setToken(token);
      // replaceUrl: the callback URL (with the token) must not stay in the history.
      this.router.navigate(['/'], { replaceUrl: true });
    } else {
      this.error.set(MESSAGES[params.get('error') ?? ''] ?? 'The login failed. Please try again.');
    }
  }
}
