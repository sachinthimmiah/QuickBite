import { Component, inject, OnInit, ChangeDetectorRef, DestroyRef } from '@angular/core';
import { Router } from '@angular/router';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin, of, catchError, map, switchMap, from, mergeMap, toArray } from 'rxjs';

import { Auth } from '../../../core/services/auth';
import { Order, OrderResponse, OrderStatus } from '../../../core/services/order';
import { Restaurant, RestaurantResponse } from '../../../core/services/restaurant';
import { Payment, PaymentResponse } from '../../../core/services/payment';

interface OrderDetails {
  order: OrderResponse;
  payments: PaymentResponse[];
  paymentError: boolean;
}

interface ProgressStep {
  label: string;
  description: string;
  completed: boolean;
  current: boolean;
}

@Component({
  selector: 'app-order-history',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './order-history.html',
  styleUrl: './order-history.css',
})
export class OrderHistory implements OnInit {
  private authservice = inject(Auth);
  private orderservice = inject(Order);
  private restaurantservice = inject(Restaurant);
  private paymentservice = inject(Payment);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  orders: OrderResponse[] = [];

  restaurants: Record<number, RestaurantResponse> = {};

  restaurantImages: Record<number, string> = {};

  orderDetails: Record<number, OrderDetails> = {};

  isloading = false;

  isLoadingDetails = false;

  isCancelling = false;

  errorMessage = '';

  detailsErrorMessage = '';

  cancellationMessage = '';

  cancellationErrorMessage = '';

  selectedStatus: OrderStatus | 'ALL' = 'ALL';

  expandedOrderId: number | null = null;

  cancelConfirmationOrderId: number | null = null;

  private detailsRequestId = 0;

  readonly orderStatuses: (OrderStatus | 'ALL')[] = [
    'ALL',
    'PENDING',
    'CONFIRMING',
    'CONFIRMED',
    'PREPARING',
    'READY',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLING',
    'CANCELLED',
  ];

  ngOnInit(): void {
    this.loadOrders();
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

  private redirectToLogin(): void {
    this.orders = [];
    this.orderDetails = {};
    this.restaurants = {};
    this.restaurantImages = {};
    this.authservice.clearsession();
    this.router.navigate(['/login']);
  }

  private isValidOrder(order: OrderResponse, userId: number): boolean {
    return (
      !!order &&
      order.userId === userId &&
      Number.isSafeInteger(order.orderId) &&
      order.orderId > 0 &&
      Number.isSafeInteger(order.restaurantId) &&
      order.restaurantId > 0 &&
      Number.isFinite(order.totalAmount) &&
      order.totalAmount >= 0 &&
      this.orderStatuses.includes(order.orderStatus) &&
      Number.isFinite(Date.parse(order.createdAt)) &&
      Array.isArray(order.items) &&
      order.items.every(
        (item) =>
          !!item &&
          Number.isSafeInteger(item.menuItemId) &&
          item.menuItemId > 0 &&
          typeof item.itemName === 'string' &&
          item.itemName.trim().length > 0 &&
          Number.isSafeInteger(item.quantity) &&
          item.quantity > 0 &&
          Number.isFinite(item.price) &&
          item.price >= 0 &&
          Number.isFinite(item.subtotal) &&
          item.subtotal >= 0,
      )
    );
  }

  private isValidPayment(payment: PaymentResponse, order: OrderResponse): boolean {
    return (
      !!payment &&
      Number.isSafeInteger(payment.id) &&
      payment.id > 0 &&
      payment.orderId === order.orderId &&
      payment.userId === order.userId &&
      Number.isFinite(payment.amount) &&
      payment.amount === order.totalAmount &&
      payment.currency === 'INR' &&
      ['RAZORPAY', 'COD'].includes(payment.paymentMethod) &&
      ['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'].includes(payment.status)
    );
  }

  loadOrders(): void {
    if (this.isloading || this.isCancelling || this.isLoadingDetails) {
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    this.isloading = true;
    this.errorMessage = '';
    this.detailsErrorMessage = '';
    this.cancellationMessage = '';
    this.cancellationErrorMessage = '';
    this.expandedOrderId = null;
    this.cancelConfirmationOrderId = null;
    this.orders = [];
    this.orderDetails = {};
    this.restaurants = {};
    this.restaurantImages = {};

    this.orderservice
      .getOrdersByUserId(session.userId)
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
        next: (response) => {
          if (!this.isSessionValid(session.userId, session.token)) {
            this.redirectToLogin();
            return;
          }

          if (
            !Array.isArray(response) ||
            response.some((order) => !this.isValidOrder(order, session.userId)) ||
            new Set(response.map((order) => order.orderId)).size !== response.length
          ) {
            this.errorMessage = 'Invalid order information received.';
            return;
          }

          this.orders = [...response].sort(
            (first, second) =>
              Date.parse(second.createdAt) - Date.parse(first.createdAt) ||
              second.orderId - first.orderId,
          );

          this.loadRestaurants();

          this.cdr.markForCheck();
        },

        error: (error: HttpErrorResponse) => {
          this.errorMessage =
            error.status === 403
              ? 'You are not authorized to view these orders.'
              : 'Unable to load your orders. Please try again.';

          this.cdr.markForCheck();
        },
      });
  }

