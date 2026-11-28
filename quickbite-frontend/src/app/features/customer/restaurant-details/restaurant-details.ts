import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Restaurant, RestaurantResponse } from '../../../core/services/restaurant';
import { MenuItem, MenuItemResponse } from '../../../core/services/menu-item';
import { Cart } from '../../../core/services/cart';
@Component({
  selector: 'app-restaurant-details',
  imports: [RouterLink],
  templateUrl: './restaurant-details.html',
  styleUrl: './restaurant-details.css',
})
export class RestaurantDetails implements OnInit {
  private route = inject(ActivatedRoute);

  private restaurantservice = inject(Restaurant);

  private menuitemservice = inject(MenuItem);

  private cartservice = inject(Cart);

  private cdr = inject(ChangeDetectorRef);

  restaurantId: number = 0;
  errorMessage: string = '';

  canRetry: boolean = false;

  restaurant: RestaurantResponse | null = null;

  isloading: boolean = false;

  restaurantImageUrl: string = '';

  menuItems: MenuItemResponse[] = [];
  isMenuLoading: boolean = false;
  menuErrorMessage: string = '';

  selectedFoodType: string = 'ALL';

  canRetryMenu: boolean = false;

  cartSuccessMessage: string = '';

  cartErrorMessage: string = '';

  showReplaceCartDialog: boolean = false;

  pendingCartItem: MenuItemResponse | null = null;

  existingCartRestaurantName: string = '';

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');

    this.restaurantId = Number(id);

    if (!Number.isSafeInteger(this.restaurantId) || this.restaurantId <= 0) {
      this.errorMessage = 'Invalid restaurant ID.';
      return;
    }

