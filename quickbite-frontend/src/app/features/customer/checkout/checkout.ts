import { Component, inject, OnInit, OnDestroy, ChangeDetectorRef, DestroyRef } from '@angular/core';

import { Router } from '@angular/router';

import { Cart as CartService, CartResponse } from '../../../core/services/cart';

import { CartValidation } from '../../../core/services/cart-validation';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { Auth, UserResponse } from '../../../core/services/auth';

import { Order as OrderService, OrderRequest, OrderResponse } from '../../../core/services/order';

import {
  RazorpayOptions,
  RazorpayInstance,
  RazorpaySuccessResponse,
  RazorpayFailureResponse,
} from '../../../core/models/razorpay';

import {
  Payment as PaymentService,
  CreatePaymentRequest,
  CreatePaymentResponse,
  PaymentResponse,
  VerifyPaymentRequest,
} from '../../../core/services/payment';

import { PendingOrder } from '../../../core/services/pending-order';

import { finalize, switchMap, EMPTY, of } from 'rxjs';

@Component({
  selector: 'app-checkout',
  imports: [],
  templateUrl: './checkout.html',
  styleUrl: './checkout.css',
})
export class Checkout implements OnInit, OnDestroy {
  private cartservice = inject(CartService);

  private router = inject(Router);

  private cartvalidationservice = inject(CartValidation);

  private cdr = inject(ChangeDetectorRef);

  private destroyRef = inject(DestroyRef);

  private authservice = inject(Auth);

  private orderservice = inject(OrderService);

  private paymentservice = inject(PaymentService);

  private pendingorderservice = inject(PendingOrder);

  user: UserResponse | null = null;

  cart: CartResponse | null = null;

  isValidatingCart: boolean = false;

  isCartValid: boolean = false;

  cartValidationMessage: string = '';

  readonly paymentMethod: 'RAZORPAY' = 'RAZORPAY';

  isPlacingOrder: boolean = false;

  orderErrorMessage: string = '';

  createdOrder: OrderResponse | null = null;

  isOrderOutcomeUnknown: boolean = false;

  isCreatingPayment: boolean = false;

  paymentErrorMessage: string = '';

  createdPayment: CreatePaymentResponse | null = null;

  isPaymentOutcomeUnknown: boolean = false;

  isRecoveringOrder: boolean = false;

  orderRecoveryErrorMessage: string = '';

  isCheckingPayments: boolean = false;

  isPaymentChecked: boolean = false;

  existingPayments: PaymentResponse[] = [];

  private isDestroyed = false;
  private razorpayAttempt = 0;

  private razorpayInstance: RazorpayInstance | null = null;

  isOpeningRazorpay: boolean = false;

  isRazorpayOpen: boolean = false;

  isVerifyingPayment: boolean = false;

  razorpayErrorMessage: string = '';

  verifiedPayment: PaymentResponse | null = null;

  isReconcilingPayment = false;
  isConfirmingOrder = false;
  isCheckoutCompleted = false;
  orderConfirmationMessage = '';
  cartCleanupMessage = '';

  ngOnInit(): void {
    this.loadCustomer();
    this.recoverPendingOrder();
  }

  ngOnDestroy(): void {
    this.isDestroyed = true;
    this.razorpayAttempt++;
    const instance = this.razorpayInstance;
    this.razorpayInstance = null;
    this.isRazorpayOpen = false;
    this.isOpeningRazorpay = false;
    try {
      instance?.close();
    } catch {
      this.razorpayInstance = null;
    }
  }

  loadCart(): void {
    this.cart = this.cartservice.getCart();

    if (!this.cart || this.cart.items.length === 0) {
      this.router.navigate(['/customer/cart']);
      return;
    }

    this.validateCart();
  }

  loadCustomer(): void {
    try {
      this.user = this.authservice.getSavedUser();
    } catch {
      this.user = null;
    }
  }

  private isSessionValid(userId: number, token: string | null): boolean {
    this.loadCustomer();

    return (
      this.isCustomerValid() &&
      this.user?.id === userId &&
      !!token &&
      this.authservice.getToken() === token &&
      !this.authservice.isTokenexpired() &&
      this.authservice.getRole() === 'USER'
    );
  }

  recoverPendingOrder(): void {
    if (
      this.isReconcilingPayment ||
      this.isConfirmingOrder ||
      this.isCheckoutCompleted ||
      this.isRecoveringOrder ||
      this.isPlacingOrder ||
      this.isCreatingPayment ||
      this.isCheckingPayments ||
      this.isOpeningRazorpay ||
      this.isRazorpayOpen ||
      this.isVerifyingPayment
    ) {
      return;
    }

    this.orderRecoveryErrorMessage = '';
    this.isPaymentChecked = false;

    try {
      const pendingOrder = this.pendingorderservice.getPendingOrder();

      if (!pendingOrder) {
        if (this.createdOrder || this.isOrderOutcomeUnknown) {
          this.orderRecoveryErrorMessage =
            'The previous order must be reconciled before continuing.';

          return;
        }

        this.loadCart();
        return;
      }

      this.isOrderOutcomeUnknown = true;

      if (pendingOrder.status === 'SUBMITTING' || pendingOrder.orderId === null) {
        this.orderRecoveryErrorMessage =
          'A previous order submission could not be confirmed. Please verify your existing orders before placing another order.';

        return;
      }

      this.loadCustomer();

      if (!this.user || !this.isCustomerValid()) {
        this.orderRecoveryErrorMessage = 'Invalid customer session. Please log in again.';

        return;
      }

      const orderId = pendingOrder.orderId;
      const userId = this.user.id;
      const token = this.authservice.getToken();

      this.isRecoveringOrder = true;

      this.orderservice
        .getOrderById(orderId)
        .pipe(
          takeUntilDestroyed(this.destroyRef),

          finalize(() => {
            this.isRecoveringOrder = false;
            this.cdr.markForCheck();
          }),
        )
        .subscribe({
          next: (order) => {
            if (
              !this.isSessionValid(userId, token) ||
              order.orderId !== orderId ||
              order.userId !== userId
            ) {
              this.orderRecoveryErrorMessage = 'Unable to verify pending order ownership.';

              return;
            }

            this.createdOrder = order;
            this.restoreUnknownPaymentOutcome();
            this.isOrderOutcomeUnknown = false;
            this.orderErrorMessage = '';

            if (order.orderStatus !== 'PENDING') {
              this.orderRecoveryErrorMessage =
                'This order is no longer pending. Its order and payment status must be reconciled.';
            }

            this.checkExistingPayments();

            this.cdr.markForCheck();
          },

          error: () => {
            this.orderRecoveryErrorMessage =
              'Unable to recover your existing order. Please try again.';

            this.cdr.markForCheck();
          },
        });
    } catch {
      this.isOrderOutcomeUnknown = true;

      this.orderRecoveryErrorMessage = 'Unable to retrieve pending order information.';
    }
  }

