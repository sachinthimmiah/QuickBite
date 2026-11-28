import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../../../core/services/auth';
import { Router,RouterLink } from '@angular/router';
@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  email: string = '';
  password: string = '';

  errorMessage: string = '';

  isloading: boolean = false;
  successMessage: string = '';

  constructor() {
     const state = this.router.getCurrentNavigation()?.extras.state;

     if (state?.['registrationSuccess']) {
       this.successMessage = 'Registration successful! Please login.';
     }

     if (state?.['passwordResetSuccess']) {
       this.successMessage = 'Password reset successful! Please login.';
     }
  }

  private authservice = inject(Auth);

  private cdr = inject(ChangeDetectorRef);

  private router = inject(Router);
  login() {
    if (this.isloading) {
      return;
    }

    this.errorMessage = '';

    if (!this.email.trim() || !this.password) {
      this.errorMessage = 'Email and password are required';
      return;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(this.email.trim())) {
      this.errorMessage = 'Please enter a valid email address';
      return;
    }

    this.isloading = true;
    this.authservice.login(this.email.trim(), this.password).subscribe({
      next: (response) => {
        //save the token in session storage
        this.authservice.saveToken(response.token);

        this.authservice.saveRole(response.role);
        console.log('Login successfull for :', response.name);

        this.authservice.getUser().subscribe({
          next: (user) => {
            this.isloading = false;
            this.authservice.saveUser(user);
            console.log('User details:', user);

            if (response.role === 'USER') {
              this.router.navigate(['/customer/dashboard']);
            } else if (response.role === 'ADMIN') {
              this.router.navigate(['/admin/dashboard']);
            } else if (response.role === 'RESTAURANT_OWNER') {
              this.router.navigate(['/restaurant/dashboard']);
            } else {
              this.authservice.clearsession();

              this.errorMessage = 'Invalid user role. Please contact support.';

              this.cdr.markForCheck();
            }
          },

          error: (error) => {
            this.isloading = false;

            this.authservice.clearsession();

            this.errorMessage = 'Unable to fetch user details. Please login again.';

            this.cdr.markForCheck();
          },
        });
      },

      error: (error) => {
        this.isloading = false;

        if (error.status === 0) {
          this.errorMessage = 'Unable to connect to the server. Please try again.';
        } else if (error.status === 401) {
          this.errorMessage = 'Invalid email or password.';
        } else if (error.status === 429) {
          this.errorMessage = 'Too many login attempts. Please try again later.';
        } else if (error.status === 503) {
          this.errorMessage = 'Service is unavailable. Please try again later.';
        } else {
          this.errorMessage = error.error?.error || 'Login failed. Please try again.';
        }

        this.cdr.markForCheck();
      },
    });
  }
}
