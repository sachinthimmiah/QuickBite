import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Auth } from '../../../core/services/auth';
import { Restaurant, RestaurantResponse } from '../../../core/services/restaurant';
import { Cart } from '../../../core/services/cart';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit {
  private authservice = inject(Auth);

  private router = inject(Router);

  restaurantImages: Record<number, string> = {};

  private restaurantservice = inject(Restaurant);

  private cartservice = inject(Cart);

  private cdr = inject(ChangeDetectorRef);

  user = this.authservice.getSavedUser();

  restaurants: RestaurantResponse[] = [];

  isloading: boolean = false;

  errorMessage: string = '';

  searchName: string = '';

  selectedFoodType: string = 'ALL';

  categories: string[] = [];

  selectedCategory: string = 'ALL';

  appliedSearchName: string = '';

  currentPage: number = 0;
  pageSize: number = 8;
  totalPages: number = 0;
  totalElements: number = 0;

  ngOnInit(): void {
    console.log('Customer Dashboard initialized');

    this.loadRestaurants();

    this.loadCategories();
  }

  loadRestaurants(): void {
    this.isloading = true;
    this.errorMessage = '';

    this.restaurantservice
      .browseRestaurants(
        this.currentPage,
        this.pageSize,
        this.appliedSearchName,
        this.selectedFoodType,
        this.selectedCategory,
      )
      .subscribe({
        next: (response) => {
          this.restaurants = response.content;
          this.currentPage = response.page.number;
          this.pageSize = response.page.size;
          this.totalPages = response.page.totalPages;
          this.totalElements = response.page.totalElements;

          this.isloading = false;
          this.loadRestaurantImages();
          this.cdr.markForCheck();
        },

        error: (error: HttpErrorResponse) => {
          console.error('Restaurant API failed:', error);
          this.isloading = false;
          this.errorMessage = 'Unable to load restaurants. Please try again.';
          this.cdr.markForCheck();
        },
      });
  }

  loadCategories(): void {
    this.restaurantservice.getAvailableRestaurants().subscribe({
      next: (response) => {
        this.categories = [
          ...new Set(
            response
              .map((restaurant) => restaurant.category?.trim())
              .filter((category): category is string => !!category),
          ),
        ].sort();

        this.cdr.markForCheck();
      },

      error: (error: HttpErrorResponse) => {
        console.error('Unable to load categories:', error);
      },
    });
  }

  openRestaurant(id: number): void {
    this.router.navigate(['/customer/restaurant', id]);
  }

  openCart(): void {
    this.router.navigate(['/customer/cart']);
  }

  openOrders(): void {
    this.router.navigate(['/customer/orders']);
  }

  openProfile(): void {
    this.router.navigate(['/customer/profile']);
  }

  loadRestaurantImages(): void {
    this.restaurantImages = {};

    this.restaurants.forEach((restaurant) => {
      if (restaurant.imageObjectPath) {
        this.restaurantservice.getRestaurantImageUrl(restaurant.id).subscribe({
          next: (imageUrl) => {
            if (imageUrl) {
              this.restaurantImages[restaurant.id] = imageUrl;
            }

            this.cdr.markForCheck();
          },

          error: (error: HttpErrorResponse) => {
            console.error('Failed to load restaurant image', restaurant.id, error.status);
          },
        });
      }
    });
  }

  searchRestaurants(): void {
    if (this.isloading) {
      return;
    }

    this.appliedSearchName = this.searchName.trim();
    this.currentPage = 0;
    this.loadRestaurants();
  }

  previousPage(): void {
    if (this.isloading || this.currentPage <= 0) {
      return;
    }

    this.currentPage--;
    this.loadRestaurants();
  }

  nextPage(): void {
    if (this.isloading || this.currentPage >= this.totalPages - 1) {
      return;
    }

    this.currentPage++;
    this.loadRestaurants();
  }

  getTotalQuantity(): number {
    return this.cartservice.getTotalQuantity();
  }

  getTotalAmount(): number {
    return this.cartservice.getTotalAmount();
  }

  filterByCategory(category: string): void {
    if (this.isloading) {
      return;
    }

    this.selectedCategory = category;

    this.searchRestaurants();
  }

  filterByFoodType(foodType: string): void {
    if (this.isloading) {
      return;
    }

    this.selectedFoodType = foodType;

    this.searchRestaurants();
  }

  logout() {
    this.authservice.logout().subscribe({
      next: () => {
        this.authservice.clearsession();

        this.router.navigate(['/login']);
      },

      error: (error: HttpErrorResponse) => {
        console.log('logout failed', error.status);
      },
    });
  }
}