  loadRestaurants(): void {
    const session = this.getSession();

    if (!session) {
      return;
    }

    const restaurantIds = [...new Set(this.orders.map((order) => order.restaurantId))];

    from(restaurantIds)
      .pipe(
        mergeMap(
          (id) =>
            this.restaurantservice.getRestaurantById(id).pipe(
              switchMap((restaurant) => {
                if (!restaurant || restaurant.id !== id) {
                  return of(null);
                }

                if (!restaurant.imageObjectPath) {
                  return of({
                    restaurant,
                    imageUrl: '',
                  });
                }

                return this.restaurantservice.getRestaurantImageUrl(id).pipe(
                  catchError(() => of('')),
                  map((imageUrl) => ({
                    restaurant,
                    imageUrl,
                  })),
                );
              }),
              catchError(() => of(null)),
            ),
          3,
        ),
        toArray(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (results) => {
          if (!this.isSessionValid(session.userId, session.token)) {
            return;
          }

          for (const result of results) {
            if (!result) {
              continue;
            }

            const id = result.restaurant.id;

            this.restaurants[id] = result.restaurant;

            if (result.imageUrl) {
              this.restaurantImages[id] = result.imageUrl;
            }
          }

          this.cdr.markForCheck();
        },
      });
  }

  getRestaurantName(restaurantId: number): string {
    return this.restaurants[restaurantId]?.name || `Restaurant #${restaurantId}`;
  }

  handleImageError(restaurantId: number): void {
    delete this.restaurantImages[restaurantId];
  }

  get filteredOrders(): OrderResponse[] {
    if (this.selectedStatus === 'ALL') {
      return this.orders;
    }

    return this.orders.filter((order) => order.orderStatus === this.selectedStatus);
  }

  filterByStatus(status: OrderStatus | 'ALL'): void {
    if (this.isloading || this.isCancelling || this.isLoadingDetails) {
      return;
    }

    this.selectedStatus = status;
    this.expandedOrderId = null;
    this.cancelConfirmationOrderId = null;
  }

  toggleOrderDetails(orderId: number): void {
    if (this.isCancelling || this.isLoadingDetails) {
      return;
    }

    this.cancelConfirmationOrderId = null;
    this.cancellationMessage = '';
    this.cancellationErrorMessage = '';
    this.detailsErrorMessage = '';

    if (this.expandedOrderId === orderId) {
      this.expandedOrderId = null;
      return;
    }

    this.expandedOrderId = orderId;
    this.loadOrderDetails(orderId);
  }

