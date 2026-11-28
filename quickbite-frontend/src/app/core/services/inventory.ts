import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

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
export class Inventory {
  private http = inject(HttpClient);

  private apiUri = '/api/inventory';

  getInventoryByRestaurantId(restaurantId: number) {
    return this.http.get<InventoryResponse[]>(`${this.apiUri}/restaurant/${restaurantId}`);
  }
}
