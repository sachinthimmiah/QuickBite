import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Auth } from '../../../core/services/auth';

@Component({
  selector: 'app-reset-password',
  imports: [FormsModule, RouterLink],
  templateUrl: './reset-password.html',
  styleUrl: './reset-password.css',
})
export class ResetPassword {
  private authservice = inject(Auth);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  resetToken: string = '';
  newPassword: string = '';
  confirmPassword: string = '';

  errorMessage: string = '';
  isloading: boolean = false;

  constructor() {
    this.resetToken = this.route.snapshot.queryParamMap.get('token') || '';

    if (!this.resetToken.trim()) {
      this.errorMessage = 'Invalid password reset link';
    }
  }

  resetpassword(): void {
    if (this.isloading) {
      return;
    }

    this.errorMessage = '';

    if (!this.resetToken.trim()) {
      this.errorMessage = 'Invalid password reset link';
      return;
    }

    if (!this.newPassword || !this.confirmPassword) {
      this.errorMessage = 'All fields are required';
      return;
    }

    if (this.newPassword.length < 8 || this.newPassword.length > 72) {
      this.errorMessage = 'Password must be between 8 and 72 characters';
      return;
    }

    const passwordPattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&]).+$/;

    if (!passwordPattern.test(this.newPassword)) {
      this.errorMessage =
        'Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character';
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.errorMessage = 'Passwords do not match';
      return;
    }

    this.isloading = true;

    this.authservice.resetpassword(this.resetToken, this.newPassword).subscribe({
      next: (response) => {
        this.isloading = false;

        this.authservice.clearsession();

        this.router.navigate(['/login'], {
          state: {
            passwordResetSuccess: true,
          },
        });
      },

      error: (error) => {
        this.isloading = false;

        if (error.status === 0) {
          this.errorMessage = 'Unable to connect to the server. Please try again.';
        } else if (error.status === 429) {
          this.errorMessage = 'Too many requests. Please try again later.';
        } else if (error.status === 503) {
          this.errorMessage = 'Service is unavailable. Please try again later.';
        } else {
          this.errorMessage = error.error?.error || 'Password reset failed. Please try again.';
        }

        this.cdr.markForCheck();
      },
    });
  }
}