  loadOrderDetails(orderId: number): void {
    if (this.isLoadingDetails || this.isCancelling) {
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    if (
      !this.orders.some((order) => order.orderId === orderId && order.userId === session.userId)
    ) {
      return;
    }

    const requestId = ++this.detailsRequestId;

    this.isLoadingDetails = true;
    this.detailsErrorMessage = '';

    delete this.orderDetails[orderId];

    this.orderservice
      .getOrderById(orderId)
      .pipe(
        switchMap((order) => {
          if (
            !this.isSessionValid(session.userId, session.token) ||
            !this.isValidOrder(order, session.userId) ||
            order.orderId !== orderId
          ) {
            throw new Error('Invalid order details');
          }

          return forkJoin({
            order: of(order),
            paymentResult: this.paymentservice.getPaymentsByOrderId(orderId).pipe(
              map((payments) => {
                if (
                  !Array.isArray(payments) ||
                  payments.some((payment) => !this.isValidPayment(payment, order))
                ) {
                  throw new Error('Invalid payment information');
                }

                return {
                  payments,
                  paymentError: false,
                };
              }),
              catchError(() =>
                of({
                  payments: [] as PaymentResponse[],
                  paymentError: true,
                }),
              ),
            ),
          });
        }),
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          if (requestId === this.detailsRequestId) {
            this.isLoadingDetails = false;
          }

          if (!this.destroyRef.destroyed) {
            this.cdr.markForCheck();
          }
        }),
      )
      .subscribe({
        next: ({ order, paymentResult }) => {
          if (requestId !== this.detailsRequestId || this.expandedOrderId !== orderId) {
            return;
          }

          if (!this.isSessionValid(session.userId, session.token)) {
            this.redirectToLogin();
            return;
          }

          this.orders = this.orders.map((existing) =>
            existing.orderId === orderId ? order : existing,
          );

          this.orderDetails[orderId] = {
            order,
            payments: paymentResult.payments,
            paymentError: paymentResult.paymentError,
          };

          this.cdr.markForCheck();
        },

        error: () => {
          this.detailsErrorMessage = 'Unable to retrieve the latest order details.';

          this.cdr.markForCheck();
        },
      });
  }

  getStatusLabel(status: string): string {
    if (status === 'ALL') {
      return 'All Orders';
    }

    return status
      .toLowerCase()
      .split('_')
      .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
      .join(' ');
  }

  getStatusClass(status: string): string {
    return 'status-' + status.toLowerCase().replace(/_/g, '-');
  }

  getTotalQuantity(order: OrderResponse): number {
    return order.items.reduce((total, item) => total + item.quantity, 0);
  }

  getCurrentPayment(orderId: number): PaymentResponse | null {
    const details = this.orderDetails[orderId];

    if (!details || details.paymentError) {
      return null;
    }

    const payments = details.payments;

    const blockingPayments = payments.filter((payment) =>
      ['CREATED', 'PENDING', 'SUCCESS', 'REFUNDED'].includes(payment.status),
    );

    if (blockingPayments.length > 1) {
      return null;
    }

    if (blockingPayments.length === 1) {
      return blockingPayments[0];
    }

    return [...payments].sort((first, second) => second.id - first.id)[0] || null;
  }

  getPaymentStatus(orderId: number): string {
    const details = this.orderDetails[orderId];

    if (!details || details.paymentError) {
      return 'Unavailable';
    }

    if (details.payments.length === 0) {
      return 'Not Initiated';
    }

    return this.getCurrentPayment(orderId)?.status || 'Review Required';
  }

  getRefundMessage(order: OrderResponse): string {
    if (order.orderStatus !== 'CANCELLED' && order.orderStatus !== 'CANCELLING') {
      return '';
    }

    const details = this.orderDetails[order.orderId];

    if (!details || details.paymentError) {
      return 'Refund information is currently unavailable.';
    }

    const payment = this.getCurrentPayment(order.orderId);

    if (!payment) {
      return details.payments.length === 0
        ? 'No payment record found.'
        : 'Payment records require review.';
    }

    if (payment.status === 'REFUNDED') {
      return 'Your payment has been marked as refunded.';
    }

    if (payment.status === 'SUCCESS') {
      return 'Payment was successful. Refund completion has not yet been confirmed.';
    }

    if (payment.status === 'CREATED' || payment.status === 'PENDING') {
      return 'Payment outcome is not confirmed. Refresh the order details.';
    }

    return 'Payment is marked as failed.';
  }

  getOrderProgress(order: OrderResponse): ProgressStep[] {
    if (order.orderStatus === 'CANCELLED' || order.orderStatus === 'CANCELLING') {
      return [];
    }

    const sequence: OrderStatus[] = [
      'PENDING',
      'CONFIRMING',
      'CONFIRMED',
      'PREPARING',
      'READY',
      'OUT_FOR_DELIVERY',
      'DELIVERED',
    ];

    const index = sequence.indexOf(order.orderStatus);

    const payment = this.getCurrentPayment(order.orderId);

    const paymentSuccessful = payment?.status === 'SUCCESS';

    return [
      {
        label: 'Order Placed',
        description: 'Your order has been received.',
        completed: true,
        current: false,
      },
      {
        label: 'Payment Successful',
        description: paymentSuccessful
          ? 'Your payment has been verified.'
          : 'Payment confirmation is required.',
        completed: paymentSuccessful,
        current: index === 0 && !paymentSuccessful,
      },
      {
        label: 'Order Confirmed',
        description: 'Your order is confirmed.',
        completed: index >= 2,
        current: index === 1 || index === 2,
      },
      {
        label: 'Preparing Food',
        description: 'The restaurant is preparing your food.',
        completed: index >= 3,
        current: index === 3,
      },
      {
        label: 'Order Ready',
        description: 'Your food is ready.',
        completed: index >= 4,
        current: index === 4,
      },
      {
        label: 'Out for Delivery',
        description: 'Your order is on its way.',
        completed: index >= 5,
        current: index === 5,
      },
      {
        label: 'Delivered',
        description: 'Your order has been delivered.',
        completed: index >= 6,
        current: index === 6,
      },
    ];
  }

  canCancelOrder(order: OrderResponse): boolean {
    return (
      ['PENDING', 'CONFIRMED'].includes(order.orderStatus) &&
      !!this.orderDetails[order.orderId] &&
      !this.isCancelling &&
      !this.isLoadingDetails &&
      !this.isloading
    );
  }

  requestCancellation(order: OrderResponse): void {
    if (!this.canCancelOrder(order)) {
      return;
    }

    this.cancelConfirmationOrderId = order.orderId;
    this.cancellationErrorMessage = '';
    this.cancellationMessage = '';
  }

  dismissCancellation(): void {
    if (!this.isCancelling) {
      this.cancelConfirmationOrderId = null;
    }
  }

  cancelOrder(orderId: number): void {
    if (this.isCancelling || this.isLoadingDetails || this.cancelConfirmationOrderId !== orderId) {
      return;
    }

    const session = this.getSession();

    if (!session) {
      this.redirectToLogin();
      return;
    }

    const existing = this.orders.find((order) => order.orderId === orderId);

    if (!existing || !this.canCancelOrder(existing)) {
      return;
    }

    this.isCancelling = true;
    this.cancellationErrorMessage = '';
    this.cancellationMessage = '';

    let cancellationRequested = false;

    this.orderservice
      .getOrderById(orderId)
      .pipe(
        switchMap((order) => {
          if (
            !this.isSessionValid(session.userId, session.token) ||
            !this.isValidOrder(order, session.userId) ||
            order.orderId !== orderId ||
            !['PENDING', 'CONFIRMED'].includes(order.orderStatus)
          ) {
            throw new Error('Order is no longer eligible');
          }

          cancellationRequested = true;

          return this.orderservice.cancelOrder(orderId);
        }),
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isCancelling = false;
          this.cancelConfirmationOrderId = null;

          if (!this.destroyRef.destroyed) {
            this.cdr.markForCheck();
          }
        }),
      )
      .subscribe({
        next: (order) => {
          if (!this.isSessionValid(session.userId, session.token)) {
            this.redirectToLogin();
            return;
          }

          if (!this.isValidOrder(order, session.userId) || order.orderId !== orderId) {
            delete this.orderDetails[orderId];

            this.cancellationErrorMessage =
              'Cancellation outcome is unknown. Refresh order details.';

            return;
          }

          this.orders = this.orders.map((previous) =>
            previous.orderId === orderId ? order : previous,
          );

          delete this.orderDetails[orderId];

          this.selectedStatus = 'ALL';

          if (order.orderStatus === 'CANCELLED') {
            this.cancellationMessage =
              'Order cancelled successfully. Refresh details to check payment and refund status.';
          } else if (order.orderStatus === 'CANCELLING') {
            this.cancellationMessage = 'Cancellation is being processed. Refresh order details.';
          } else {
            this.cancellationErrorMessage =
              'Cancellation has not been confirmed. Refresh order details.';
          }

          this.cdr.markForCheck();
        },

        error: (error: HttpErrorResponse) => {
          delete this.orderDetails[orderId];

          this.cancellationErrorMessage = cancellationRequested
            ? 'Cancellation outcome is not confirmed. Refresh details before trying again.'
            : error.status === 403
              ? 'You are not authorized to cancel this order.'
              : 'Unable to verify cancellation eligibility. Refresh order details.';

          this.cdr.markForCheck();
        },
      });
  }

  backToDashboard(): void {
    if (this.isCancelling) {
      return;
    }

    this.router.navigate(['/customer/dashboard']);
  }
}
