import { Injectable, inject } from '@angular/core';
import { Auth } from './auth';
import { MenuItemResponse } from './menu-item';
export interface CartItem {
  menuItemId: number;
  name: string;
  price: number;
  quantity: number;
  foodType: string | null;
}

export interface CartResponse {
  restaurantId: number;
  restaurantName: string;
  items: CartItem[];
}

 export type AddCartResult =
   'SUCCESS' | 'DIFFERENT_RESTAURANT' | 'INVALID_ITEM' | 'MAX_QUANTITY_REACHED' | 'FAILED';

@Injectable({
  providedIn: 'root',
})
export class Cart {
  private authservice = inject(Auth);

  private readonly maxQuantity: number = 20;

  private getCartKey(): string | null {
    try {
      if (this.authservice.isTokenexpired() || this.authservice.getRole() !== 'USER') {
        return null;
      }

      const user = this.authservice.getSavedUser();

      if (!user || !Number.isSafeInteger(user.id) || user.id <= 0) {
        return null;
      }

      return `quickbite_cart_${user.id}`;
    } catch {
      return null;
    }
  }

  getCart(): CartResponse | null {
    const key = this.getCartKey();

    if (!key) {
      return null;
    }

    try {
      const storedCart = localStorage.getItem(key);

      if (storedCart === null) {
        return null;
      }

      let cart: unknown;

      try {
        cart = JSON.parse(storedCart);
      } catch {
        localStorage.removeItem(key);
        return null;
      }

      if (!this.isValidCart(cart)) {
        localStorage.removeItem(key);
        return null;
      }

      return cart as CartResponse;
    } catch {
      return null;
    }
  }
  private saveCart(cart: CartResponse): boolean {
    const key = this.getCartKey();

    if (!key || !this.isValidCart(cart)) {
      return false;
    }

    try {
      localStorage.setItem(key, JSON.stringify(cart));

      return true;
    } catch {
      return false;
    }
  }

  clearCart(): boolean {
    const key = this.getCartKey();

    if (!key) {
      return false;
    }

    try {
      localStorage.removeItem(key);

      return true;
    } catch {
      return false;
    }
  }

  addToCart(item: MenuItemResponse, restaurantName: string): AddCartResult {
    if (!this.getCartKey()) {
      return 'FAILED';
    }

    if (
      !item.available ||
      !Number.isSafeInteger(item.id) ||
      item.id <= 0 ||
      !Number.isSafeInteger(item.restaurantId) ||
      item.restaurantId <= 0 ||
      !Number.isFinite(item.price) ||
      item.price <= 0
    ) {
      return 'INVALID_ITEM';
    }

    let cart = this.getCart();

    if (cart && cart.restaurantId !== item.restaurantId) {
      return 'DIFFERENT_RESTAURANT';
    }

    if (!cart) {
      cart = {
        restaurantId: item.restaurantId,
        restaurantName: restaurantName,
        items: [],
      };
    }

    const existingItem = cart.items.find((cartItem) => cartItem.menuItemId === item.id);

    if (existingItem) {
      if (existingItem.quantity >= this.maxQuantity) {
        return 'MAX_QUANTITY_REACHED';
      }

      existingItem.quantity++;
    } else {
      cart.items.push({
        menuItemId: item.id,
        name: item.name,
        price: item.price,
        quantity: 1,
        foodType: item.foodType,
      });
    }

    return this.saveCart(cart) ? 'SUCCESS' : 'FAILED';
  }

  replaceCart(item: MenuItemResponse, restaurantName: string): AddCartResult {
    if (!this.getCartKey()) {
      return 'FAILED';
    }

    if (
      !item.available ||
      !Number.isSafeInteger(item.id) ||
      item.id <= 0 ||
      !Number.isSafeInteger(item.restaurantId) ||
      item.restaurantId <= 0 ||
      !Number.isFinite(item.price) ||
      item.price <= 0
    ) {
      return 'INVALID_ITEM';
    }

    const cart: CartResponse = {
      restaurantId: item.restaurantId,
      restaurantName: restaurantName,
      items: [
        {
          menuItemId: item.id,
          name: item.name,
          price: item.price,
          quantity: 1,
          foodType: item.foodType,
        },
      ],
    };

    return this.saveCart(cart) ? 'SUCCESS' : 'FAILED';
  }

