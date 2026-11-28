import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { RestaurantResponse } from './restaurant';
import { OrderResponse, OrderStatus } from './order';
import { PaymentResponse } from './payment';

export type UserRole = 'USER' | 'RESTAURANT_OWNER' | 'ADMIN';

export interface AdminUserResponse {
  id: number;
  name: string;
  email: string;
  role: UserRole;
}

export interface AdminRefundResponse {
  id: number;
  paymentId: number;
  orderId: number;
  refundRequestId: string;
  razorpayRefundId: string | null;
  amount: number;
  status: string;
  failureReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface DltEventResponse {
  id: number;
  orderId: number;
  eventType: string;
  eventPayload: string;
  status: string;
  failureReason: string | null;
  sourceTopic: string;
  sourcePartition: number;
  sourceOffset: number;
  receivedAt: string;
  replayStartedAt: string | null;
  replayedAt: string | null;
}

export interface AdminRestaurantRequest {
  name: string;
  address: string;
  discription: string | null;
  available: boolean;
  foodType: string | null;
  category: string | null;
}

export interface AdminMenuItem {
  id: number;
  restaurantId: number;
  name: string;
  price: number;
  available: boolean;
  foodType: string | null;
  imageUrl: string | null;
}

export interface AdminMenuRequest {
  name: string;
  price: number;
  available: boolean;
  foodType: string | null;
}

export interface AdminInventoryResponse {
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
export class AdminApi {
  private http = inject(HttpClient);

  private baseUrl = '/api';

  getAllUsers() {
    return this.http.get<AdminUserResponse[]>(`${this.baseUrl}/users/admin/all`);
  }

  updateUserRole(userId: number, role: UserRole) {
    const params = new HttpParams().set('role', role);

    return this.http.patch(`${this.baseUrl}/users/${userId}/role`, null, {
      params,
      responseType: 'text',
    });
  }

  getAllRestaurants() {
    return this.http.get<RestaurantResponse[]>(`${this.baseUrl}/restaurants`);
  }

  updateRestaurant(restaurantId: number, request: AdminRestaurantRequest) {
    return this.http.put<RestaurantResponse>(
      `${this.baseUrl}/restaurants/${restaurantId}`,
      request,
    );
  }

  getMenuItems(restaurantId: number) {
    return this.http.get<AdminMenuItem[]>(`${this.baseUrl}/menu-items/restaurant/${restaurantId}`);
  }

  createMenuItem(restaurantId: number, request: AdminMenuRequest) {
    return this.http.post<AdminMenuItem>(
      `${this.baseUrl}/menu-items/restaurant/${restaurantId}`,
      request,
    );
  }

  updateMenuItem(menuItemId: number, request: AdminMenuRequest) {
    return this.http.put<AdminMenuItem>(`${this.baseUrl}/menu-items/${menuItemId}`, request);
  }

  getInventory(restaurantId: number) {
    return this.http.get<AdminInventoryResponse[]>(
      `${this.baseUrl}/inventory/restaurant/${restaurantId}`,
    );
  }

  getAllOrders() {
    return this.http.get<OrderResponse[]>(`${this.baseUrl}/orders/admin/all`);
  }

  updateOrderStatus(orderId: number, orderStatus: OrderStatus) {
    return this.http.put(
      `${this.baseUrl}/orders/${orderId}/status`,
      { orderStatus },
      { responseType: 'text' },
    );
  }

  getAllPayments() {
    return this.http.get<PaymentResponse[]>(`${this.baseUrl}/payments/admin/all`);
  }

  getAllRefunds() {
    return this.http.get<AdminRefundResponse[]>(`${this.baseUrl}/payments/admin/refunds`);
  }

  getDltEvents() {
    return this.http.get<DltEventResponse[]>(`${this.baseUrl}/dlt/events`);
  }

  getStuckDltEvents() {
    return this.http.get<DltEventResponse[]>(`${this.baseUrl}/dlt/events/stuck`);
  }

  replayDltEvent(id: number) {
    return this.http.post(`${this.baseUrl}/dlt/${id}/replay`, {}, { responseType: 'text' });
  }

  markDltEventUnknown(id: number) {
    return this.http.post(`${this.baseUrl}/dlt/${id}/mark-unknown`, {}, { responseType: 'text' });
  }

  updateProfile(name: string) {
    return this.http.put<{
      id: number;
      name: string;
      email: string;
    }>(`${this.baseUrl}/users/update`, { name });
  }

  changePassword(currentPassword: string, newPassword: string) {
    return this.http.put(
      `${this.baseUrl}/users/pass`,
      { currentPassword, newPassword },
      { responseType: 'text' },
    );
  }
}