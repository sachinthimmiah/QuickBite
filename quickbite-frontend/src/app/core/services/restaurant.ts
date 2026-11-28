import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export interface RestaurantResponse {
  id: number;
  name: string;
  address: string;
  discription: string | null;
  available: boolean;
  foodType: string | null;
  category: string | null;
  imageObjectPath: string | null;
  ownerId: number | null;
}

export interface PageMetadata {
  size: number;
  number: number;
  totalElements: number;
  totalPages: number;
}

export interface RestaurantPageResponse {
  content: RestaurantResponse[];
  page: PageMetadata;
}
@Injectable({
  providedIn: 'root',
})
export class Restaurant {
  private http = inject(HttpClient);

  private apiUri = '/api/restaurants';

  browseRestaurants(
    page: number = 0,
    size: number = 8,
    name: string = '',
    foodType: string = 'ALL',
    category: string = 'ALL',
  ) {
    let params = new HttpParams().set('page', page).set('size', size);

    if (name.trim()) {
      params = params.set('name', name.trim());
    }

    if (foodType !== 'ALL') {
      params = params.set('foodType', foodType);
    }

    if (category !== 'ALL') {
      params = params.set('category', category);
    }

    return this.http.get<RestaurantPageResponse>(`${this.apiUri}/browse`, { params });
  }
  getAllRestaurants() {
    return this.http.get<RestaurantResponse[]>(this.apiUri);
  }

  getRestaurantImageUrl(id: number) {
    return this.http.get(`${this.apiUri}/${id}/image-url`, {
      responseType: 'text',
    });
  }

  getRestaurantById(id: number) {
    return this.http.get<RestaurantResponse>(`${this.apiUri}/${id}`);
  }

  searchRestaurants(name: string) {
    return this.http.get<RestaurantResponse[]>(`${this.apiUri}/search`, {
      params: {
        name: name,
      },
    });
  }

  getRestaurantsByCategory(category: string) {
    return this.http.get<RestaurantResponse[]>(
      `${this.apiUri}/category/${encodeURIComponent(category)}`,
    );
  }

  getRestaurantsByFoodType(foodType: string) {
    return this.http.get<RestaurantResponse[]>(`${this.apiUri}/food-type/${foodType}`);
  }

  getAvailableRestaurants() {
    return this.http.get<RestaurantResponse[]>(`${this.apiUri}/availability`, {
      params: {
        available: true,
      },
    });
  }
}
