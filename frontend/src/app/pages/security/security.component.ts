import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import * as QRCode from 'qrcode';

import { MfaService, MfaSetup } from '../../core/mfa.service';

@Component({
  selector: 'app-security',
  imports: [ReactiveFormsModule],
  template: `
    <section class="mx-auto w-full max-w-md rounded-xl bg-white p-6 shadow">
      <h1 class="mb-4 text-2xl font-bold">Security</h1>

      @if (error()) {
        <p class="mb-4 text-sm text-red-600">{{ error() }}</p>
      }

      @if (recoveryCodes().length > 0) {
        <-- One-time recovery codes. Only a hash is stored, like a Shown once, right after enabling: the server only keeps their hashes -->
        <div class="rounded border border-amber-400 bg-amber-50 p-4">
          <h2 class="mb-2 font-semibold">Save your recovery codes</h2>
          <p class="mb-3 text-sm">
            Each code works once if you lose your phone. They will not be shown again.
          </p>
          <ul class="mb-3 grid grid-cols-2 gap-1 font-mono text-sm">
            @for (c of recoveryCodes(); track c) {
              <li>{{ c }}</li>
            }
          </ul>
          <div class="flex gap-2">
            <button type="button" class="btn-secondary" (click)="copyCodes()">
              {{ copied() ? 'Copied' : 'Copy' }}
            </button>
            <button type="button" class="btn" (click)="doneWithCodes()">I have saved them</button>
          </div>
        </div>
      } @else if (enabled() === null) {
        <p>Loading...</p>
      } @else if (enabled()) {
        <p class="mb-4">Two-factor authentication is <strong>on</strong>.</p>

        <h2 class="mb-2 font-semibold">Turn it off</h2>
        <p class="mb-3 text-sm text-slate-600">
          You need your password and a current code from your authenticator app.
        </p>
        <form [formGroup]="disableForm" (ngSubmit)="disable()" class="flex flex-col gap-3">
          <label class="flex flex-col gap-1 text-sm font-medium">
            Password
            <input type="password" formControlName="password" autocomplete="current-password" class="input" />
          </label>
          <label class="flex flex-col gap-1 text-sm font-medium">
            Code
            <input type="text" formControlName="code" inputmode="numeric" maxlength="6" autocomplete="one-time-code" class="input" />
          </label>
          <button type="submit" class="btn" [disabled]="disableForm.invalid">Turn off</button>
        </form>
      } @else if (setup()) {
        <p class="mb-3 text-sm">
          Scan this QR code with an authenticator app (Google Authenticator, Authy, Aegis...),
          then type the 6-digit code it shows.
        </p>
        <img [src]="qr()" width="220" height="220" alt="QR code to set up two-factor authentication" class="mx-auto mb-3" />
        <p class="mb-4 break-all text-center text-xs text-slate-600">
          Cannot scan? Enter this key by hand: <span class="font-mono">{{ setup()?.secret }}</span>
        </p>

        <form [formGroup]="confirmForm" (ngSubmit)="confirm()" class="flex flex-col gap-3">
          <label class="flex flex-col gap-1 text-sm font-medium">
            Code from the app
            <input type="text" formControlName="code" inputmode="numeric" maxlength="6" autocomplete="one-time-code" class="input" />
          </label>
          <button type="submit" class="btn" [disabled]="confirmForm.invalid">Confirm and turn on</button>
        </form>
      } @else {
        <p class="mb-4 text-sm text-slate-600">
          Add a second step to your login: a code from an app on your phone.
        </p>
        <button type="button" class="btn" (click)="start()">Turn on two-factor authentication</button>
      }
    </section>
  `,
})
export class SecurityComponent {
  private fb = inject(FormBuilder);
  private mfa = inject(MfaService);

  protected enabled = signal<boolean | null>(null); // null while loading
  protected setup = signal<MfaSetup | null>(null);
  protected qr = signal('');
  protected recoveryCodes = signal<string[]>([]);
  protected error = signal('');
  protected copied = signal(false);

  protected confirmForm = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });
  protected disableForm = this.fb.nonNullable.group({
    password: ['', Validators.required],
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });

  constructor() {
    this.mfa.status().subscribe({
      next: (s) => this.enabled.set(s.enabled),
      error: () => this.error.set('Could not load the two-factor status.'),
    });
  }

  // Step 1: the server creates a secret; we draw it as a QR code.
  protected start(): void {
    this.error.set('');
    this.mfa.setup().subscribe({
      next: (s) => {
        QRCode.toDataURL(s.otpauthUri, { width: 220, margin: 1 })
          .then((url) => {
            this.qr.set(url);
            this.setup.set(s);
          })
          .catch(() => this.error.set('Could not draw the QR code.'));
      },
      error: (e: HttpErrorResponse) => this.fail(e, 'Could not start the setup.'),
    });
  }

  // Step 2: a valid code proves the app has the secret; only then it is turned on.
  protected confirm(): void {
    if (this.confirmForm.invalid) {
      return;
    }
    this.error.set('');
    this.mfa.enable(this.confirmForm.getRawValue().code).subscribe({
      next: (res) => {
        this.recoveryCodes.set(res.recoveryCodes);
        this.enabled.set(true);
        this.setup.set(null);
        this.confirmForm.reset();
      },
      error: (e: HttpErrorResponse) => this.fail(e, 'Invalid code.'),
    });
  }

  protected disable(): void {
    if (this.disableForm.invalid) {
      return;
    }
    this.error.set('');
    const { password, code } = this.disableForm.getRawValue();
    this.mfa.disable(password, code).subscribe({
      next: () => {
        this.enabled.set(false);
        this.disableForm.reset();
      },
      error: (e: HttpErrorResponse) => this.fail(e, 'Could not turn it off.'),
    });
  }

  protected async copyCodes(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.recoveryCodes().join('\n'));
      this.copied.set(true);
    } catch {
      // clipboard not available: the user can select the text by hand
    }
  }

  protected doneWithCodes(): void {
    this.recoveryCodes.set([]);
    this.copied.set(false);
  }

  private fail(e: HttpErrorResponse, fallback: string): void {
    this.error.set(e.error?.error ?? fallback);
  }
}