  updateItemPrices(
    priceChanges: { menuItemId: number; oldPrice: number; newPrice: number }[],
  ): boolean {
    const cart = this.getCart();

    if (!cart || priceChanges.length === 0) {
      return false;
    }

    for (const change of priceChanges) {
      const item = cart.items.find((cartItem) => cartItem.menuItemId === change.menuItemId);

      if (
        !item ||
        item.price !== change.oldPrice ||
        !Number.isFinite(change.newPrice) ||
        change.newPrice <= 0
      ) {
        return false;
      }

      item.price = change.newPrice;
    }

    return this.saveCart(cart);
  }

  getTotalQuantity(): number {
    const cart = this.getCart();

    if (!cart) {
      return 0;
    }

    return cart.items.reduce((total, item) => total + item.quantity, 0);
  }

  getTotalAmount(): number {
    const cart = this.getCart();

    if (!cart) {
      return 0;
    }

    const total = cart.items.reduce((total, item) => total + item.price * item.quantity, 0);

    return Math.round(total * 100) / 100;
  }

  getItemQuantity(menuItemId: number): number {
    const cart = this.getCart();

    if (!cart) {
      return 0;
    }

    const item = cart.items.find((cartItem) => cartItem.menuItemId === menuItemId);

    return item ? item.quantity : 0;
  }

  increaseQuantity(menuItemId: number): boolean {
    const cart = this.getCart();

    if (!cart) {
      return false;
    }

    const item = cart.items.find((cartItem) => cartItem.menuItemId === menuItemId);

    if (!item || item.quantity >= this.maxQuantity) {
      return false;
    }

    item.quantity++;

    return this.saveCart(cart);
  }

  clearCartIfUnchanged(expectedCart: CartResponse): boolean {
    const key = this.getCartKey();

    if (!key || !this.isValidCart(expectedCart)) {
      return false;
    }

    try {
      const storedCart = localStorage.getItem(key);

      if (storedCart === null) {
        return true;
      }

      const currentCart: unknown = JSON.parse(storedCart);

      if (!this.isValidCart(currentCart)) {
        return false;
      }

      if (JSON.stringify(currentCart) !== JSON.stringify(expectedCart)) {
        return false;
      }

      localStorage.removeItem(key);

      return true;
    } catch {
      return false;
    }
  }

  decreaseQuantity(menuItemId: number): boolean {
    const cart = this.getCart();

    if (!cart) {
      return false;
    }

    const item = cart.items.find((cartItem) => cartItem.menuItemId === menuItemId);

    if (!item) {
      return false;
    }

    item.quantity--;

    if (item.quantity <= 0) {
      cart.items = cart.items.filter((cartItem) => cartItem.menuItemId !== menuItemId);
    }

    if (cart.items.length === 0) {
      return this.clearCart();
    }

    return this.saveCart(cart);
  }

  removeItem(menuItemId: number): boolean {
    const cart = this.getCart();

    if (!cart) {
      return false;
    }

    const item = cart.items.find((cartItem) => cartItem.menuItemId === menuItemId);

    if (!item) {
      return false;
    }

    cart.items = cart.items.filter((cartItem) => cartItem.menuItemId !== menuItemId);

    if (cart.items.length === 0) {
      return this.clearCart();
    }

    return this.saveCart(cart);
  }

  private isValidCartItem(item: any): boolean {
    return (
      item !== null &&
      typeof item === 'object' &&
      Number.isSafeInteger(item.menuItemId) &&
      item.menuItemId > 0 &&
      typeof item.name === 'string' &&
      item.name.trim().length > 0 &&
      typeof item.price === 'number' &&
      Number.isFinite(item.price) &&
      item.price > 0 &&
      Number.isSafeInteger(item.quantity) &&
      item.quantity > 0 &&
      item.quantity <= this.maxQuantity &&
      (item.foodType === null || typeof item.foodType === 'string')
    );
  }

  private isValidCart(cart: any): boolean {
    return (
      cart !== null &&
      typeof cart === 'object' &&
      Number.isSafeInteger(cart.restaurantId) &&
      cart.restaurantId > 0 &&
      typeof cart.restaurantName === 'string' &&
      cart.restaurantName.trim().length > 0 &&
      Array.isArray(cart.items) &&
      cart.items.length > 0 &&
      cart.items.every((item: any) => this.isValidCartItem(item)) &&
      new Set(cart.items.map((item: CartItem) => item.menuItemId)).size === cart.items.length
    );
  }
}
