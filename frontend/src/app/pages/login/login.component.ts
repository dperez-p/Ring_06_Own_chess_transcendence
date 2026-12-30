import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="mx-auto w-full max-w-sm rounded-xl bg-white p-6 shadow">
      @if (mfaToken()) {
        <!-- Step 2: the password was right, now the second factor -->
        <h2 class="mb-2 text-2xl font-bold">Two-factor authentication</h2>
        <p class="mb-4 text-sm text-slate-600">
          Enter the 6-digit code from your authenticator app, or one of your recovery codes.
        </p>

        <form [formGroup]="codeForm" (ngSubmit)="submitCode()" class="flex flex-col gap-4">
          <label class="flex flex-col gap-1 text-sm font-medium">
            Code
            <input
              type="text"
              formControlName="code"
              autocomplete="one-time-code"
              maxlength="32"
              class="input"
            />
          </label>

          @if (error()) {
            <p class="text-sm text-red-600">{{ error() }}</p>
          }

          <button type="submit" class="btn" [disabled]="codeForm.invalid || loading()">Verify</button>
          <button type="button" class="btn-secondary" (click)="cancel()">Back</button>
        </form>
      } @else {
        <!-- Step 1: email and password -->
        <h2 class="mb-4 text-2xl font-bold">Login</h2>

        <form [formGroup]="form" (ngSubmit)="submit()" class="flex flex-col gap-4">
          <label class="flex flex-col gap-1 text-sm font-medium">
            Email
            <input type="email" formControlName="email" autocomplete="email" class="input" />
          </label>

          <label class="flex flex-col gap-1 text-sm font-medium">
            Password
            <input
              type="password"
              formControlName="password"
              autocomplete="current-password"
              class="input"
            />
          </label>

          @if (error()) {
            <p class="text-sm text-red-600">{{ error() }}</p>
          }

          <button type="submit" class="btn" [disabled]="form.invalid || loading()">Login</button>
        </form>

        <div class="mt-6 space-y-2">
          <p class="text-center text-sm text-gray-500">or</p>
          <a class="btn-secondary block text-center" href="/api/auth/oauth/42/login">Sign in with 42</a>
          <a class="btn-secondary block text-center" href="/api/auth/oauth/google/login">Sign in with Google</a>
        </div>
        <p class="mt-4 text-sm text-slate-600">
          No account?
          <a routerLink="/register" class="font-medium text-blue-700 hover:underline">Register</a>
        </p>
      }
    </section>
  `,
})
export class LoginComponent {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);

  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  // Step 2 form: an authenticator code (6 digits) or a recovery code (XXXXX-XXXXX).
  codeForm = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.maxLength(32)]],
  });

  error = signal<string | null>(null);
  loading = signal(false);
  // Set when the password was right but the account needs a second factor.
  mfaToken = signal<string | null>(null);

  submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.loading.set(true);
    this.error.set(null);

    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: (res) => {
        if (res.mfaRequired && res.mfaToken) {
          // No session yet: ask for the code.
          this.loading.set(false);
          this.mfaToken.set(res.mfaToken);
        } else {
          this.router.navigateByUrl('/');
        }
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.error.set(err.error?.error ?? 'Login failed');
      },
    });
  }

  submitCode(): void {
    const token = this.mfaToken();
    if (this.codeForm.invalid || !token) {
      return;
    }
    this.loading.set(true);
    this.error.set(null);

    this.auth.loginWithMfa(token, this.codeForm.getRawValue().code.trim()).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const message = err.error?.error ?? 'Verification failed';
        if (err.status === 401 && String(message).includes('expired')) {
          // The temporary token only lasts a few minutes: start again.
          this.cancel();
        }
        this.error.set(message);
      },
    });
  }

  // Back to step 1.
  cancel(): void {
    this.mfaToken.set(null);
    this.codeForm.reset();
    this.form.controls.password.reset();
    this.error.set(null);
  }
}
