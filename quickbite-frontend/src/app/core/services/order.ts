import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMING'
  | 'CONFIRMED'
  | 'CANCELLING'
  | 'PREPARING'
  | 'READY'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED';

export interface OrderItemRequest {
  menuItemId: number;
  quantity: number;
}

export interface OrderRequest {
  userId: number;
  restaurantId: number;
  items: OrderItemRequest[];
}

export interface OrderItemResponse {
  menuItemId: number;
  itemName: string;
  quantity: number;
  price: number;
  subtotal: number;
}

export interface OrderResponse {
  orderId: number;
  userId: number;
  restaurantId: number;
  totalAmount: number;
  orderStatus: OrderStatus;
  createdAt: string;
  items: OrderItemResponse[];
}

export interface UpdateOrderStatusRequest {
  orderStatus: OrderStatus;
}

@Injectable({
  providedIn: 'root',
})
export class Order {
  private http = inject(HttpClient);

  private baseUrl = '/api/orders';

  placeOrder(request: OrderRequest): Observable<OrderResponse> {
    return this.http.post<OrderResponse>(this.baseUrl, request);
  }

  getOrdersByUserId(userId: number): Observable<OrderResponse[]> {
    return this.http.get<OrderResponse[]>(`${this.baseUrl}/user/${userId}`);
  }

  getOrderById(orderId: number): Observable<OrderResponse> {
    return this.http.get<OrderResponse>(`${this.baseUrl}/${orderId}`);
  }

  cancelOrder(orderId: number): Observable<OrderResponse> {
    return this.http.put<OrderResponse>(`${this.baseUrl}/${orderId}/cancel`, {});
  }

  updateOrderStatus(orderId: number, request: UpdateOrderStatusRequest): Observable<OrderResponse> {
    return this.http.put<OrderResponse>(`${this.baseUrl}/${orderId}/status`, request);
  }
}
