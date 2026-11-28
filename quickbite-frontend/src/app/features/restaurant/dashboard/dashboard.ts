import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom, Observable } from 'rxjs';

import { Auth, UserResponse } from '../../../core/services/auth';

import { RestaurantResponse } from '../../../core/services/restaurant';

import { OrderResponse, OrderStatus } from '../../../core/services/order';

import {
  RestaurantOwnerApi,
  RestaurantRequest,
  MenuItemRequest,
  MenuItemResponse,
  InventoryResponse,
} from '../../../core/services/restaurant-owner-api';

import { ProfileApi } from '../../../core/services/profile-api';

type Section = 'dashboard' | 'restaurants' | 'menu' | 'inventory' | 'orders' | 'sales' | 'profile';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit {
  private auth = inject(Auth);
  private api = inject(RestaurantOwnerApi);
  private profileApi = inject(ProfileApi);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  user: UserResponse | null = null;

  section: Section = 'dashboard';

  navigation: { key: Section; label: string }[] = [
    { key: 'dashboard', label: 'Dashboard' },
    { key: 'restaurants', label: 'My Restaurants' },
    { key: 'menu', label: 'Menu Items' },
    { key: 'inventory', label: 'Inventory' },
    { key: 'orders', label: 'Orders' },
    { key: 'sales', label: 'Sales' },
    { key: 'profile', label: 'My Profile' },
  ];

  restaurants: RestaurantResponse[] = [];
  menuItems: MenuItemResponse[] = [];
  inventory: InventoryResponse[] = [];
  orders: OrderResponse[] = [];

  restaurantImages: Record<number, string> = {};

  selectedRestaurantId: number | null = null;

  busy = false;
  error = '';
  message = '';

  restaurantFormVisible = false;
  menuFormVisible = false;

  editingRestaurantId: number | null = null;
  editingMenuItemId: number | null = null;

  restaurantForm: RestaurantRequest = this.emptyRestaurant();

  menuForm: MenuItemRequest = this.emptyMenu();

  stockInputs: Record<number, number> = {};

  inventoryMenuItemId: number | null = null;
  initialStock = 0;

  selectedOrderStatus = 'ALL';
  expandedOrderId: number | null = null;

  profileName = '';
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';

  orderStatuses = [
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
    this.user = this.auth.getSavedUser();

    if (!this.validSession()) {
      this.redirectToLogin();
      return;
    }

    this.profileName = this.user!.name;

    void this.refresh();
  }

  private validSession(): boolean {
    const savedUser = this.auth.getSavedUser();

    return !!(
      this.user &&
      savedUser &&
      savedUser.id === this.user.id &&
      this.auth.getToken() &&
      !this.auth.isTokenexpired() &&
      this.auth.getRole() === 'RESTAURANT_OWNER'
    );
  }

  private redirectToLogin(): void {
    this.restaurants = [];
    this.menuItems = [];
    this.inventory = [];
    this.orders = [];
    this.user = null;

    this.auth.clearsession();

    void this.router.navigate(['/login']);
  }

  private async run(action: () => Promise<void>, successMessage = ''): Promise<void> {
    if (this.busy) {
      return;
    }

    if (!this.validSession()) {
      this.redirectToLogin();
      return;
    }

    this.busy = true;
    this.error = '';
    this.message = '';

    try {
      await action();

      if (!this.validSession()) {
        this.redirectToLogin();
        return;
      }

      this.message = successMessage;
    } catch (error: any) {
      if (error?.status === 401) {
        this.redirectToLogin();
        return;
      }

      if (error?.status === 429) {
        this.error = 'Too many requests. Wait a few seconds and refresh.';
      } else if (error?.status === 403) {
        this.error = 'You are not authorized to perform this action.';
      } else {
        this.error =
          error?.error?.message ||
          error?.error?.error ||
          error?.message ||
          'Request failed. Refresh before trying again.';
      }
    } finally {
      this.busy = false;
      this.cdr.detectChanges();
    }
  }

  private emptyRestaurant(): RestaurantRequest {
    return {
      name: '',
      address: '',
      discription: '',
      available: true,
      foodType: 'VEG',
      category: '',
    };
  }

  private emptyMenu(): MenuItemRequest {
    return {
      name: '',
      price: 0,
      available: true,
      foodType: 'VEG',
    };
  }

  get selectedRestaurant(): RestaurantResponse | undefined {
    return this.restaurants.find((restaurant) => restaurant.id === this.selectedRestaurantId);
  }

  get activeOrders(): OrderResponse[] {
    return this.orders.filter((order) =>
      ['CONFIRMED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY'].includes(order.orderStatus),
    );
  }

  get completedOrders(): OrderResponse[] {
    return this.orders.filter((order) => order.orderStatus === 'DELIVERED');
  }

  get cancelledOrders(): OrderResponse[] {
    return this.orders.filter((order) => order.orderStatus === 'CANCELLED');
  }

  get revenue(): number {
    return this.completedOrders.reduce((total, order) => total + order.totalAmount, 0);
  }

  get averageOrderValue(): number {
    return this.completedOrders.length ? this.revenue / this.completedOrders.length : 0;
  }

  get lowStockCount(): number {
    return this.inventory.filter((item) => item.availableQuantity <= 5).length;
  }

  get availableMenuItems(): MenuItemResponse[] {
    return this.menuItems.filter((item) => item.available);
  }

  get unregisteredInventoryItems(): MenuItemResponse[] {
    return this.menuItems.filter(
      (item) => !this.inventory.some((stock) => stock.menuItemId === item.id),
    );
  }

  get filteredOrders(): OrderResponse[] {
    if (this.selectedOrderStatus === 'ALL') {
      return this.orders;
    }

    return this.orders.filter((order) => order.orderStatus === this.selectedOrderStatus);
  }

  private clearRestaurantData(): void {
    this.menuItems = [];
    this.inventory = [];
    this.orders = [];
    this.stockInputs = {};
    this.expandedOrderId = null;
    this.inventoryMenuItemId = null;
  }

  private async loadRestaurants(): Promise<void> {
    const restaurants = await firstValueFrom(this.api.getRestaurants());

    this.restaurants = restaurants.filter((restaurant) => restaurant.ownerId === this.user?.id);

    if (!this.restaurants.some((restaurant) => restaurant.id === this.selectedRestaurantId)) {
      this.selectedRestaurantId = this.restaurants[0]?.id ?? null;
    }

    this.restaurantImages = {};

    for (const restaurant of this.restaurants) {
      if (!restaurant.imageObjectPath) {
        continue;
      }

      try {
        const url = await firstValueFrom(this.api.getRestaurantImage(restaurant.id));

        if (url) {
          this.restaurantImages[restaurant.id] = url;
        }
      } catch {
        delete this.restaurantImages[restaurant.id];
      }
    }
  }

  private async loadSelectedRestaurant(): Promise<void> {
    this.clearRestaurantData();

    const id = this.selectedRestaurantId;

    if (!id || !this.selectedRestaurant) {
      return;
    }

    const results = await Promise.allSettled([
      firstValueFrom(this.api.getMenuItems(id)),
      firstValueFrom(this.api.getInventory(id)),
      firstValueFrom(this.api.getOrders(id)),
    ] as const);

    const [menu, inventory, orders] = results;

    if (menu.status === 'fulfilled') {
      this.menuItems = menu.value.filter((item) => item.restaurantId === id);
    }

    if (inventory.status === 'fulfilled') {
      this.inventory = inventory.value.filter((item) => item.restaurantId === id);
    }

    if (orders.status === 'fulfilled') {
      this.orders = orders.value
        .filter((order) => order.restaurantId === id)
        .sort((a, b) => b.orderId - a.orderId);
    }

    if (results.some((result) => result.status === 'rejected')) {
      throw new Error('Some restaurant data could not be loaded. Refresh before making changes.');
    }
  }

  refresh(): Promise<void> {
    return this.run(async () => {
      await this.loadRestaurants();
      await this.loadSelectedRestaurant();
    });
  }

  selectRestaurant(id: number | null): void {
    if (this.busy) {
      return;
    }

    this.selectedRestaurantId = id;

    this.cancelMenuForm();
    this.selectedOrderStatus = 'ALL';

    void this.run(async () => {
      await this.loadSelectedRestaurant();
    });
  }

  openSection(section: Section): void {
    if (this.busy) {
      return;
    }

    this.section = section;
    this.error = '';
    this.message = '';

    if (section === 'profile') {
      this.loadProfile();
    }
  }

  openCreateRestaurant(): void {
    this.editingRestaurantId = null;
    this.restaurantForm = this.emptyRestaurant();
    this.restaurantFormVisible = true;
  }

  openEditRestaurant(restaurant: RestaurantResponse): void {
    this.editingRestaurantId = restaurant.id;

    this.restaurantForm = {
      name: restaurant.name,
      address: restaurant.address,
      discription: restaurant.discription ?? '',
      available: restaurant.available,
      foodType: restaurant.foodType as 'VEG' | 'NONVEG' | null,
      category: restaurant.category ?? '',
    };

    this.restaurantFormVisible = true;
  }

  cancelRestaurantForm(): void {
    this.restaurantFormVisible = false;
    this.editingRestaurantId = null;
    this.restaurantForm = this.emptyRestaurant();
  }

  saveRestaurant(): void {
    const request: RestaurantRequest = {
      ...this.restaurantForm,
      name: this.restaurantForm.name.trim(),
      address: this.restaurantForm.address.trim(),
      category: this.restaurantForm.category.trim(),
      discription: this.restaurantForm.discription.trim(),
    };

    if (!request.name || request.name.length > 100 || !request.address) {
      this.error = 'Enter a valid restaurant name and address.';
      return;
    }

    const id = this.editingRestaurantId;

    if (id !== null && !this.restaurants.some((item) => item.id === id)) {
      return;
    }

    void this.run(async () => {
      const saved = await firstValueFrom(
        id !== null ? this.api.updateRestaurant(id, request) : this.api.createRestaurant(request),
      );

      this.selectedRestaurantId = saved.id;

      this.cancelRestaurantForm();

      await this.loadRestaurants();
      await this.loadSelectedRestaurant();
    }, 'Restaurant saved successfully.');
  }

  toggleRestaurant(restaurant: RestaurantResponse): void {
    if (!this.restaurants.some((item) => item.id === restaurant.id)) {
      return;
    }

    const request: RestaurantRequest = {
      name: restaurant.name,
      address: restaurant.address,
      discription: restaurant.discription ?? '',
      category: restaurant.category ?? '',
      foodType: restaurant.foodType as 'VEG' | 'NONVEG' | null,
      available: !restaurant.available,
    };

    void this.run(async () => {
      await firstValueFrom(this.api.updateRestaurant(restaurant.id, request));

      await this.loadRestaurants();
    }, 'Restaurant availability updated.');
  }

  deleteRestaurant(restaurant: RestaurantResponse): void {
    if (!this.restaurants.some((item) => item.id === restaurant.id)) {
      return;
    }

    if (!confirm(`Delete ${restaurant.name}?`)) {
      return;
    }

    void this.run(async () => {
      const [menu, inventory, orders] = await Promise.all([
        firstValueFrom(this.api.getMenuItems(restaurant.id)),
        firstValueFrom(this.api.getInventory(restaurant.id)),
        firstValueFrom(this.api.getOrders(restaurant.id)),
      ]);

      if (menu.length || inventory.length || orders.length || restaurant.imageObjectPath) {
        throw new Error(
          'Restaurant has related records or an image. Close the restaurant instead.',
        );
      }

      await firstValueFrom(this.api.deleteRestaurant(restaurant.id));

      await this.loadRestaurants();
      await this.loadSelectedRestaurant();
    }, 'Restaurant deleted.');
  }

  private getImageFile(event: Event): File | null {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;

    input.value = '';

    if (!file) {
      return null;
    }

    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.error = 'Select a JPEG, PNG or WebP image.';
      return null;
    }

    if (file.size > 5 * 1024 * 1024) {
      this.error = 'Image size must not exceed 5 MB.';
      return null;
    }

    return file;
  }

  uploadRestaurantImage(id: number, event: Event): void {
    const file = this.getImageFile(event);

    if (!file || !this.restaurants.some((item) => item.id === id)) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.uploadRestaurantImage(id, file));

      await this.loadRestaurants();
    }, 'Restaurant image saved.');
  }

  removeRestaurantImage(id: number): void {
    if (!this.restaurants.some((item) => item.id === id) || !confirm('Remove restaurant image?')) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.deleteRestaurantImage(id));

      await this.loadRestaurants();
    }, 'Restaurant image removed.');
  }

  openCreateMenu(): void {
    this.editingMenuItemId = null;
    this.menuForm = this.emptyMenu();
    this.menuFormVisible = true;
  }

  openEditMenu(item: MenuItemResponse): void {
    this.editingMenuItemId = item.id;

    this.menuForm = {
      name: item.name,
      price: item.price,
      available: item.available,
      foodType: item.foodType,
    };

    this.menuFormVisible = true;
  }

  cancelMenuForm(): void {
    this.menuFormVisible = false;
    this.editingMenuItemId = null;
    this.menuForm = this.emptyMenu();
  }

  saveMenu(): void {
    const restaurantId = this.selectedRestaurantId;
    const id = this.editingMenuItemId;

    const request: MenuItemRequest = {
      ...this.menuForm,
      name: this.menuForm.name.trim(),
      price: Number(this.menuForm.price),
    };

    if (!restaurantId || !this.selectedRestaurant) {
      return;
    }

    if (
      !request.name ||
      !Number.isFinite(request.price) ||
      request.price < 0.01 ||
      request.price > 99999999.99
    ) {
      this.error = 'Enter a valid food name and price.';
      return;
    }

    if (id !== null && !this.menuItems.some((item) => item.id === id)) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(
        id !== null
          ? this.api.updateMenuItem(id, request)
          : this.api.createMenuItem(restaurantId, request),
      );

      this.cancelMenuForm();

      await this.loadSelectedRestaurant();
    }, 'Menu item saved successfully.');
  }

  toggleMenu(item: MenuItemResponse): void {
    if (!this.menuItems.some((menu) => menu.id === item.id)) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(
        this.api.updateMenuItem(item.id, {
          name: item.name,
          price: item.price,
          foodType: item.foodType,
          available: !item.available,
        }),
      );

      await this.loadSelectedRestaurant();
    }, 'Menu availability updated.');
  }

  deleteMenu(item: MenuItemResponse): void {
    if (!this.menuItems.some((menu) => menu.id === item.id)) {
      return;
    }

    if (!confirm(`Delete ${item.name}?`)) {
      return;
    }

    void this.run(async () => {
      const restaurantId = this.selectedRestaurantId!;

      const [inventory, orders] = await Promise.all([
        firstValueFrom(this.api.getInventory(restaurantId)),
        firstValueFrom(this.api.getOrders(restaurantId)),
      ]);

      const hasInventory = inventory.some((stock) => stock.menuItemId === item.id);

      const hasOrders = orders.some((order) =>
        order.items.some((food) => food.menuItemId === item.id),
      );

      if (hasInventory || hasOrders || item.imageUrl) {
        throw new Error('This item has related records or an image. Mark it unavailable instead.');
      }

      await firstValueFrom(this.api.deleteMenuItem(item.id));

      await this.loadSelectedRestaurant();
    }, 'Menu item deleted.');
  }

  uploadMenuImage(id: number, event: Event): void {
    const file = this.getImageFile(event);

    if (!file || !this.menuItems.some((item) => item.id === id)) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.uploadMenuImage(id, file));

      await this.loadSelectedRestaurant();
    }, 'Food image saved.');
  }

  removeMenuImage(id: number): void {
    if (!this.menuItems.some((item) => item.id === id) || !confirm('Remove food image?')) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.deleteMenuImage(id));

      await this.loadSelectedRestaurant();
    }, 'Food image removed.');
  }

  getMenuName(menuItemId: number): string {
    return (
      this.menuItems.find((item) => item.id === menuItemId)?.name ?? `Menu item #${menuItemId}`
    );
  }

  private validQuantity(quantity: number, minimum: number): boolean {
    return Number.isInteger(quantity) && quantity >= minimum && quantity <= 2147483647;
  }

  createInventory(): void {
    const restaurantId = this.selectedRestaurantId;
    const menuItemId = this.inventoryMenuItemId;
    const quantity = Number(this.initialStock);

    if (
      !restaurantId ||
      !menuItemId ||
      !this.validQuantity(quantity, 0) ||
      !this.unregisteredInventoryItems.some((item) => item.id === menuItemId)
    ) {
      this.error = 'Select a menu item and valid initial stock.';
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.createInventory(restaurantId, menuItemId, quantity));

      this.initialStock = 0;

      await this.loadSelectedRestaurant();
    }, 'Inventory created successfully.');
  }

  addStock(item: InventoryResponse): void {
    const quantity = Number(this.stockInputs[item.id]);

    if (!this.validQuantity(quantity, 1) || !this.inventory.some((stock) => stock.id === item.id)) {
      this.error = 'Enter a positive whole-number quantity.';
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.addStock(item.id, quantity));

      await this.loadSelectedRestaurant();
    }, 'Stock added successfully.');
  }

  updateStock(item: InventoryResponse): void {
    const quantity = Number(this.stockInputs[item.id]);

    if (!this.validQuantity(quantity, 0) || !this.inventory.some((stock) => stock.id === item.id)) {
      this.error = 'Enter a valid non-negative quantity.';
      return;
    }

    if (!confirm(`Set available stock to ${quantity}?`)) {
      return;
    }

    void this.run(async () => {
      await firstValueFrom(this.api.updateInventory(item.id, quantity));

      await this.loadSelectedRestaurant();
    }, 'Available stock updated.');
  }

  toggleOrderDetails(id: number): void {
    this.expandedOrderId = this.expandedOrderId === id ? null : id;
  }

  nextStatus(status: OrderStatus): OrderStatus | null {
    switch (status) {
      case 'CONFIRMED':
        return 'PREPARING';

      case 'PREPARING':
        return 'READY';

      case 'READY':
        return 'OUT_FOR_DELIVERY';

      case 'OUT_FOR_DELIVERY':
        return 'DELIVERED';

      default:
        return null;
    }
  }

  nextStatusLabel(status: OrderStatus): string {
    switch (status) {
      case 'CONFIRMED':
        return 'Start Preparing';

      case 'PREPARING':
        return 'Mark Ready';

      case 'READY':
        return 'Mark Out for Delivery';

      case 'OUT_FOR_DELIVERY':
        return 'Mark Delivered';

      default:
        return '';
    }
  }

  updateOrder(order: OrderResponse): void {
    const next = this.nextStatus(order.orderStatus);

    if (
      !next ||
      order.restaurantId !== this.selectedRestaurantId ||
      !this.orders.some((item) => item.orderId === order.orderId)
    ) {
      return;
    }

    if (!confirm(`Update order #${order.orderId} to ${next}?`)) {
      return;
    }

    void this.run(async () => {
      const updated = await firstValueFrom(this.api.updateOrderStatus(order.orderId, next));

      if (updated.orderId !== order.orderId || updated.restaurantId !== this.selectedRestaurantId) {
        throw new Error('Unexpected order response.');
      }

      await this.loadSelectedRestaurant();
    }, 'Order status updated.');
  }

  loadProfile(): void {
    void this.run(async () => {
      const user = await firstValueFrom(this.auth.getUser());

      if (user.id !== this.user?.id) {
        throw new Error('Invalid profile response.');
      }

      this.user = user;
      this.profileName = user.name;

      this.auth.saveUser(user);
    });
  }

  updateProfile(): void {
    const name = this.profileName.trim();

    if (!name || name.length > 100) {
      this.error = 'Enter a valid name.';
      return;
    }

    if (name === this.user?.name) {
      this.error = 'No profile changes to save.';
      return;
    }

    void this.run(async () => {
      const user = await firstValueFrom(this.profileApi.updateProfile({ name }));

      if (user.id !== this.user?.id) {
        throw new Error('Invalid profile response.');
      }

      this.user = user;
      this.profileName = user.name;

      this.auth.saveUser(user);
    }, 'Profile updated successfully.');
  }

  changePassword(): void {
    if (!this.currentPassword || !this.newPassword || !this.confirmPassword) {
      this.error = 'Enter all password fields.';
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.error = 'New passwords do not match.';
      return;
    }

    if (this.currentPassword === this.newPassword) {
      this.error = 'New password must be different.';
      return;
    }

    void this.run(async () => {
      await firstValueFrom(
        this.profileApi.changePassword({
          currentPassword: this.currentPassword,
          newPassword: this.newPassword,
        }),
      );

      this.currentPassword = '';
      this.newPassword = '';
      this.confirmPassword = '';

      this.redirectToLogin();
    });
  }

  logout(): void {
    if (this.busy) {
      return;
    }

    this.busy = true;

    this.auth.logout().subscribe({
      next: () => this.redirectToLogin(),
      error: () => this.redirectToLogin(),
    });
  }
}
