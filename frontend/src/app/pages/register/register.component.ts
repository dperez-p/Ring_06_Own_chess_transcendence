import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';

import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="mx-auto w-full max-w-sm rounded-xl bg-white p-6 shadow">
      <h2 class="mb-4 text-2xl font-bold">Register</h2>

      <form [formGroup]="form" (ngSubmit)="submit()" class="flex flex-col gap-4">
        <label class="flex flex-col gap-1 text-sm font-medium">
          Email
          <input type="email" formControlName="email" autocomplete="email" class="input" />
          @if (form.controls.email.touched && form.controls.email.invalid) {
            <small class="font-normal text-red-600">Enter a valid email</small>
          }
        </label>

        <label class="flex flex-col gap-1 text-sm font-medium">
          Username
          <input type="text" formControlName="username" autocomplete="username" class="input" />
          @if (form.controls.username.touched && form.controls.username.invalid) {
            <small class="font-normal text-red-600">
              3-50 characters: letters, numbers and underscore
            </small>
          }
        </label>

        <label class="flex flex-col gap-1 text-sm font-medium">
          Password
          <input
            type="password"
            formControlName="password"
            autocomplete="new-password"
            class="input"
          />
          @if (form.controls.password.touched && form.controls.password.invalid) {
            <small class="font-normal text-red-600">8-72 characters</small>
          }
        </label>

        @if (error()) {
          <p class="text-sm text-red-600">{{ error() }}</p>
        }

        <button type="submit" class="btn" [disabled]="form.invalid || loading()">
          Create account
        </button>
      </form>

      <p class="mt-4 text-sm text-slate-600">
        Already registered?
        <a routerLink="/login" class="font-medium text-blue-700 hover:underline">Login</a>
      </p>
    </section>
  `,
})
export class RegisterComponent {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);

  // These rules mirror the backend ones (RegisterRequest). The backend is the real
  // authority: this validation is only here to give instant feedback.
  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    username: [
      '',
      [
        Validators.required,
        Validators.minLength(3),
        Validators.maxLength(50),
        Validators.pattern(/^[A-Za-z0-9_]+$/),
      ],
    ],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });
  error = signal<string | null>(null);
  loading = signal(false);

  submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.loading.set(true);
    this.error.set(null);

    const data = this.form.getRawValue();
    // Register first, then log in automatically with the same credentials.
    this.auth
      .register(data)
      .pipe(switchMap(() => this.auth.login(data.email, data.password)))
      .subscribe({
        next: () => this.router.navigateByUrl('/'),
        error: (err: HttpErrorResponse) => {
          this.loading.set(false);
          // 400 -> { errors: { field: message } }   409 -> { error: message }
          const fieldErrors = err.error?.errors;
          this.error.set(
            fieldErrors
              ? Object.values(fieldErrors).join('. ')
              : (err.error?.error ?? 'Registration failed'),
          );
        },
      });
  }
}