    this.loadRestaurant();
  }

  loadRestaurant(): void {
    if (this.isloading) {
      return;
    }

    this.isloading = true;
    this.errorMessage = '';
    this.canRetry = false;

    this.restaurantservice.getRestaurantById(this.restaurantId).subscribe({
      next: (response) => {
        this.restaurant = response;
        this.isloading = false;

        console.log('Restaurant details:', response);

        this.loadRestaurantImage();
        this.loadMenuItems();

        this.cdr.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.isloading = false;

        this.canRetry = error.status !== 404 && error.status !== 401 && error.status !== 403;
        this.restaurant = null;
        this.restaurantImageUrl = '';

        if (error.status === 404) {
          this.errorMessage = 'Restaurant not found.';
        } else if (error.status === 429) {
          this.errorMessage = 'Too many requests. Please try again later.';
        } else if (error.status === 503) {
          this.errorMessage = 'Restaurant service is temporarily unavailable.';
        } else if (error.status === 0) {
          this.errorMessage = 'Unable to connect to the server. Please check your connection.';
        } else {
          this.errorMessage = 'Unable to load restaurant details. Please try again.';
        }

        console.error('Restaurant API failed:', error);

        this.cdr.markForCheck();
      },
    });
  }

  handleMenuImageError(item: MenuItemResponse): void {
    item.imageUrl = null;
    this.cdr.markForCheck();
  }

  loadMenuItems(): void {
    if (this.isMenuLoading || !this.restaurant?.available) {
      return;
    }

    this.isMenuLoading = true;
    this.menuErrorMessage = '';
    this.menuItems = [];
    this.canRetryMenu = false;

    const request =
      this.selectedFoodType === 'ALL'
        ? this.menuitemservice.getAvailableMenuItems(this.restaurantId)
        : this.menuitemservice.getMenuItemsByFoodType(this.restaurantId, this.selectedFoodType);

    request.subscribe({
      next: (response) => {
        this.menuItems = response;
        this.isMenuLoading = false;

        console.log('Available menu items:', response);

        this.cdr.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.isMenuLoading = false;
        this.menuItems = [];

        this.canRetryMenu = error.status === 0 || error.status === 429 || error.status >= 500;

        if (error.status === 429) {
          this.menuErrorMessage = 'Too many requests. Please try again later.';
        } else if (error.status === 503) {
          this.menuErrorMessage = 'Menu service is temporarily unavailable.';
        } else if (error.status === 0) {
          this.menuErrorMessage = 'Unable to connect to the server. Please check your connection.';
        } else if (error.status === 404) {
          this.menuErrorMessage = 'Restaurant menu not found.';
        } else {
          this.menuErrorMessage = 'Unable to load menu items. Please try again.';
        }

        console.error('Menu items API failed:', error);

        this.cdr.markForCheck();
      },
    });
  }

  filterMenuItems(foodType: string): void {
    if (this.isMenuLoading || this.selectedFoodType === foodType) {
      return;
    }

    this.selectedFoodType = foodType;
    this.loadMenuItems();
  }

  handleImageError(): void {
    this.restaurantImageUrl = '';
    this.cdr.markForCheck();
  }

  loadRestaurantImage(): void {
    this.restaurantImageUrl = '';

    if (!this.restaurant?.imageObjectPath) {
      return;
    }

    this.restaurantservice.getRestaurantImageUrl(this.restaurantId).subscribe({
      next: (imageUrl) => {
        this.restaurantImageUrl = imageUrl || '';
        this.cdr.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        console.error('Failed to load restaurant image:', error.status);
        this.cdr.markForCheck();
      },
    });
  }

  addToCart(item: MenuItemResponse): void {
    this.cartSuccessMessage = '';
    this.cartErrorMessage = '';

    if (
      !this.restaurant?.available ||
      !item.available ||
      item.restaurantId !== this.restaurant.id
    ) {
      this.cartErrorMessage = 'This item is currently unavailable.';
      return;
    }

    const result = this.cartservice.addToCart(item, this.restaurant.name);

    switch (result) {
      case 'SUCCESS':
        this.cartSuccessMessage = `${item.name} added to cart.`;
        break;

      case 'DIFFERENT_RESTAURANT': {
        const existingCart = this.cartservice.getCart();

        if (!existingCart) {
          this.cartErrorMessage = 'Unable to retrieve existing cart. Please try again.';
          break;
        }

        this.pendingCartItem = item;
        this.existingCartRestaurantName = existingCart.restaurantName;
        this.showReplaceCartDialog = true;
        break;
      }

      case 'INVALID_ITEM':
        this.cartErrorMessage = 'This item cannot be added to the cart.';
        break;

      case 'MAX_QUANTITY_REACHED':
        this.cartErrorMessage = 'Maximum quantity of 20 reached for this item.';
        break;

      case 'FAILED':
        this.cartErrorMessage = 'Unable to add item to cart. Please try again.';
        break;
    }
  }

  confirmReplaceCart(): void {
    this.cartSuccessMessage = '';
    this.cartErrorMessage = '';

    if (!this.showReplaceCartDialog || !this.pendingCartItem) {
      return;
    }

    const item = this.pendingCartItem;

    if (
      !this.restaurant?.available ||
      !item.available ||
      item.restaurantId !== this.restaurant.id
    ) {
      this.cartErrorMessage = 'This item is currently unavailable.';
    } else {
      const result = this.cartservice.replaceCart(item, this.restaurant.name);

      switch (result) {
        case 'SUCCESS':
          this.cartSuccessMessage = `${item.name} added to cart.`;
          break;

        case 'INVALID_ITEM':
          this.cartErrorMessage = 'This item cannot be added to the cart.';
          break;

        default:
          this.cartErrorMessage = 'Unable to replace cart. Please try again.';
          break;
      }
    }

    this.showReplaceCartDialog = false;
    this.pendingCartItem = null;
    this.existingCartRestaurantName = '';
  }

  cancelReplaceCart(): void {
    this.showReplaceCartDialog = false;
    this.pendingCartItem = null;
    this.existingCartRestaurantName = '';
  }

  getItemQuantity(menuItemId: number): number {
    return this.cartservice.getItemQuantity(menuItemId);
  }

  increaseQuantity(item: MenuItemResponse): void {
    this.addToCart(item);
  }

  decreaseQuantity(item: MenuItemResponse): void {
    this.cartSuccessMessage = '';
    this.cartErrorMessage = '';

    const result = this.cartservice.decreaseQuantity(item.id);

    if (!result) {
      this.cartErrorMessage = 'Unable to decrease item quantity. Please try again.';
    }
  }

  getTotalQuantity(): number {
    return this.cartservice.getTotalQuantity();
  }

  getTotalAmount(): number {
    return this.cartservice.getTotalAmount();
  }
}
