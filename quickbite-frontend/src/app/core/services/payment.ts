import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type PaymentMethod = 'RAZORPAY' | 'COD';

export type PaymentStatus = 'CREATED' | 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED';

export interface CreatePaymentRequest {
  orderId: number;
  paymentMethod: PaymentMethod;
}

export interface CreatePaymentResponse {
  paymentId: number;
  orderId: number;
  amount: number;
  currency: string;
  paymentMethod: PaymentMethod;
  razorpayOrderId: string;
  razorpayKeyId: string;
  status: PaymentStatus;
}

export interface VerifyPaymentRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface PaymentResponse {
  id: number;
  orderId: number;
  userId: number;
  amount: number;
  currency: string;
  paymentMethod: PaymentMethod;
  razorpayOrderId: string | null;
  razorpayKeyId: string | null;
  razorpayPaymentId: string | null;
  status: PaymentStatus;
  createdAt: string;
  updatedAt: string;
  retryAllowed: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class Payment {
  private http = inject(HttpClient);

  private baseUrl = '/api/payments';

  createPayment(request: CreatePaymentRequest): Observable<CreatePaymentResponse> {
    return this.http.post<CreatePaymentResponse>(this.baseUrl, request);
  }

  verifyPayment(request: VerifyPaymentRequest): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(`${this.baseUrl}/verify`, request);
  }

  reconcilePayment(paymentId: number): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(`${this.baseUrl}/${paymentId}/reconcile`, {});
  }

  getPaymentById(paymentId: number): Observable<PaymentResponse> {
    return this.http.get<PaymentResponse>(`${this.baseUrl}/${paymentId}`);
  }

  getPaymentsByOrderId(orderId: number): Observable<PaymentResponse[]> {
    return this.http.get<PaymentResponse[]>(`${this.baseUrl}/order/${orderId}`);
  }
}
