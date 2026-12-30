import { Component } from '@angular/core';

@Component({
  selector: 'app-privacy',
  template: `
    <article class="legal">
      <h1>Privacy Policy</h1>
      <p><em>Last updated: November 2026</em></p>

      <p>
        ft_transcendence is an online chess platform built as an educational project at
        42 Málaga. This page explains what personal data we handle and why.
      </p>

      <h2>1. Data we collect</h2>
      <ul>
        <li>Your email address and username, provided when you register.</li>
        <li>Your password, which we never store in plain text: only a salted BCrypt hash.</li>
        <li>Your games and moves, so we can show your history and statistics.</li>
      </ul>

      <h2>2. Why we use it</h2>
      <p>
        To create and secure your account, to let you play against other users, and to show
        your game history. We do not use your data for advertising or profiling.
      </p>

      <h2>3. How it is stored</h2>
      <p>
        Data is stored in a PostgreSQL database on our server. All connections between your
        browser and our server use HTTPS. After you log in, an authentication token is kept in
        your browser's local storage so you stay signed in; it expires after one hour and is
        removed when you log out.
      </p>

      <h2>4. Sharing</h2>
      <p>
        We do not sell or share your personal data with third parties. Your username is visible
        to other players in games you take part in.
      </p>

      <h2>5. Your rights</h2>
      <p>
        You can ask us to access, correct or delete your data at any time, as provided by the
        European data protection regulation (GDPR). When an account is deleted, its personal
        data is removed.
      </p>

      <h2>6. Contact</h2>
      <p>For any privacy question, write to <strong>davidperezpla3&#64;gmail.com</strong>.</p>
    </article>
  `,
})
export class PrivacyComponent {}
