import { Component } from '@angular/core';

@Component({
  selector: 'app-terms',
  template: `
    <article class="legal">
      <h1>Terms of Service</h1>
      <p><em>Last updated: November 2026</em></p>

      <h2>1. Acceptance</h2>
      <p>
        By creating an account or using ft_transcendence you agree to these terms. If you do
        not agree, please do not use the service.
      </p>

      <h2>2. Your account</h2>
      <p>
        You must provide a valid email address and keep your credentials safe. You are
        responsible for the activity that happens under your account.
      </p>

      <h2>3. Fair play and acceptable use</h2>
      <ul>
        <li>Do not use chess engines or any outside help during games against other players.</li>
        <li>Do not harass, insult or threaten other users.</li>
        <li>Do not try to break, overload or gain unauthorized access to the service.</li>
        <li>Choose a username that is not offensive or misleading.</li>
      </ul>

      <h2>4. Availability</h2>
      <p>
        This is an educational project. The service is provided "as is", without guarantees of
        availability, and it may change or be shut down at any time.
      </p>

      <h2>5. Suspension</h2>
      <p>We may suspend or delete accounts that break these terms.</p>

      <h2>6. Changes</h2>
      <p>We may update these terms. The date at the top shows the latest version.</p>

      <h2>7. Contact</h2>
      <p>For any privacy question, write to <strong>davidperezpla3&#64;gmail.com</strong>.</p>
    </article>
  `,
})
export class TermsComponent {}
