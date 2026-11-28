import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RestaurantResponse } from './restaurant';
import { OrderResponse, OrderStatus } from './order';

export type FoodType = 'VEG' | 'NONVEG';

export interface RestaurantRequest {
  name: string;
  address: string;
  discription: string;
  available: boolean;
  foodType: FoodType | null;
  category: string;
}

export interface MenuItemRequest {
  name: string;
  price: number;
  available: boolean;
  foodType: FoodType | null;
}

export interface MenuItemResponse extends MenuItemRequest {
  id: number;
  restaurantId: number;
  imageUrl: string | null;
}

export interface InventoryResponse {
  id: number;
  restaurantId: number;
  menuItemId: number;
  availableQuantity: number;
  reservedQuantity: number;
  createdAt: string;
  updatedAt: string;
}

@Injectable({
  providedIn: 'root',
})
export class RestaurantOwnerApi {
  private http = inject(HttpClient);

  private base = '/api';

  getRestaurants() {
    return this.http.get<RestaurantResponse[]>(`${this.base}/restaurants`);
  }

  createRestaurant(request: RestaurantRequest) {
    return this.http.post<RestaurantResponse>(`${this.base}/restaurants/create`, request);
  }

  updateRestaurant(id: number, request: RestaurantRequest) {
    return this.http.put<RestaurantResponse>(`${this.base}/restaurants/${id}`, request);
  }

  deleteRestaurant(id: number) {
    return this.http.delete<void>(`${this.base}/restaurants/${id}`);
  }

  getRestaurantImage(id: number) {
    return this.http.get(`${this.base}/restaurants/${id}/image-url`, { responseType: 'text' });
  }

  uploadRestaurantImage(id: number, file: File) {
    const form = new FormData();
    form.append('file', file);

    return this.http.post<RestaurantResponse>(`${this.base}/restaurants/${id}/image`, form);
  }

  deleteRestaurantImage(id: number) {
    return this.http.delete<void>(`${this.base}/restaurants/${id}/image`);
  }

  getMenuItems(restaurantId: number) {
    return this.http.get<MenuItemResponse[]>(`${this.base}/menu-items/restaurant/${restaurantId}`);
  }

  createMenuItem(restaurantId: number, request: MenuItemRequest) {
    return this.http.post<MenuItemResponse>(
      `${this.base}/menu-items/restaurant/${restaurantId}`,
      request,
    );
  }

  updateMenuItem(id: number, request: MenuItemRequest) {
    return this.http.put<MenuItemResponse>(`${this.base}/menu-items/${id}`, request);
  }

  deleteMenuItem(id: number) {
    return this.http.delete<void>(`${this.base}/menu-items/${id}`);
  }

  uploadMenuImage(id: number, file: File) {
    const form = new FormData();
    form.append('file', file);

    return this.http.post<MenuItemResponse>(`${this.base}/menu-items/${id}/image`, form);
  }

  deleteMenuImage(id: number) {
    return this.http.delete<void>(`${this.base}/menu-items/${id}/image`);
  }

  getInventory(restaurantId: number) {
    return this.http.get<InventoryResponse[]>(`${this.base}/inventory/restaurant/${restaurantId}`);
  }

  createInventory(restaurantId: number, menuItemId: number, availableQuantity: number) {
    return this.http.post<InventoryResponse>(`${this.base}/inventory`, {
      restaurantId,
      menuItemId,
      availableQuantity,
    });
  }

  updateInventory(id: number, availableQuantity: number) {
    return this.http.put<InventoryResponse>(`${this.base}/inventory/${id}`, { availableQuantity });
  }

  addStock(id: number, quantity: number) {
    return this.http.put<InventoryResponse>(`${this.base}/inventory/${id}/add-stock`, { quantity });
  }

  getOrders(restaurantId: number) {
    return this.http.get<OrderResponse[]>(`${this.base}/orders/restaurant/${restaurantId}`);
  }

  updateOrderStatus(orderId: number, orderStatus: OrderStatus) {
    return this.http.put<OrderResponse>(`${this.base}/orders/${orderId}/status`, { orderStatus });
  }
}
