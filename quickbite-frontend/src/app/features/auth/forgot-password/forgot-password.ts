import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Auth } from '../../../core/services/auth';

@Component({
  selector: 'app-forgot-password',
  imports: [FormsModule, RouterLink],
  templateUrl: './forgot-password.html',
  styleUrl: './forgot-password.css',
})
export class ForgotPassword {
  
  private authservice = inject(Auth);
  private cdr = inject(ChangeDetectorRef);

  email: string = '';
  errorMessage: string = '';
  successMessage: string = '';
  isloading: boolean = false;

  forgotpassword(): void {
    if (this.isloading) {
      return;
    }

    this.errorMessage = '';
    this.successMessage = '';

    if (!this.email.trim()) {
      this.errorMessage = 'Email is required';
      return;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(this.email.trim())) {
      this.errorMessage = 'Please enter a valid email address';
      return;
    }

    this.isloading = true;

    this.authservice.forgotpassword(this.email.trim()).subscribe({
      next: (response) => {
        this.isloading = false;
        this.successMessage = response.message;
        this.cdr.markForCheck();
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
          this.errorMessage = 'Unable to process your request. Please try again.';
        }

        this.cdr.markForCheck();
      },
    });
  }
}
