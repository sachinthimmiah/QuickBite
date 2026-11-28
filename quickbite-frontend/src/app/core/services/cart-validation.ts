import { Injectable, inject } from '@angular/core';
import { CartResponse } from './cart';
import { Restaurant } from './restaurant';
import { MenuItem, MenuItemResponse } from './menu-item';
import { Inventory } from './inventory';
import { Observable, of, switchMap, map, catchError } from 'rxjs';

export interface CartPriceChange {
  menuItemId: number;
  name: string;
  oldPrice: number;
  newPrice: number;
}

export interface CartValidationResult {
  isRestaurantValid: boolean;
  isMenuValid: boolean;
  isPriceValid: boolean;
  isInventoryValid: boolean;
  isValid: boolean;
  message: string;
  priceChanges: CartPriceChange[];
}

@Injectable({
  providedIn: 'root',
})
export class CartValidation {
  private restaurantservice = inject(Restaurant);

  private menuitemservice = inject(MenuItem);

  private inventoryservice = inject(Inventory);

  validateCart(cart: CartResponse | null): Observable<CartValidationResult> {
    const result: CartValidationResult = {
      isRestaurantValid: false,
      isMenuValid: false,
      isPriceValid: false,
      isInventoryValid: false,
      isValid: false,
      message: '',
      priceChanges: [],
    };

    if (!cart || cart.items.length === 0) {
      result.message = 'Your cart is empty.';
      return of(result);
    }

    return this.validateRestaurant(cart, result);
  }

  private validateRestaurant(
    cart: CartResponse,
    result: CartValidationResult,
  ): Observable<CartValidationResult> {
    return this.restaurantservice.getRestaurantById(cart.restaurantId).pipe(
      switchMap((restaurant) => {
        if (!restaurant.available) {
          result.message = 'This restaurant is currently unavailable.';
          return of(result);
        }

        result.isRestaurantValid = true;

        return this.validateMenuItems(cart, result);
      }),

      catchError((error) => {
        if (error.status === 404) {
          result.message = 'This restaurant no longer exists.';
        } else {
          result.message = 'Unable to verify restaurant availability. Please try again.';
        }

        return of(result);
      }),
    );
  }

  private validateMenuItems(
    cart: CartResponse,
    result: CartValidationResult,
  ): Observable<CartValidationResult> {
    return this.menuitemservice.getAvailableMenuItems(cart.restaurantId).pipe(
      switchMap((menuItems) => {
        const unavailableItems = cart.items.filter(
          (cartItem) =>
            !menuItems.some(
              (menuItem) =>
                menuItem.id === cartItem.menuItemId &&
                menuItem.available &&
                menuItem.restaurantId === cart.restaurantId,
            ),
        );

        if (unavailableItems.length > 0) {
          const itemNames = unavailableItems.map((item) => item.name).join(', ');

          result.message = `The following items are currently unavailable: ${itemNames}`;

          return of(result);
        }

        result.isMenuValid = true;

        return this.validatePrices(cart, menuItems, result);
      }),

      catchError(() => {
        result.message = 'Unable to verify menu item availability. Please try again.';

        return of(result);
      }),
    );
  }

  private validatePrices(
    cart: CartResponse,
    menuItems: MenuItemResponse[],
    result: CartValidationResult,
  ): Observable<CartValidationResult> {
    for (const cartItem of cart.items) {
      const menuItem = menuItems.find((item) => item.id === cartItem.menuItemId);

      if (!menuItem || !Number.isFinite(menuItem.price) || menuItem.price <= 0) {
        result.priceChanges = [];
        result.message = 'Unable to verify item prices.';

        return of(result);
      }

      if (cartItem.price !== menuItem.price) {
        result.priceChanges.push({
          menuItemId: cartItem.menuItemId,
          name: cartItem.name,
          oldPrice: cartItem.price,
          newPrice: menuItem.price,
        });
      }
    }

    if (result.priceChanges.length > 0) {
      result.message = 'Some item prices have changed. Please review the updated prices.';

      return of(result);
    }

    result.isPriceValid = true;

    return this.validateInventory(cart, result);
  }

  private validateInventory(
    cart: CartResponse,
    result: CartValidationResult,
  ): Observable<CartValidationResult> {
    return this.inventoryservice.getInventoryByRestaurantId(cart.restaurantId).pipe(
      map((inventoryItems) => {
        const stockErrors: string[] = [];

        for (const cartItem of cart.items) {
          const inventory = inventoryItems.find(
            (item) =>
              item.menuItemId === cartItem.menuItemId && item.restaurantId === cart.restaurantId,
          );

          if (
            !inventory ||
            !Number.isSafeInteger(inventory.availableQuantity) ||
            inventory.availableQuantity < 0
          ) {
            stockErrors.push(`${cartItem.name}: Stock information unavailable.`);

            continue;
          }

          if (inventory.availableQuantity < cartItem.quantity) {
            stockErrors.push(`${cartItem.name}: Only ${inventory.availableQuantity} available.`);
          }
        }

        if (stockErrors.length > 0) {
          result.message = stockErrors.join(' ');

          return result;
        }

        result.isInventoryValid = true;
        result.isValid = true;
        result.message = '';

        return result;
      }),

      catchError(() => {
        result.message = 'Unable to verify inventory stock. Please try again.';

        return of(result);
      }),
    );
  }
}
