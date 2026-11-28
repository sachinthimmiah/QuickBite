import { Injectable, inject } from '@angular/core';
import { Auth } from './auth';

export interface PendingOrderResponse {
  orderId: number | null;
  status: 'SUBMITTING' | 'CREATED';
  createdAt: string;
}

@Injectable({
  providedIn: 'root',
})
export class PendingOrder {
  private authservice = inject(Auth);

  private getStorageKey(): string | null {
    try {
      const token = this.authservice.getToken();
      const user = this.authservice.getSavedUser();
      const role = this.authservice.getRole();

      if (
        !token ||
        this.authservice.isTokenexpired() ||
        !user ||
        role !== 'USER' ||
        !Number.isSafeInteger(user.id) ||
        user.id <= 0
      ) {
        return null;
      }

      return `quickbite_pending_order_${user.id}`;
    } catch {
      return null;
    }
  }

  getPendingOrder(): PendingOrderResponse | null {
    const key = this.getStorageKey();

    if (!key) {
      throw new Error('Invalid customer session.');
    }

    const storedOrder = localStorage.getItem(key);

    if (storedOrder === null) {
      return null;
    }

    const pendingOrder: unknown = JSON.parse(storedOrder);

    if (!this.isValidPendingOrder(pendingOrder)) {
      throw new Error('Invalid pending order information.');
    }

    return pendingOrder;
  }

  markOrderSubmitting(): boolean {
    const key = this.getStorageKey();

    if (!key) {
      return false;
    }

    try {
      if (localStorage.getItem(key) !== null) {
        return false;
      }

      const pendingOrder: PendingOrderResponse = {
        orderId: null,
        status: 'SUBMITTING',
        createdAt: new Date().toISOString(),
      };

      localStorage.setItem(key, JSON.stringify(pendingOrder));

      return true;
    } catch {
      return false;
    }
  }

  savePendingOrder(orderId: number): boolean {
    const key = this.getStorageKey();

    if (!key || !Number.isSafeInteger(orderId) || orderId <= 0) {
      return false;
    }

    try {
      const existingOrder = this.getPendingOrder();

      if (existingOrder?.status === 'CREATED' && existingOrder.orderId !== orderId) {
        return false;
      }

      const pendingOrder: PendingOrderResponse = {
        orderId: orderId,
        status: 'CREATED',
        createdAt: existingOrder?.createdAt ?? new Date().toISOString(),
      };

      localStorage.setItem(key, JSON.stringify(pendingOrder));

      return true;
    } catch {
      return false;
    }
  }

  clearPendingOrder(orderId: number): boolean {
    const key = this.getStorageKey();

    if (!key) {
      return false;
    }

    try {
      const pendingOrder = this.getPendingOrder();

      if (!pendingOrder) {
        return true;
      }

      if (pendingOrder.status !== 'CREATED' || pendingOrder.orderId !== orderId) {
        return false;
      }

      localStorage.removeItem(key);

      return true;
    } catch {
      return false;
    }
  }

  private isValidPendingOrder(value: unknown): value is PendingOrderResponse {
    if (!value || typeof value !== 'object') {
      return false;
    }

    const order = value as PendingOrderResponse;

    if (typeof order.createdAt !== 'string' || !Number.isFinite(Date.parse(order.createdAt))) {
      return false;
    }

    if (order.status === 'SUBMITTING') {
      return order.orderId === null;
    }

    if (order.status === 'CREATED') {
      return (
        typeof order.orderId === 'number' &&
        Number.isSafeInteger(order.orderId) &&
        order.orderId > 0
      );
    }

    return false;
  }
}