  canOpenRazorpay(): boolean {
    return (
      !this.isReconcilingPayment &&
      !this.isConfirmingOrder &&
      !this.isCheckoutCompleted &&
      !this.verifiedPayment &&
      !this.isDestroyed &&
      !this.verifiedPayment &&
      !this.authservice.isTokenexpired() &&
      this.createdOrder !== null &&
      this.createdPayment !== null &&
      this.createdOrder.orderStatus === 'PENDING' &&
      this.createdOrder.userId === this.user?.id &&
      this.createdPayment.orderId === this.createdOrder.orderId &&
      this.createdPayment.amount === this.createdOrder.totalAmount &&
      Number.isFinite(this.createdPayment.amount) &&
      this.createdPayment.amount > 0 &&
      Number.isSafeInteger(Math.round(this.createdPayment.amount * 100)) &&
      this.createdPayment.currency === 'INR' &&
      this.createdPayment.paymentMethod === 'RAZORPAY' &&
      ['CREATED', 'PENDING'].includes(this.createdPayment.status) &&
      !!this.createdPayment.razorpayOrderId &&
      this.createdPayment.razorpayKeyId.startsWith('rzp_test_') &&
      this.isCustomerValid() &&
      this.isPaymentChecked &&
      !this.isPlacingOrder &&
      !this.isRecoveringOrder &&
      !this.isCreatingPayment &&
      !this.isCheckingPayments &&
      !this.isOrderOutcomeUnknown &&
      !this.isPaymentOutcomeUnknown &&
      !this.isOpeningRazorpay &&
      !this.isRazorpayOpen &&
      !this.isVerifyingPayment &&
      this.orderRecoveryErrorMessage === '' &&
      typeof window.Razorpay === 'function'
    );
  }

  private buildRazorpayOptions(
    onSuccess: (response: RazorpaySuccessResponse) => void,
    onDismiss: () => void,
  ): RazorpayOptions {
    if (!this.createdPayment || !this.createdOrder || !this.user) {
      throw new Error('Payment information is unavailable.');
    }

    return {
      key: this.createdPayment.razorpayKeyId,
      amount: Math.round(this.createdPayment.amount * 100),
      currency: this.createdPayment.currency,
      name: 'QuickBite',
      description: `Payment for Order #${this.createdOrder.orderId}`,
      order_id: this.createdPayment.razorpayOrderId,

      prefill: {
        name: this.user.name,
        email: this.user.email,
      },

      theme: {
        color: '#ff6600',
      },

      handler: onSuccess,

      modal: {
        ondismiss: onDismiss,
      },
    };
  }

  private validateOrderForPayment(
    order: OrderResponse,
    orderId: number,
    userId: number,
    expectedAmount: number,
  ): boolean {
    return (
      order.orderId === orderId &&
      order.userId === userId &&
      order.orderStatus === 'PENDING' &&
      Number.isFinite(order.totalAmount) &&
      order.totalAmount > 0 &&
      order.totalAmount === expectedAmount
    );
  }

  private validatePaymentForRazorpay(
    payment: PaymentResponse,
    expectedPayment: CreatePaymentResponse,
    userId: number,
  ): boolean {
    return (
      Number.isSafeInteger(payment.id) &&
      payment.id > 0 &&
      payment.id === expectedPayment.paymentId &&
      payment.orderId === expectedPayment.orderId &&
      payment.userId === userId &&
      Number.isFinite(payment.amount) &&
      payment.amount > 0 &&
      payment.amount === expectedPayment.amount &&
      payment.currency === 'INR' &&
      payment.paymentMethod === 'RAZORPAY' &&
      payment.razorpayOrderId === expectedPayment.razorpayOrderId &&
      payment.razorpayKeyId === expectedPayment.razorpayKeyId &&
      !!payment.razorpayKeyId &&
      payment.razorpayKeyId.startsWith('rzp_test_') &&
      payment.razorpayPaymentId === null &&
      ['CREATED', 'PENDING'].includes(payment.status)
    );
  }

