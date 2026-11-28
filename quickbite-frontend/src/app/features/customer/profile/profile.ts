import { Component, inject, OnInit, ChangeDetectorRef, DestroyRef } from '@angular/core';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { Auth, UserResponse } from '../../../core/services/auth';
import { ProfileApi } from '../../../core/services/profile-api';

@Component({
  selector: 'app-profile',
  imports: [FormsModule],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile implements OnInit {
  private authservice = inject(Auth);
  private profileservice = inject(ProfileApi);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  user: UserResponse | null = null;

  name = '';

  currentPassword = '';

  newPassword = '';

  confirmPassword = '';

  showCurrentPassword = false;

  showNewPassword = false;

  showConfirmPassword = false;

  isloading = false;

  isUpdating = false;

  isChangingPassword = false;

  errorMessage = '';

  profileErrorMessage = '';

  profileSuccessMessage = '';

  passwordErrorMessage = '';

  ngOnInit(): void {
    this.loadProfile();
  }

  private getSession(): { userId: number; token: string } | null {
    try {
      const user = this.authservice.getSavedUser();
      const token = this.authservice.getToken();

      if (
        !user ||
        !Number.isSafeInteger(user.id) ||
        user.id <= 0 ||
        !token ||
        this.authservice.isTokenexpired() ||
        this.authservice.getRole() !== 'USER'
      ) {
        return null;
      }

      return {
        userId: user.id,
        token,
      };
    } catch {
      return null;
    }
  }

  private isSessionValid(userId: number, token: string): boolean {
    const session = this.getSession();

    return session !== null && session.userId === userId && session.token === token;
  }

  private isValidUser(user: UserResponse, userId: number): boolean {
    return (
      !!user &&
      user.id === userId &&
      typeof user.name === 'string' &&
      user.name.trim().length > 0 &&
      typeof user.email === 'string' &&
      user.email.trim().length > 0
    );
  }

  private redirectToLogin(): void {
    this.user = null;
    this.clearPasswordFields();
    this.authservice.clearsession();
    this.router.navigate(['/login']);
  }

  loadProfile(): void {
    if (this.isloading || this.isUpdating || this.isChangingPassword) {
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    this.isloading = true;
    this.errorMessage = '';
    this.profileErrorMessage = '';
    this.profileSuccessMessage = '';
    this.user = null;

    this.authservice
      .getUser()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isloading = false;

          if (!this.destroyRef.destroyed) {
            this.cdr.markForCheck();
          }
        }),
      )
      .subscribe({
        next: (user) => {
          if (!this.isSessionValid(session.userId, session.token)) {
            this.redirectToLogin();
            return;
          }

          if (!this.isValidUser(user, session.userId)) {
            this.errorMessage = 'Invalid profile information.';
            return;
          }

          this.user = user;
          this.name = user.name;

          this.authservice.saveUser(user);

          this.cdr.markForCheck();
        },

        error: () => {
          this.errorMessage = 'Unable to load your profile. Please try again.';

          this.cdr.markForCheck();
        },
      });
  }

  getInitial(): string {
    return this.user?.name?.trim().charAt(0).toUpperCase() || 'U';
  }

  canUpdateProfile(): boolean {
    return (
      !!this.user &&
      !this.isloading &&
      !this.isUpdating &&
      !this.isChangingPassword &&
      this.name.trim().length > 0 &&
      this.name.trim().length <= 100 &&
      this.name.trim() !== this.user.name
    );
  }

  updateProfile(): void {
    if (!this.canUpdateProfile() || !this.user) {
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    const originalEmail = this.user.email;

    const requestedName = this.name.trim();

    this.isUpdating = true;
    this.profileErrorMessage = '';
    this.profileSuccessMessage = '';

    this.profileservice
      .updateProfile({
        name: requestedName,
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isUpdating = false;

          if (!this.destroyRef.destroyed) {
            this.cdr.markForCheck();
          }
        }),
      )
      .subscribe({
        next: (user) => {
          if (!this.isSessionValid(session.userId, session.token)) {
            this.redirectToLogin();
            return;
          }

          if (!this.isValidUser(user, session.userId) || user.email !== originalEmail) {
            this.profileErrorMessage =
              'Unable to verify the updated profile. Refresh your profile.';

            return;
          }

          this.user = user;
          this.name = user.name;

          this.authservice.saveUser(user);

          this.profileSuccessMessage = 'Profile updated successfully.';

          this.cdr.markForCheck();
        },

        error: (error: HttpErrorResponse) => {
          this.profileErrorMessage =
            error.status === 400
              ? 'The submitted name was rejected. Check your name.'
              : 'Profile update could not be confirmed. Refresh your profile.';

          this.cdr.markForCheck();
        },
      });
  }

  resetProfileForm(): void {
    if (this.isUpdating || !this.user) {
      return;
    }

    this.name = this.user.name;
    this.profileErrorMessage = '';
    this.profileSuccessMessage = '';
  }

  canChangePassword(): boolean {
    return (
      !!this.user &&
      !this.isloading &&
      !this.isUpdating &&
      !this.isChangingPassword &&
      this.currentPassword.length > 0 &&
      this.newPassword.length > 0 &&
      this.confirmPassword.length > 0
    );
  }

  changePassword(): void {
    if (!this.canChangePassword()) {
      return;
    }

    this.passwordErrorMessage = '';

    if (this.newPassword !== this.confirmPassword) {
      this.passwordErrorMessage = 'New password and confirmation do not match.';
      return;
    }

    if (this.newPassword === this.currentPassword) {
      this.passwordErrorMessage = 'New password must be different from the current password.';
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    this.isChangingPassword = true;

    this.profileservice
      .changePassword({
        currentPassword: this.currentPassword,
        newPassword: this.newPassword,
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isChangingPassword = false;

          if (!this.destroyRef.destroyed) {
            this.cdr.markForCheck();
          }
        }),
      )
      .subscribe({
        next: () => {
          this.clearPasswordFields();

          if (this.authservice.getToken() === session.token) {
            this.authservice.clearsession();
          }

          this.router.navigate(['/login'], {
            replaceUrl: true,
          });
        },

        error: (error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.clearPasswordFields();
            return;
          }

          if (error.status === 400 || error.status === 403) {
            this.passwordErrorMessage =
              'Password change rejected. Check your current password and password requirements.';
          } else {
            this.passwordErrorMessage =
              'Password change could not be confirmed. Sign in again before retrying.';
          }

          this.clearPasswordFields();
          this.cdr.markForCheck();
        },
      });
  }

  clearPasswordFields(): void {
    this.currentPassword = '';
    this.newPassword = '';
    this.confirmPassword = '';

    this.showCurrentPassword = false;
    this.showNewPassword = false;
    this.showConfirmPassword = false;
  }

  backToDashboard(): void {
    if (this.isUpdating || this.isChangingPassword) {
      return;
    }

    this.clearPasswordFields();
    this.router.navigate(['/customer/dashboard']);
  }
}
