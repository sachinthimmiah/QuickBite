import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../../../core/services/auth';
import { Router,RouterLink } from '@angular/router';
import { ChangeDetectorRef } from '@angular/core';
@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  name: string = '';
  email: string = '';
  password: string = '';
  confirmPassword: string = '';
  errorMessage: string = '';

  isloading: boolean = false;

  private cdr = inject(ChangeDetectorRef);

  private authservice = inject(Auth);

  private router = inject(Router);

  register() {
    if (this.isloading) {
      return;
    }

    this.errorMessage = '';

    //field validation
    if (!this.name.trim() || !this.email.trim() || !this.password || !this.confirmPassword) {
      this.errorMessage = 'All fields are required';
      return;
    }

    if (this.name.trim().length > 100) {
      this.errorMessage = 'Name cannot exceed 100 characters';
      return;
    }

    if (this.email.trim().length > 150) {
      this.errorMessage = 'Email cannot exceed 150 characters';
      return;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(this.email.trim())) {
      this.errorMessage = 'please eneter valid email address';
      return;
    }

    if (this.password.length < 8 || this.password.length > 72) {
      this.errorMessage = 'Password must be between 8 and 72 characters';
      return;
    }

    const passwordPattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&]).+$/;

    if (!passwordPattern.test(this.password)) {
      this.errorMessage =
        'Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character';
      return;
    }

    if (this.password !== this.confirmPassword) {
      this.errorMessage = 'Password and Confirm Password do not match';
      return;
    }

    this.isloading = true;

    this.authservice.register(this.name.trim(), this.email.trim(), this.password).subscribe({
      next: (response) => {
        this.isloading = false;

        console.log('Registration successful for :', response.name);

       this.router.navigate(['/login'], {
         state: {
           registrationSuccess: true,
         },
       });

        this.cdr.markForCheck();
      },

      error: (error) => {
        this.isloading = false;

        if (error.status === 0) {
          this.errorMessage =
            'Unable to connect to the server. Please check your internet connection.';
        } else if (error.status === 429) {
          this.errorMessage = 'Too many requests. Please try again later.';
        } else if (error.status === 503) {
          this.errorMessage = 'Service is unavailable. Please try again later.';
        } else {
          this.errorMessage = error.error?.error || 'Registration failed. Please try again.';
        }

        this.cdr.markForCheck();
      },
    });
  }
}