  openRazorpay(): void {
    if (!this.canOpenRazorpay() || !this.createdOrder || !this.createdPayment || !this.user) {
      return;
    }

    const orderId = this.createdOrder.orderId;
    const userId = this.user.id;
    const token = this.authservice.getToken();
    const expectedAmount = this.createdOrder.totalAmount;
    const expectedPayment = { ...this.createdPayment };

    this.isOpeningRazorpay = true;
    this.razorpayErrorMessage = '';

    this.orderservice
      .getOrderById(orderId)
      .pipe(
        switchMap((order) => {
          if (!this.isSessionValid(userId, token)) {
            this.razorpayErrorMessage = 'Your session is invalid. Please log in again.';

            return EMPTY;
          }

          if (!this.validateOrderForPayment(order, orderId, userId, expectedAmount)) {
            this.razorpayErrorMessage = 'This order is no longer eligible for payment.';

            return EMPTY;
          }

          this.createdOrder = order;

          return this.paymentservice.getPaymentsByOrderId(orderId);
        }),

        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.isOpeningRazorpay = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (payments) => {
          if (!this.isSessionValid(userId, token)) {
            this.razorpayErrorMessage = 'Your session is invalid. Please log in again.';

            return;
          }

          if (
            !Array.isArray(payments) ||
            payments.some(
              (payment) =>
                payment.orderId !== orderId ||
                payment.userId !== userId ||
                !Number.isSafeInteger(payment.id) ||
                payment.id <= 0 ||
                !['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'].includes(payment.status),
            )
          ) {
            this.paymentOutcomeInvalid();
            return;
          }

          this.existingPayments = payments;

          const blockingPayments = payments.filter((payment) =>
            ['CREATED', 'PENDING', 'SUCCESS', 'REFUNDED'].includes(payment.status),
          );

          if (
            blockingPayments.length !== 1 ||
            !this.validatePaymentForRazorpay(blockingPayments[0], expectedPayment, userId)
          ) {
            this.createdPayment = null;
            this.isPaymentOutcomeUnknown = true;

            this.razorpayErrorMessage = 'Unable to verify the existing payment.';

            return;
          }

          if (!this.recoverExistingPayment(blockingPayments[0])) {
            this.paymentOutcomeInvalid();
            return;
          }

          const attempt = ++this.razorpayAttempt;
          const isCurrent = () => !this.isDestroyed && attempt === this.razorpayAttempt;
          const sessionValid = () => this.isSessionValid(userId, token);
          let successHandled = false;

          this.initializeRazorpay(
            (response) => {
              if (!isCurrent() || successHandled) return;
              successHandled = true;
              if (!sessionValid()) {
                this.isRazorpayOpen = false;
                this.razorpayInstance = null;
                this.isPaymentOutcomeUnknown = true;
                this.razorpayErrorMessage = 'Session expired. Log in and reconcile your payment.';
                this.cdr.markForCheck();
                return;
              }
              this.handleRazorpaySuccess(response);
            },
            (response) => {
              if (isCurrent() && !successHandled && sessionValid()) {
                this.handleRazorpayFailure(response);
              }
            },
            () => {
              if (isCurrent() && !successHandled) {
                this.handleRazorpayDismiss();
              }
            },
          );

          if (!this.razorpayInstance) {
            this.cdr.markForCheck();
            return;
          }

          try {
            if (!this.saveUnknownPaymentOutcome()) {
              this.razorpayInstance = null;
              this.razorpayErrorMessage = 'Unable to save payment recovery information.';
              return;
            }
            this.isRazorpayOpen = true;
            this.razorpayInstance.open();
          } catch {
            this.isRazorpayOpen = false;
            this.razorpayInstance = null;
            this.isPaymentOutcomeUnknown = true;
            this.razorpayErrorMessage =
              'Unable to open Razorpay. Please check your payment status.';
          }

          this.cdr.markForCheck();
        },

        error: () => {
          this.razorpayErrorMessage = 'Unable to verify your order or payment. Please try again.';

          this.cdr.markForCheck();
        },
      });
  }

  private handleRazorpaySuccess(response: RazorpaySuccessResponse): void {
    if (this.isDestroyed) return;
    this.isRazorpayOpen = false;
    this.razorpayInstance = null;

    if (this.isVerifyingPayment || this.verifiedPayment) {
      return;
    }

    if (
      !this.createdPayment ||
      !this.createdOrder ||
      !this.user ||
      !response.razorpay_order_id ||
      !response.razorpay_payment_id ||
      !response.razorpay_signature ||
      response.razorpay_order_id !== this.createdPayment.razorpayOrderId
    ) {
      this.isPaymentOutcomeUnknown = true;

      this.razorpayErrorMessage = 'Unable to validate the Razorpay response.';

      this.cdr.markForCheck();

      return;
    }

    const request: VerifyPaymentRequest = {
      razorpayOrderId: response.razorpay_order_id,
      razorpayPaymentId: response.razorpay_payment_id,
      razorpaySignature: response.razorpay_signature,
    };

    this.verifyRazorpayPayment(request);
  }

  private verifyRazorpayPayment(request: VerifyPaymentRequest): void {
    if (
      this.isVerifyingPayment ||
      this.verifiedPayment ||
      !this.createdPayment ||
      !this.createdOrder ||
      !this.user
    ) {
      return;
    }

    const expectedPayment = { ...this.createdPayment };
    const userId = this.user.id;
    const token = this.authservice.getToken();

    if (
      !this.isSessionValid(userId, token) ||
      this.createdOrder.userId !== userId ||
      this.createdOrder.orderId !== expectedPayment.orderId ||
      request.razorpayOrderId !== expectedPayment.razorpayOrderId
    ) {
      this.isPaymentOutcomeUnknown = true;

      this.razorpayErrorMessage = 'Unable to verify the payment session.';

      this.cdr.markForCheck();

      return;
    }

    this.isVerifyingPayment = true;
    this.isPaymentOutcomeUnknown = true;
    this.razorpayErrorMessage = '';

    this.paymentservice
      .verifyPayment(request)
      .pipe(
        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.isVerifyingPayment = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (payment) => {
          if (
            !this.isSessionValid(userId, token) ||
            payment.id !== expectedPayment.paymentId ||
            payment.orderId !== expectedPayment.orderId ||
            payment.userId !== userId ||
            payment.amount !== expectedPayment.amount ||
            payment.currency !== 'INR' ||
            payment.paymentMethod !== 'RAZORPAY' ||
            payment.razorpayOrderId !== request.razorpayOrderId ||
            payment.razorpayPaymentId !== request.razorpayPaymentId ||
            payment.status !== 'SUCCESS'
          ) {
            this.isPaymentOutcomeUnknown = true;

            this.razorpayErrorMessage = 'Unable to confirm the verified payment response.';

            this.cdr.markForCheck();

            return;
          }

          this.acceptSuccessfulPayment(payment);

          this.cdr.markForCheck();
        },

        error: () => {
          this.isPaymentOutcomeUnknown = true;

          this.razorpayErrorMessage =
            'Payment verification could not be confirmed. Do not attempt another payment until the status is reconciled.';

          this.cdr.markForCheck();
        },
      });
  }

  private handleRazorpayFailure(response: RazorpayFailureResponse): void {
    if (this.isDestroyed) return;
    if (this.isVerifyingPayment || this.verifiedPayment || !this.isRazorpayOpen) {
      return;
    }

    this.razorpayErrorMessage =
      response.error?.description || 'Payment attempt failed. Please try again.';

    this.cdr.markForCheck();
  }

  private handleRazorpayDismiss(): void {
    if (this.isDestroyed) return;
    this.isRazorpayOpen = false;
    this.razorpayInstance = null;
    if (this.isVerifyingPayment || this.verifiedPayment) return;
    this.saveUnknownPaymentOutcome();
    this.isPaymentChecked = false;
    this.razorpayErrorMessage = 'Payment window closed. Check payment status before continuing.';
    this.cdr.markForCheck();
  }

  private initializeRazorpay(
    onSuccess: (response: RazorpaySuccessResponse) => void,
    onFailure: (response: RazorpayFailureResponse) => void,
    onDismiss: () => void,
  ): void {
    if (typeof window.Razorpay !== 'function') {
      this.razorpayErrorMessage = 'Razorpay is unavailable. Please refresh the page.';

      return;
    }

    if (this.razorpayInstance || this.isRazorpayOpen) {
      return;
    }

    try {
      const options = this.buildRazorpayOptions(onSuccess, onDismiss);

      this.razorpayInstance = new window.Razorpay(options);

      this.razorpayInstance.on('payment.failed', onFailure);
    } catch {
      this.razorpayInstance = null;
      this.isRazorpayOpen = false;

      this.razorpayErrorMessage = 'Unable to initialize Razorpay. Please try again.';

      this.cdr.markForCheck();
    }
  }

  validateCart(): void {
    if (!this.cart || this.isValidatingCart) {
      return;
    }

    this.isValidatingCart = true;
    this.isCartValid = false;
    this.cartValidationMessage = '';

    this.cartvalidationservice
      .validateCart(this.cart)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.isValidatingCart = false;
          this.isCartValid = result.isValid;
          this.cartValidationMessage = result.message;

          this.cdr.detectChanges();
        },

        error: () => {
          this.isValidatingCart = false;
          this.isCartValid = false;

          this.cartValidationMessage = 'Unable to validate your cart. Please try again.';

          this.cdr.detectChanges();
        },
      });
  }

  backToCart(): void {
    if (
      this.isReconcilingPayment ||
      this.isConfirmingOrder ||
      this.isCheckoutCompleted ||
      this.isPlacingOrder ||
      this.isRecoveringOrder ||
      this.isCreatingPayment ||
      this.isCheckingPayments ||
      this.createdOrder !== null ||
      this.isOrderOutcomeUnknown
    ) {
      return;
    }

    this.router.navigate(['/customer/cart']);
  }

  getTotalQuantity(): number {
    if (!this.cart) {
      return 0;
    }

    return this.cart.items.reduce((total, item) => total + item.quantity, 0);
  }

  getTotalAmount(): number {
    if (!this.cart) {
      return 0;
    }

    const total = this.cart.items.reduce((total, item) => total + item.price * item.quantity, 0);

    return Math.round(total * 100) / 100;
  }

  isCustomerValid(): boolean {
    return (
      this.user !== null &&
      Number.isSafeInteger(this.user.id) &&
      this.user.id > 0 &&
      typeof this.user.name === 'string' &&
      this.user.name.trim().length > 0 &&
      typeof this.user.email === 'string' &&
      this.user.email.trim().length > 0
    );
  }

  canPlaceOrder(): boolean {
    return (
      this.cart !== null &&
      this.cart.items.length > 0 &&
      this.isCartValid &&
      !this.isValidatingCart &&
      !this.isPlacingOrder &&
      !this.isRecoveringOrder &&
      !this.isOrderOutcomeUnknown &&
      this.createdOrder === null &&
      this.orderRecoveryErrorMessage === '' &&
      this.cartValidationMessage === '' &&
      this.isCustomerValid() &&
      this.paymentMethod === 'RAZORPAY' &&
      Number.isFinite(this.getTotalAmount()) &&
      this.getTotalAmount() > 0
    );
  }

  placeOrder(): void {
    if (!this.canPlaceOrder() || !this.cart || !this.user) {
      return;
    }

    const cart = this.cart;
    const userId = this.user.id;
    const token = this.authservice.getToken();
    const expectedAmount = this.getTotalAmount();

    this.isPlacingOrder = true;
    this.orderErrorMessage = '';

    let orderRequestSent = false;

    this.cartvalidationservice
      .validateCart(cart)
      .pipe(
        switchMap((result) => {
          this.isCartValid = result.isValid;
          this.cartValidationMessage = result.message;

          if (!result.isValid) {
            return EMPTY;
          }

          if (!this.isSessionValid(userId, token)) {
            this.orderErrorMessage = 'Your session is invalid. Please log in again.';

            return EMPTY;
          }

          const currentCart = this.cartservice.getCart();

          if (!currentCart || JSON.stringify(currentCart) !== JSON.stringify(cart)) {
            this.orderErrorMessage =
              'Your cart has changed. Please return to the cart and review it.';

            return EMPTY;
          }

          const request: OrderRequest = {
            userId: userId,
            restaurantId: cart.restaurantId,
            items: cart.items.map((item) => ({
              menuItemId: item.menuItemId,
              quantity: item.quantity,
            })),
          };

          if (!this.pendingorderservice.markOrderSubmitting()) {
            this.isOrderOutcomeUnknown = true;

            this.orderErrorMessage =
              'Unable to register order submission. Check whether a pending order already exists.';

            return EMPTY;
          }

          orderRequestSent = true;

          return this.orderservice.placeOrder(request);
        }),

        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.isPlacingOrder = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (response) => {
          if (
            !this.isSessionValid(userId, token) ||
            !Number.isSafeInteger(response.orderId) ||
            response.orderId <= 0 ||
            response.userId !== userId ||
            response.restaurantId !== cart.restaurantId
          ) {
            this.isOrderOutcomeUnknown = true;

            this.orderErrorMessage = 'The created order response could not be verified.';

            return;
          }

          this.createdOrder = response;

          if (!this.pendingorderservice.savePendingOrder(response.orderId)) {
            this.isOrderOutcomeUnknown = true;

            this.orderErrorMessage =
              'Order created, but recovery information could not be saved. Do not place another order.';

            this.cdr.markForCheck();

            return;
          }

          this.saveCartSnapshot(cart);
          this.isOrderOutcomeUnknown = false;
          this.orderErrorMessage = '';

          if (
            !Number.isFinite(response.totalAmount) ||
            response.totalAmount <= 0 ||
            response.totalAmount !== expectedAmount
          ) {
            this.orderRecoveryErrorMessage =
              'The backend order amount differs from your cart total. Review the order before continuing.';

            this.cdr.markForCheck();

            return;
          }

          this.checkExistingPayments();

          this.cdr.markForCheck();
        },

        error: () => {
          if (orderRequestSent) {
            this.isOrderOutcomeUnknown = true;

            this.orderErrorMessage =
              'Unable to confirm order creation. Check whether an order was created before trying again.';
          } else {
            this.orderErrorMessage = 'Unable to validate your cart. Please try again.';
          }

          this.cdr.markForCheck();
        },
      });
  }

  checkExistingPayments(): void {
    if (
      this.isReconcilingPayment ||
      this.isConfirmingOrder ||
      this.isCheckoutCompleted ||
      !this.createdOrder ||
      !this.user ||
      this.isCheckingPayments ||
      this.isCreatingPayment ||
      this.isOrderOutcomeUnknown ||
      this.isOpeningRazorpay ||
      this.isRazorpayOpen ||
      this.isVerifyingPayment
    ) {
      return;
    }

    const orderId = this.createdOrder.orderId;
    const userId = this.user.id;
    const token = this.authservice.getToken();

    if (this.createdOrder.userId !== userId || !this.isSessionValid(userId, token)) {
      this.paymentErrorMessage = 'Unable to verify customer session.';

      return;
    }

    this.razorpayAttempt++;
    this.createdPayment = null;
    this.isCheckingPayments = true;
    this.isPaymentChecked = false;
    this.paymentErrorMessage = '';

    this.paymentservice
      .getPaymentsByOrderId(orderId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.isCheckingPayments = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (payments) => {
          if (
            !this.isSessionValid(userId, token) ||
            !Array.isArray(payments) ||
            payments.some(
              (payment) =>
                payment.orderId !== orderId ||
                payment.userId !== userId ||
                !Number.isSafeInteger(payment.id) ||
                payment.id <= 0 ||
                !['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'].includes(payment.status),
            )
          ) {
            this.isPaymentOutcomeUnknown = true;

            this.paymentErrorMessage = 'Unable to verify existing payment information.';

            return;
          }

          this.existingPayments = payments;
          this.isPaymentChecked = true;

          const blocking = payments.filter((payment) =>
            ['CREATED', 'PENDING', 'SUCCESS', 'REFUNDED'].includes(payment.status),
          );
          if (blocking.length > 1) {
            this.paymentOutcomeInvalid();
            return;
          }
          const payment = blocking[0];
          if (payment?.status === 'SUCCESS') {
            this.acceptSuccessfulPayment(payment);
          } else if (payment?.status === 'REFUNDED') {
            this.verifiedPayment = null;
            this.saveUnknownPaymentOutcome();
            this.paymentErrorMessage = 'Payment refunded. Further payment is blocked.';
          } else if (this.isPaymentOutcomeUnknown) {
            this.paymentErrorMessage = 'Reconcile payment before continuing.';
          } else if (payment && !this.recoverExistingPayment(payment)) {
            this.paymentOutcomeInvalid();
          }

          this.cdr.markForCheck();
        },

        error: () => {
          this.isPaymentChecked = false;

          this.paymentErrorMessage = 'Unable to check existing payments. Please try again.';

          this.cdr.markForCheck();
        },
      });
  }

  private recoverExistingPayment(payment: PaymentResponse): boolean {
    if (
      !this.createdOrder ||
      !this.user ||
      !Number.isSafeInteger(payment.id) ||
      payment.id <= 0 ||
      payment.orderId !== this.createdOrder.orderId ||
      payment.userId !== this.user.id ||
      this.createdOrder.userId !== this.user.id ||
      this.createdOrder.orderStatus !== 'PENDING' ||
      payment.amount !== this.createdOrder.totalAmount ||
      !Number.isFinite(payment.amount) ||
      payment.amount <= 0 ||
      payment.currency !== 'INR' ||
      payment.paymentMethod !== 'RAZORPAY' ||
      !payment.razorpayOrderId ||
      !payment.razorpayKeyId ||
      payment.razorpayPaymentId !== null ||
      !['CREATED', 'PENDING'].includes(payment.status)
    ) {
      return false;
    }

    this.createdPayment = {
      paymentId: payment.id,
      orderId: payment.orderId,
      amount: payment.amount,
      currency: payment.currency,
      paymentMethod: payment.paymentMethod,
      razorpayOrderId: payment.razorpayOrderId,
      razorpayKeyId: payment.razorpayKeyId,
      status: payment.status,
    };

    this.paymentErrorMessage = '';

    return true;
  }

  hasBlockingPayment(): boolean {
    return this.existingPayments.some(
      (payment) =>
        payment.status === 'CREATED' ||
        payment.status === 'PENDING' ||
        payment.status === 'SUCCESS' ||
        payment.status === 'REFUNDED',
    );
  }

  canCreatePayment(): boolean {
    return (
      !this.isReconcilingPayment &&
      !this.isConfirmingOrder &&
      !this.isCheckoutCompleted &&
      !this.verifiedPayment &&
      this.createdOrder !== null &&
      this.createdOrder.orderStatus === 'PENDING' &&
      this.createdOrder.userId === this.user?.id &&
      this.isCustomerValid() &&
      !this.isPlacingOrder &&
      !this.isRecoveringOrder &&
      !this.isOrderOutcomeUnknown &&
      !this.isCreatingPayment &&
      !this.isCheckingPayments &&
      !this.isOpeningRazorpay &&
      !this.isRazorpayOpen &&
      !this.isVerifyingPayment &&
      this.isPaymentChecked &&
      !this.hasBlockingPayment() &&
      !this.isPaymentOutcomeUnknown &&
      this.orderRecoveryErrorMessage === '' &&
      this.createdPayment === null &&
      Number.isFinite(this.createdOrder.totalAmount) &&
      this.createdOrder.totalAmount > 0
    );
  }

  createPayment(): void {
    if (!this.canCreatePayment() || !this.createdOrder || !this.user) {
      return;
    }

    const orderId = this.createdOrder.orderId;
    const userId = this.user.id;
    const expectedAmount = this.createdOrder.totalAmount;
    const token = this.authservice.getToken();

    this.isCreatingPayment = true;
    this.paymentErrorMessage = '';

    let paymentRequestSent = false;

    this.orderservice
      .getOrderById(orderId)
      .pipe(
        switchMap((order) => {
          if (!this.isSessionValid(userId, token)) {
            this.paymentErrorMessage = 'Your session is invalid. Please log in again.';

            return EMPTY;
          }

          if (order.orderId !== orderId || order.userId !== userId) {
            this.paymentErrorMessage = 'Unable to verify order ownership.';

            return EMPTY;
          }

          if (order.orderStatus !== 'PENDING') {
            this.createdOrder = order;

            this.paymentErrorMessage = 'This order is no longer eligible for payment.';

            return EMPTY;
          }

          if (
            !Number.isFinite(order.totalAmount) ||
            order.totalAmount <= 0 ||
            order.totalAmount !== expectedAmount
          ) {
            this.isPaymentOutcomeUnknown = true;

            this.paymentErrorMessage =
              'The order amount has changed or is invalid. Please review the order.';

            return EMPTY;
          }

          this.createdOrder = order;

          return this.paymentservice.getPaymentsByOrderId(orderId);
        }),

        switchMap((payments) => {
          if (!this.isSessionValid(userId, token)) {
            this.paymentErrorMessage = 'Your session is invalid. Please log in again.';

            return EMPTY;
          }

          if (
            !Array.isArray(payments) ||
            payments.some(
              (payment) =>
                payment.orderId !== orderId ||
                payment.userId !== userId ||
                !['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'].includes(payment.status),
            )
          ) {
            this.paymentOutcomeInvalid();

            return EMPTY;
          }

          this.existingPayments = payments;

          if (this.hasBlockingPayment()) {
            this.paymentErrorMessage =
              'An existing payment was found. A duplicate payment cannot be created.';

            return EMPTY;
          }

          const request: CreatePaymentRequest = {
            orderId: orderId,
            paymentMethod: this.paymentMethod,
          };

          paymentRequestSent = true;

          return this.paymentservice.createPayment(request);
        }),

        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.isCreatingPayment = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (response) => {
          if (
            !this.isSessionValid(userId, token) ||
            !Number.isSafeInteger(response.paymentId) ||
            response.paymentId <= 0 ||
            response.orderId !== orderId ||
            response.amount !== expectedAmount ||
            response.currency !== 'INR' ||
            response.paymentMethod !== 'RAZORPAY' ||
            !response.razorpayOrderId ||
            !response.razorpayKeyId ||
            !['CREATED', 'PENDING'].includes(response.status)
          ) {
            this.paymentOutcomeInvalid();

            return;
          }

          this.createdPayment = response;
          this.paymentErrorMessage = '';

          this.cdr.markForCheck();
        },

        error: () => {
          if (paymentRequestSent) {
            this.saveUnknownPaymentOutcome();

            this.paymentErrorMessage =
              'Unable to confirm payment creation. Check the existing payment before trying again.';
          } else {
            this.isPaymentChecked = false;

            this.paymentErrorMessage =
              'Unable to verify your order or existing payments. Please try again.';
          }

          this.cdr.markForCheck();
        },
      });
  }

  private paymentOutcomeInvalid(): void {
    this.saveUnknownPaymentOutcome();

    this.paymentErrorMessage =
      'The payment response could not be verified. Do not attempt another payment.';

    this.cdr.markForCheck();
  }

  private getRecoveryKey(type: string): string {
    if (!this.user || !this.createdOrder) throw new Error('Invalid recovery session');
    return `quickbite_${type}_${this.user.id}_${this.createdOrder.orderId}`;
  }

  private saveUnknownPaymentOutcome(): boolean {
    this.isPaymentOutcomeUnknown = true;
    try {
      localStorage.setItem(this.getRecoveryKey('payment_unknown'), 'true');
      return true;
    } catch {
      return false;
    }
  }

  private restoreUnknownPaymentOutcome(): void {
    try {
      this.isPaymentOutcomeUnknown =
        localStorage.getItem(this.getRecoveryKey('payment_unknown')) === 'true';
    } catch {
      this.isPaymentOutcomeUnknown = true;
    }
  }

  private saveCartSnapshot(cart: CartResponse): void {
    try {
      localStorage.setItem(this.getRecoveryKey('order_cart'), JSON.stringify(cart));
    } catch {
      this.cartCleanupMessage = 'Original cart snapshot unavailable.';
    }
  }

  private isSuccessfulPaymentValid(payment: PaymentResponse): boolean {
    return (
      !!this.createdOrder &&
      !!this.user &&
      Number.isSafeInteger(payment.id) &&
      payment.id > 0 &&
      payment.orderId === this.createdOrder.orderId &&
      payment.userId === this.user.id &&
      this.createdOrder.userId === this.user.id &&
      Number.isFinite(payment.amount) &&
      payment.amount > 0 &&
      payment.amount === this.createdOrder.totalAmount &&
      payment.currency === 'INR' &&
      payment.paymentMethod === 'RAZORPAY' &&
      !!payment.razorpayOrderId &&
      !!payment.razorpayPaymentId &&
      payment.status === 'SUCCESS'
    );
  }

  private acceptSuccessfulPayment(payment: PaymentResponse): void {
    if (!this.isSuccessfulPaymentValid(payment)) {
      this.paymentOutcomeInvalid();
      return;
    }
    this.verifiedPayment = payment;
    this.existingPayments = [...this.existingPayments.filter((p) => p.id !== payment.id), payment];
    this.createdPayment = null;
    this.isPaymentChecked = true;
    this.isPaymentOutcomeUnknown = false;
    this.paymentErrorMessage = '';
    this.razorpayErrorMessage = '';
    this.orderRecoveryErrorMessage = '';
    this.checkOrderConfirmation();
  }

  reconcilePayment(): void {
    if (
      this.isDestroyed ||
      this.isReconcilingPayment ||
      this.isVerifyingPayment ||
      this.isOpeningRazorpay ||
      this.isRazorpayOpen ||
      this.isCheckingPayments ||
      this.isCreatingPayment ||
      this.isRecoveringOrder ||
      this.isConfirmingOrder ||
      this.isCheckoutCompleted ||
      !this.createdOrder ||
      !this.user
    )
      return;
    const orderId = this.createdOrder.orderId;
    const userId = this.user.id;
    const token = this.authservice.getToken();
    if (!this.isSessionValid(userId, token)) return;
    this.isReconcilingPayment = true;
    this.paymentErrorMessage = '';
    this.razorpayAttempt++;
    this.paymentservice
      .getPaymentsByOrderId(orderId)
      .pipe(
        switchMap((payments) => {
          if (
            !this.isSessionValid(userId, token) ||
            !Array.isArray(payments) ||
            payments.some(
              (p) =>
                p.orderId !== orderId ||
                p.userId !== userId ||
                !Number.isSafeInteger(p.id) ||
                p.id <= 0 ||
                !['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'].includes(p.status),
            )
          ) {
            throw new Error('Invalid payment information');
          }
          this.existingPayments = payments;
          const candidates = payments.filter((p) =>
            ['CREATED', 'PENDING', 'SUCCESS', 'REFUNDED'].includes(p.status),
          );
          if (candidates.length !== 1) throw new Error('Unable to identify unique payment');
          const candidate = candidates[0];
          return this.paymentservice.reconcilePayment(candidate.id).pipe(
            switchMap((payment) => {
              if (
                payment.id !== candidate.id ||
                payment.razorpayOrderId !== candidate.razorpayOrderId
              ) {
                throw new Error('Payment mismatch');
              }
              return of(payment);
            }),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isReconcilingPayment = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (payment) => {
          if (
            !this.isSessionValid(userId, token) ||
            payment.orderId !== orderId ||
            payment.userId !== userId
          ) {
            this.paymentOutcomeInvalid();
            return;
          }
          if (payment.status === 'SUCCESS') {
            this.acceptSuccessfulPayment(payment);
            return;
          }

          if (
            payment.retryAllowed === true &&
            (payment.status === 'CREATED' || payment.status === 'PENDING')
          ) {
            if (!this.recoverExistingPayment(payment)) {
              this.paymentOutcomeInvalid();
              return;
            }

            try {
              localStorage.removeItem(this.getRecoveryKey('payment_unknown'));

              this.isPaymentOutcomeUnknown = false;
              this.isPaymentChecked = true;
              this.paymentErrorMessage = '';
              this.razorpayErrorMessage = '';

              this.existingPayments = [
                ...this.existingPayments.filter((existing) => existing.id !== payment.id),
                payment,
              ];

              this.cdr.markForCheck();
              return;
            } catch {
              this.createdPayment = null;
              this.saveUnknownPaymentOutcome();

              this.paymentErrorMessage = 'Unable to update payment recovery information.';

              return;
            }
          }
          this.verifiedPayment = null;
          this.existingPayments = [
            ...this.existingPayments.filter((p) => p.id !== payment.id),
            payment,
          ];
          this.saveUnknownPaymentOutcome();
          this.paymentErrorMessage =
            payment.status === 'REFUNDED'
              ? 'Payment refunded.'
              : 'Payment not confirmed. Check again later.';
        },
        error: () => {
          this.saveUnknownPaymentOutcome();
          this.paymentErrorMessage = 'Unable to reconcile payment. Please check again.';
        },
      });
  }

  checkOrderConfirmation(): void {
    if (
      this.isDestroyed ||
      this.isConfirmingOrder ||
      this.isCheckoutCompleted ||
      !this.createdOrder ||
      !this.verifiedPayment ||
      !this.user
    )
      return;
    const orderId = this.createdOrder.orderId;
    const userId = this.user.id;
    const token = this.authservice.getToken();
    const paymentId = this.verifiedPayment.id;
    if (!this.isSessionValid(userId, token)) return;
    this.isConfirmingOrder = true;
    this.orderConfirmationMessage = '';
    this.orderservice
      .getOrderById(orderId)
      .pipe(
        switchMap((order) => {
          if (
            !this.isSessionValid(userId, token) ||
            order.orderId !== orderId ||
            order.userId !== userId ||
            order.totalAmount !== this.verifiedPayment?.amount
          ) {
            throw new Error('Invalid order response');
          }
          this.createdOrder = order;
          return this.paymentservice.getPaymentById(paymentId);
        }),
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.isConfirmingOrder = false;
          if (!this.isDestroyed) this.cdr.markForCheck();
        }),
      )
      .subscribe({
        next: (payment) => {
          if (
            !this.isSessionValid(userId, token) ||
            payment.id !== paymentId ||
            payment.orderId !== orderId ||
            payment.userId !== userId
          ) {
            this.orderConfirmationMessage = 'Unable to validate payment.';
            return;
          }
          if (!this.isSuccessfulPaymentValid(payment)) {
            this.verifiedPayment = null;
            this.saveUnknownPaymentOutcome();
            this.paymentErrorMessage =
              payment.status === 'REFUNDED'
                ? 'Payment refunded.'
                : 'Payment status changed. Reconcile again.';
            return;
          }
          this.verifiedPayment = payment;
          if (
            ['CONFIRMED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(
              this.createdOrder!.orderStatus,
            )
          ) {
            this.completeCheckout();
          } else if (['CANCELLED', 'CANCELLING'].includes(this.createdOrder!.orderStatus)) {
            this.orderConfirmationMessage = 'Order cancellation detected. Check refund status.';
          } else {
            this.orderConfirmationMessage = 'Payment successful. Waiting for order confirmation.';
          }
        },
        error: () => {
          this.orderConfirmationMessage = 'Unable to retrieve confirmation. Please check again.';
        },
      });
  }

  private completeCheckout(): void {
    if (
      !this.createdOrder ||
      !this.verifiedPayment ||
      !this.isSuccessfulPaymentValid(this.verifiedPayment) ||
      !['CONFIRMED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(
        this.createdOrder.orderStatus,
      )
    )
      return;
    try {
      const key = this.getRecoveryKey('order_cart');
      const stored = localStorage.getItem(key);
      const snapshot: CartResponse | null = stored ? JSON.parse(stored) : null;
      const order = this.createdOrder;
      const matches =
        snapshot &&
        snapshot.restaurantId === order.restaurantId &&
        Array.isArray(snapshot.items) &&
        snapshot.items.length === order.items.length &&
        snapshot.items.every((item) =>
          order.items.some(
            (p) =>
              p.menuItemId === item.menuItemId &&
              p.quantity === item.quantity &&
              p.price === item.price,
          ),
        );
      if (matches && snapshot && this.cartservice.clearCartIfUnchanged(snapshot)) {
        this.cart = null;
        this.cartCleanupMessage = '';
      } else {
        this.cartCleanupMessage = 'Your current cart has been preserved.';
      }
      localStorage.removeItem(key);
      localStorage.removeItem(this.getRecoveryKey('payment_unknown'));
      if (!this.pendingorderservice.clearPendingOrder(order.orderId)) {
        this.orderConfirmationMessage =
          'Order confirmed, but checkout cleanup could not be completed.';
        return;
      }
      this.isCheckoutCompleted = true;
      this.orderConfirmationMessage = 'Your order has been confirmed successfully.';
    } catch {
      this.orderConfirmationMessage =
        'Order confirmed, but checkout cleanup could not be completed.';
    }
  }

  continueShopping(): void {
    if (this.isCheckoutCompleted) this.router.navigate(['/customer/dashboard']);
  }
}
