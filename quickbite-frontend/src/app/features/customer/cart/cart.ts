import { Component, inject, OnInit, ChangeDetectorRef, DestroyRef } from '@angular/core';

import { Cart as CartService, CartResponse } from '../../../core/services/cart';
import { Router, RouterLink } from '@angular/router';
import { CartValidation, CartPriceChange } from '../../../core/services/cart-validation';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

@Component({
  selector: 'app-cart',
  imports: [RouterLink],
  templateUrl: './cart.html',
  styleUrl: './cart.css',
})
export class Cart implements OnInit {
  private cartservice = inject(CartService);

  private cartvalidationservice = inject(CartValidation);

  private cdr = inject(ChangeDetectorRef);

  private router = inject(Router);

  private destroyRef = inject(DestroyRef);

  isInventoryValid: boolean = false;

  cart: CartResponse | null = null;

  cartErrorMessage: string = '';

  showClearCartDialog: boolean = false;

  isValidatingCart: boolean = false;

  cartValidationMessage: string = '';

  isRestaurantValid: boolean = false;

  isMenuValid: boolean = false;

  isCheckoutRequested: boolean = false;

  priceChanges: CartPriceChange[] = [];

  isPriceValid: boolean = false;

  ngOnInit(): void {
    this.loadCart();
    this.validateRestaurant();
  }

  loadCart(): void {
    this.cart = this.cartservice.getCart();

    if (!this.cart) {
      this.cartValidationMessage = '';
      this.priceChanges = [];
      this.isRestaurantValid = false;
      this.isMenuValid = false;
      this.isPriceValid = false;
      this.isInventoryValid = false;
      this.isCheckoutRequested = false;
    }
  }

  getTotalQuantity(): number {
    return this.cartservice.getTotalQuantity();
  }

  getTotalAmount(): number {
    return this.cartservice.getTotalAmount();
  }

  increaseQuantity(menuItemId: number): void {
    if (this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    const quantity = this.cartservice.getItemQuantity(menuItemId);

    if (quantity >= 20) {
      this.cartErrorMessage = 'Maximum quantity of 20 reached for this item.';
      return;
    }

    const result = this.cartservice.increaseQuantity(menuItemId);

    if (!result) {
      this.cartErrorMessage = 'Unable to increase item quantity. Please try again.';
      return;
    }

    this.loadCart();
    this.validateRestaurant();
  }

  decreaseQuantity(menuItemId: number): void {
    if (this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    const result = this.cartservice.decreaseQuantity(menuItemId);

    if (!result) {
      this.cartErrorMessage = 'Unable to decrease item quantity. Please try again.';
      return;
    }

    this.loadCart();
    this.validateRestaurant();
  }

  removeItem(menuItemId: number): void {
    if (this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    const result = this.cartservice.removeItem(menuItemId);

    if (!result) {
      this.cartErrorMessage = 'Unable to remove item. Please try again.';
      return;
    }

    this.loadCart();
    this.validateRestaurant();
  }

  openClearCartDialog(): void {
    if (this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    if (!this.cart) {
      return;
    }

    this.showClearCartDialog = true;
  }

  confirmClearCart(): void {
    if (this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    if (!this.showClearCartDialog) {
      return;
    }

    const result = this.cartservice.clearCart();

    this.showClearCartDialog = false;

    if (!result) {
      this.cartErrorMessage = 'Unable to clear cart. Please try again.';
      return;
    }

    this.loadCart();
  }

  cancelClearCart(): void {
    this.showClearCartDialog = false;
  }

  validateRestaurant(): void {
    if (!this.cart || this.isValidatingCart) {
      return;
    }

    this.isValidatingCart = true;
    this.isRestaurantValid = false;
    this.isMenuValid = false;
    this.isPriceValid = false;
    this.isInventoryValid = false;
    this.priceChanges = [];
    this.cartValidationMessage = '';

    this.cartvalidationservice
      .validateCart(this.cart)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.isValidatingCart = false;

          if (!this.cart) {
            this.isCheckoutRequested = false;
            this.cdr.detectChanges();
            return;
          }

          this.isRestaurantValid = result.isRestaurantValid;
          this.isMenuValid = result.isMenuValid;
          this.isPriceValid = result.isPriceValid;
          this.isInventoryValid = result.isInventoryValid;
          this.priceChanges = result.priceChanges;
          this.cartValidationMessage = result.message;

          const checkoutRequested = this.isCheckoutRequested;

          this.isCheckoutRequested = false;

          this.cdr.detectChanges();

          if (checkoutRequested && result.isValid && this.isCartValid()) {
            this.router.navigate(['/customer/checkout']);
          }
        },

        error: () => {
          this.isValidatingCart = false;
          this.isRestaurantValid = false;
          this.isMenuValid = false;
          this.isPriceValid = false;
          this.isInventoryValid = false;
          this.isCheckoutRequested = false;
          this.priceChanges = [];

          this.cartValidationMessage = 'Unable to validate your cart. Please try again.';

          this.cdr.detectChanges();
        },
      });
  }

  acceptPriceChanges(): void {
    if (
      !this.cart ||
      this.isValidatingCart ||
      !this.isRestaurantValid ||
      !this.isMenuValid ||
      this.priceChanges.length === 0
    ) {
      return;
    }

    this.cartErrorMessage = '';

    const result = this.cartservice.updateItemPrices(this.priceChanges);

    if (!result) {
      this.cartErrorMessage = 'Unable to update item prices. Please try again.';
      return;
    }

    this.priceChanges = [];
    this.cartValidationMessage = '';

    this.loadCart();
    this.validateRestaurant();
  }

  retryValidation(): void {
    if (!this.cart || this.isValidatingCart) {
      return;
    }

    this.cartErrorMessage = '';

    this.loadCart();
    this.validateRestaurant();
  }

  isCartValid(): boolean {
    return (
      this.cart !== null &&
      this.cart.items.length > 0 &&
      !this.isValidatingCart &&
      this.isRestaurantValid &&
      this.isMenuValid &&
      this.isPriceValid &&
      this.isInventoryValid &&
      this.priceChanges.length === 0 &&
      this.cartValidationMessage === ''
    );
  }

  proceedToCheckout(): void {
    if (!this.isCartValid() || this.isCheckoutRequested) {
      return;
    }

    this.cartErrorMessage = '';

    this.loadCart();

    if (!this.cart) {
      return;
    }

    this.isCheckoutRequested = true;

    this.validateRestaurant();
  }
}
