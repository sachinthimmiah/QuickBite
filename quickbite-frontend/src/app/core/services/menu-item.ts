import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface MenuItemResponse {
  id: number;
  name: string;
  price: number;
  available: boolean;
  restaurantId: number;
  foodType: string | null;
  imageUrl: string | null;
}

@Injectable({
  providedIn: 'root',
})
export class MenuItem {
  private http = inject(HttpClient);

  private apiUri = '/api/menu-items';

  getAvailableMenuItems(restaurantId: number) {
    return this.http.get<MenuItemResponse[]>(`${this.apiUri}/restaurant/${restaurantId}/available`);
  }

  getMenuItemsByFoodType(restaurantId: number, foodType: string) {
    return this.http.get<MenuItemResponse[]>(
      `${this.apiUri}/restaurant/${restaurantId}/food-type/${foodType}`,
    );
  }
}
