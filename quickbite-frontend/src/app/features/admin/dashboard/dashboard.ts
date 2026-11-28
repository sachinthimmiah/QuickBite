import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { Auth, UserResponse } from '../../../core/services/auth';

import {
  AdminApi,
  AdminUserResponse,
  AdminRefundResponse,
  AdminRestaurantRequest,
  AdminMenuItem,
  AdminMenuRequest,
  AdminInventoryResponse,
  DltEventResponse,
  UserRole,
} from '../../../core/services/admin-api';

import { RestaurantResponse } from '../../../core/services/restaurant';

import { OrderResponse, OrderStatus } from '../../../core/services/order';

import { PaymentResponse } from '../../../core/services/payment';

type AdminSection =
  | 'overview'
  | 'users'
  | 'restaurants'
  | 'menu'
  | 'inventory'
  | 'orders'
  | 'payments'
  | 'refunds'
  | 'notifications'
  | 'analytics'
  | 'profile';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit {
  private auth = inject(Auth);
  private api = inject(AdminApi);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  user: UserResponse | null = null;

  section: AdminSection = 'overview';

  navigation: {
    key: AdminSection;
    label: string;
    icon: string;
  }[] = [
    { key: 'overview', label: 'Overview', icon: '▦' },
    { key: 'users', label: 'Users', icon: '♙' },
    { key: 'restaurants', label: 'Restaurants', icon: '▤' },
    { key: 'menu', label: 'Menu Items', icon: '☷' },
    { key: 'inventory', label: 'Inventory', icon: '▣' },
    { key: 'orders', label: 'Orders', icon: '▧' },
    { key: 'payments', label: 'Payments', icon: '₹' },
    { key: 'refunds', label: 'Refunds', icon: '↶' },
    { key: 'notifications', label: 'Notifications', icon: '♢' },
    { key: 'analytics', label: 'Analytics', icon: '▥' },
    { key: 'profile', label: 'Profile', icon: '⚙' },
  ];

  users: AdminUserResponse[] = [];
  restaurants: RestaurantResponse[] = [];
  menuItems: AdminMenuItem[] = [];
  inventory: AdminInventoryResponse[] = [];
  orders: OrderResponse[] = [];
  payments: PaymentResponse[] = [];
  refunds: AdminRefundResponse[] = [];
  dltEvents: DltEventResponse[] = [];
  stuckEvents: DltEventResponse[] = [];

  loading = false;
  error = '';
  message = '';
  dataReady = false;

  userSearch = '';
  roleFilter = 'ALL';

  restaurantSearch = '';
  restaurantFilter = 'ALL';

  menuSearch = '';
  menuFilter = 'ALL';

  inventoryFilter = 'ALL';

  orderSearch = '';
  orderFilter = 'ALL';

  paymentSearch = '';
  paymentFilter = 'ALL';

  refundSearch = '';
  refundFilter = 'ALL';

  dltSearch = '';
  dltFilter = 'ALL';

  selectedRestaurantId: number | null = null;

  expandedOrderId: number | null = null;
  expandedPaymentId: number | null = null;
  expandedRefundId: number | null = null;
  expandedDltId: number | null = null;

  selectedRoles: Record<number, UserRole> = {};

  editingRestaurantId: number | null = null;
  editingMenuId: number | null = null;

  showMenuForm = false;

  restaurantForm: AdminRestaurantRequest = {
    name: '',
    address: '',
    discription: '',
    available: true,
    foodType: null,
    category: '',
  };

  menuForm: AdminMenuRequest = {
    name: '',
    price: 0,
    available: true,
    foodType: null,
  };

  profileName = '';
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';

  roles: UserRole[] = ['USER', 'RESTAURANT_OWNER', 'ADMIN'];

  orderStatuses: OrderStatus[] = [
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

  paymentStatuses = ['CREATED', 'PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'];

  dltStatuses = ['PENDING', 'REPLAYING', 'REPLAYED', 'REPLAY_FAILED', 'REPLAY_UNKNOWN'];

  ngOnInit(): void {
    this.user = this.auth.getSavedUser();

    if (!this.validSession()) {
      this.redirectToLogin();
      return;
    }

    this.profileName = this.user?.name ?? '';

    void this.refreshAll();
  }

  private validSession(): boolean {
    const savedUser = this.auth.getSavedUser();

    return (
      !!this.user &&
      !!savedUser &&
      savedUser.id === this.user.id &&
      !!this.auth.getToken() &&
      !this.auth.isTokenexpired() &&
      this.auth.getRole() === 'ADMIN'
    );
  }

  private redirectToLogin(): void {
    this.dataReady = false;

    this.users = [];
    this.restaurants = [];
    this.menuItems = [];
    this.inventory = [];
    this.orders = [];
    this.payments = [];
    this.refunds = [];
    this.dltEvents = [];
    this.stuckEvents = [];

    this.user = null;

    this.auth.clearsession();

    void this.router.navigate(['/login']);
  }

  private async run(action: () => Promise<void>, successMessage = ''): Promise<void> {
    if (this.loading) {
      return;
    }

    if (!this.validSession()) {
      this.redirectToLogin();
      return;
    }

    this.loading = true;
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
      if (!this.validSession() || error?.status === 401) {
        this.redirectToLogin();
      } else if (error?.status === 403) {
        this.error = 'You are not authorized to perform this action.';
      } else if (error?.status === 429) {
        this.error = 'Too many requests. Please wait and try again.';
      } else if (error?.status === 503) {
        this.error = 'A backend service is temporarily unavailable.';
      } else {
        this.error =
          error?.error?.message ||
          (typeof error?.error === 'string' ? error.error : '') ||
          error?.message ||
          'Something went wrong.';
      }
    } finally {
      this.loading = false;
      this.cdr.detectChanges();
    }
  }

  get sectionTitle(): string {
    return this.navigation.find((item) => item.key === this.section)?.label ?? 'Overview';
  }

  async navigate(section: AdminSection): Promise<void> {
    if (this.loading) {
      return;
    }

    if (!this.validSession()) {
      this.redirectToLogin();
      return;
    }

    this.section = section;
    this.error = '';
    this.message = '';

    if (section === 'menu' || section === 'inventory') {
      await this.run(async () => {
        await this.loadRestaurantData();
      });
    }

    if (section === 'profile') {
      await this.refreshProfile();
    }
  }

  async refreshAll(): Promise<void> {
    await this.run(async () => {
      this.dataReady = false;

      const results = await Promise.all([
        firstValueFrom(this.api.getAllUsers()),
        firstValueFrom(this.api.getAllRestaurants()),
        firstValueFrom(this.api.getAllOrders()),
        firstValueFrom(this.api.getAllPayments()),
        firstValueFrom(this.api.getAllRefunds()),
        firstValueFrom(this.api.getDltEvents()),
        firstValueFrom(this.api.getStuckDltEvents()),
      ]);

      if (!this.validSession()) {
        return;
      }

      this.users = results[0];
      this.restaurants = results[1];
      this.orders = results[2];
      this.payments = results[3];
      this.refunds = results[4];

      this.dltEvents = results[5].sort((a, b) => b.id - a.id);

      this.stuckEvents = results[6];

      this.selectedRoles = {};

      for (const user of this.users) {
        this.selectedRoles[user.id] = user.role;
      }

      if (!this.restaurants.some((restaurant) => restaurant.id === this.selectedRestaurantId)) {
        this.selectedRestaurantId = this.restaurants[0]?.id ?? null;
      }

      this.dataReady = true;

      if (this.section === 'menu' || this.section === 'inventory') {
        await this.loadRestaurantData();
      }
    });
  }

  async refreshCurrentSection(): Promise<void> {
    if (this.section === 'profile') {
      await this.refreshProfile();
    } else {
      await this.refreshAll();
    }
  }

  private matchesSearch(search: string, ...values: unknown[]): boolean {
    const query = search.trim().toLowerCase();

    return (
      !query ||
      values.some((value) =>
        String(value ?? '')
          .toLowerCase()
          .includes(query),
      )
    );
  }

  get filteredUsers(): AdminUserResponse[] {
    return this.users.filter(
      (user) =>
        (this.roleFilter === 'ALL' || user.role === this.roleFilter) &&
        this.matchesSearch(this.userSearch, user.id, user.name, user.email, user.role),
    );
  }

  get filteredRestaurants(): RestaurantResponse[] {
    return this.restaurants.filter(
      (restaurant) =>
        (this.restaurantFilter === 'ALL' ||
          (this.restaurantFilter === 'OPEN' ? restaurant.available : !restaurant.available)) &&
        this.matchesSearch(
          this.restaurantSearch,
          restaurant.id,
          restaurant.name,
          restaurant.address,
          restaurant.category,
          this.userName(restaurant.ownerId),
        ),
    );
  }

  get filteredMenuItems(): AdminMenuItem[] {
    return this.menuItems.filter(
      (item) =>
        (this.menuFilter === 'ALL' ||
          (this.menuFilter === 'AVAILABLE' ? item.available : !item.available)) &&
        this.matchesSearch(this.menuSearch, item.id, item.name, item.foodType),
    );
  }

  get filteredInventory(): AdminInventoryResponse[] {
    return this.inventory.filter((item) => {
      if (this.inventoryFilter === 'LOW') {
        return item.availableQuantity > 0 && item.availableQuantity <= 5;
      }

      if (this.inventoryFilter === 'OUT') {
        return item.availableQuantity === 0;
      }

      if (this.inventoryFilter === 'RESERVED') {
        return item.reservedQuantity > 0;
      }

      return true;
    });
  }

  get filteredOrders(): OrderResponse[] {
    return this.orders.filter(
      (order) =>
        (this.orderFilter === 'ALL' || order.orderStatus === this.orderFilter) &&
        this.matchesSearch(
          this.orderSearch,
          order.orderId,
          order.userId,
          order.restaurantId,
          this.userName(order.userId),
          this.restaurantName(order.restaurantId),
        ),
    );
  }

  get filteredPayments(): PaymentResponse[] {
    return this.payments.filter(
      (payment) =>
        (this.paymentFilter === 'ALL' || payment.status === this.paymentFilter) &&
        this.matchesSearch(
          this.paymentSearch,
          payment.id,
          payment.orderId,
          payment.userId,
          payment.razorpayPaymentId,
          this.userName(payment.userId),
        ),
    );
  }

  get refundStatuses(): string[] {
    return [...new Set(this.refunds.map((refund) => refund.status))];
  }

  get filteredRefunds(): AdminRefundResponse[] {
    return this.refunds.filter(
      (refund) =>
        (this.refundFilter === 'ALL' || refund.status === this.refundFilter) &&
        this.matchesSearch(
          this.refundSearch,
          refund.id,
          refund.paymentId,
          refund.orderId,
          refund.razorpayRefundId,
          refund.refundRequestId,
        ),
    );
  }

  get filteredDltEvents(): DltEventResponse[] {
    return this.dltEvents.filter(
      (event) =>
        (this.dltFilter === 'ALL' ||
          (this.dltFilter === 'STUCK'
            ? this.isStuck(event.id)
            : event.status === this.dltFilter)) &&
        this.matchesSearch(
          this.dltSearch,
          event.id,
          event.orderId,
          event.eventType,
          event.failureReason,
        ),
    );
  }

  userName(id: number | null | undefined): string {
    if (id == null) {
      return 'Not assigned';
    }

    return this.users.find((user) => user.id === id)?.name ?? `User #${id}`;
  }

  restaurantName(id: number): string {
    return this.restaurants.find((restaurant) => restaurant.id === id)?.name ?? `Restaurant #${id}`;
  }

  menuItemName(id: number): string {
    return this.menuItems.find((item) => item.id === id)?.name ?? `Menu Item #${id}`;
  }

  roleLabel(role: string): string {
    if (role === 'USER') {
      return 'Customer';
    }

    if (role === 'RESTAURANT_OWNER') {
      return 'Restaurant Owner';
    }

    if (role === 'ADMIN') {
      return 'Administrator';
    }

    return role;
  }

  statusLabel(status: string): string {
    return status.replace(/_/g, ' ');
  }

  statusClass(status: string): string {
    if (['SUCCESS', 'DELIVERED', 'PROCESSED', 'REPLAYED', 'OPEN', 'AVAILABLE'].includes(status)) {
      return 'status-green';
    }

    if (
      [
        'PENDING',
        'CREATED',
        'PROCESSING',
        'REPLAYING',
        'CONFIRMING',
        'CANCELLING',
        'PREPARING',
      ].includes(status)
    ) {
      return 'status-yellow';
    }

    if (
      ['FAILED', 'CANCELLED', 'REPLAY_FAILED', 'REPLAY_UNKNOWN', 'CLOSED', 'UNAVAILABLE'].includes(
        status,
      )
    ) {
      return 'status-red';
    }

    return 'status-blue';
  }

  get customerCount(): number {
    return this.users.filter((user) => user.role === 'USER').length;
  }

  get ownerCount(): number {
    return this.users.filter((user) => user.role === 'RESTAURANT_OWNER').length;
  }

  get adminCount(): number {
    return this.users.filter((user) => user.role === 'ADMIN').length;
  }

  get openRestaurantCount(): number {
    return this.restaurants.filter((restaurant) => restaurant.available).length;
  }

  get deliveredOrders(): OrderResponse[] {
    return this.orders.filter((order) => order.orderStatus === 'DELIVERED');
  }

  get cancelledOrderCount(): number {
    return this.orders.filter((order) => order.orderStatus === 'CANCELLED').length;
  }

  get activeOrderCount(): number {
    return this.orders.filter((order) =>
      ['CONFIRMING', 'CONFIRMED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY', 'CANCELLING'].includes(
        order.orderStatus,
      ),
    ).length;
  }

  get pendingOrderCount(): number {
    return this.orders.filter((order) => order.orderStatus === 'PENDING').length;
  }

  get successfulPaymentCount(): number {
    return this.payments.filter((payment) => payment.status === 'SUCCESS').length;
  }

  get grossCapturedAmount(): number {
    return this.payments
      .filter((payment) => payment.status === 'SUCCESS' || payment.status === 'REFUNDED')
      .reduce((total, payment) => total + Number(payment.amount), 0);
  }

  get successfulPaymentAmount(): number {
    return this.payments
      .filter((payment) => payment.status === 'SUCCESS')
      .reduce((total, payment) => total + Number(payment.amount), 0);
  }

  get totalRefundAmount(): number {
    return this.refunds
      .filter((refund) => refund.status === 'PROCESSED')
      .reduce((total, refund) => total + Number(refund.amount), 0);
  }

  get completedOrderValue(): number {
    return this.deliveredOrders.reduce((total, order) => total + Number(order.totalAmount), 0);
  }

  get averageOrderValue(): number {
    return this.deliveredOrders.length ? this.completedOrderValue / this.deliveredOrders.length : 0;
  }

  get pendingDltCount(): number {
    return this.dltEvents.filter((event) => event.status === 'PENDING').length;
  }

  get replayedDltCount(): number {
    return this.dltEvents.filter((event) => event.status === 'REPLAYED').length;
  }

  get lowStockCount(): number {
    return this.inventory.filter(
      (item) => item.availableQuantity > 0 && item.availableQuantity <= 5,
    ).length;
  }

  get outOfStockCount(): number {
    return this.inventory.filter((item) => item.availableQuantity === 0).length;
  }

  get orderStatistics() {
    return this.orderStatuses.map((status) => {
      const count = this.orders.filter((order) => order.orderStatus === status).length;

      return {
        status,
        count,
        percentage: this.orders.length ? (count / this.orders.length) * 100 : 0,
      };
    });
  }

  get restaurantStatistics() {
    return this.restaurants
      .map((restaurant) => {
        const orders = this.orders.filter((order) => order.restaurantId === restaurant.id);

        const completed = orders.filter((order) => order.orderStatus === 'DELIVERED');

        return {
          id: restaurant.id,
          name: restaurant.name,
          orders: orders.length,
          completed: completed.length,
          cancelled: orders.filter((order) => order.orderStatus === 'CANCELLED').length,
          sales: completed.reduce((total, order) => total + Number(order.totalAmount), 0),
        };
      })
      .sort((a, b) => b.sales - a.sales);
  }

  async updateUserRole(user: AdminUserResponse): Promise<void> {
    const role = this.selectedRoles[user.id];

    if (!role || role === user.role) {
      return;
    }

    if (user.id === this.user?.id) {
      this.error = 'You cannot change your own role.';
      return;
    }

    if (!this.roles.includes(role)) {
      this.error = 'Invalid user role.';
      return;
    }

    if (!window.confirm(`Change ${user.name}'s role to ${this.roleLabel(role)}?`)) {
      this.selectedRoles[user.id] = user.role;
      return;
    }

    await this.run(async () => {
      await firstValueFrom(this.api.updateUserRole(user.id, role));

      this.users = await firstValueFrom(this.api.getAllUsers());

      for (const updatedUser of this.users) {
        this.selectedRoles[updatedUser.id] = updatedUser.role;
      }
    }, 'User role updated successfully.');
  }

  editRestaurant(restaurant: RestaurantResponse): void {
    this.editingRestaurantId = restaurant.id;

    this.restaurantForm = {
      name: restaurant.name,
      address: restaurant.address,
      discription: restaurant.discription,
      available: restaurant.available,
      foodType: restaurant.foodType,
      category: restaurant.category,
    };

    this.error = '';
    this.message = '';
  }

  cancelRestaurantEdit(): void {
    this.editingRestaurantId = null;
  }

  async saveRestaurant(): Promise<void> {
    const id = this.editingRestaurantId;

    if (id === null) {
      return;
    }

    const name = this.restaurantForm.name.trim();
    const address = this.restaurantForm.address.trim();

    if (!name || !address || name.length > 100) {
      this.error = 'Enter a valid restaurant name and address.';
      return;
    }

    const request = {
      ...this.restaurantForm,
      name,
      address,
    };

    await this.run(async () => {
      await firstValueFrom(this.api.updateRestaurant(id, request));

      this.restaurants = await firstValueFrom(this.api.getAllRestaurants());

      this.cancelRestaurantEdit();
    }, 'Restaurant updated successfully.');
  }

  async toggleRestaurant(restaurant: RestaurantResponse): Promise<void> {
    const available = !restaurant.available;

    if (!window.confirm(`${available ? 'Open' : 'Close'} ${restaurant.name}?`)) {
      return;
    }

    await this.run(async () => {
      const latest = await firstValueFrom(this.api.getAllRestaurants());

      const current = latest.find((item) => item.id === restaurant.id);

      if (!current) {
        throw new Error('Restaurant no longer exists.');
      }

      await firstValueFrom(
        this.api.updateRestaurant(current.id, {
          name: current.name,
          address: current.address,
          discription: current.discription,
          available,
          foodType: current.foodType,
          category: current.category,
        }),
      );

      this.restaurants = await firstValueFrom(this.api.getAllRestaurants());
    }, 'Restaurant availability updated.');
  }

  async changeRestaurant(): Promise<void> {
    this.cancelMenuEdit();

    await this.run(async () => {
      await this.loadRestaurantData();
    });
  }

  private async loadRestaurantData(): Promise<void> {
    this.menuItems = [];
    this.inventory = [];

    const id = this.selectedRestaurantId;

    if (id === null) {
      return;
    }

    const [menu, inventory] = await Promise.all([
      firstValueFrom(this.api.getMenuItems(id)),

      firstValueFrom(this.api.getInventory(id)),
    ]);

    if (!this.validSession()) {
      return;
    }

    this.menuItems = menu.filter((item) => item.restaurantId === id);

    this.inventory = inventory.filter((item) => item.restaurantId === id);
  }

  startMenuCreate(): void {
    this.editingMenuId = null;
    this.showMenuForm = true;

    this.menuForm = {
      name: '',
      price: 0,
      available: true,
      foodType: null,
    };
  }

  editMenuItem(item: AdminMenuItem): void {
    this.editingMenuId = item.id;
    this.showMenuForm = true;

    this.menuForm = {
      name: item.name,
      price: item.price,
      available: item.available,
      foodType: item.foodType,
    };
  }

  cancelMenuEdit(): void {
    this.editingMenuId = null;
    this.showMenuForm = false;
  }

  async saveMenuItem(): Promise<void> {
    const restaurantId = this.selectedRestaurantId;
    const menuId = this.editingMenuId;

    if (restaurantId === null) {
      return;
    }

    const name = this.menuForm.name.trim();
    const price = Number(this.menuForm.price);

    if (!name || !Number.isFinite(price) || price < 0.01 || price > 99999999.99) {
      this.error = 'Enter a valid item name and price.';
      return;
    }

    const request = {
      ...this.menuForm,
      name,
      price,
    };

    await this.run(async () => {
      if (menuId !== null) {
        await firstValueFrom(this.api.updateMenuItem(menuId, request));
      } else {
        await firstValueFrom(this.api.createMenuItem(restaurantId, request));
      }

      await this.loadRestaurantData();

      this.cancelMenuEdit();
    }, 'Menu item saved successfully.');
  }

  async toggleMenuItem(item: AdminMenuItem): Promise<void> {
    if (!window.confirm(`Change availability of ${item.name}?`)) {
      return;
    }

    await this.run(async () => {
      const latest = await firstValueFrom(this.api.getMenuItems(item.restaurantId));

      const current = latest.find((menu) => menu.id === item.id);

      if (!current) {
        throw new Error('Menu item no longer exists.');
      }

      await firstValueFrom(
        this.api.updateMenuItem(current.id, {
          name: current.name,
          price: current.price,
          available: !current.available,
          foodType: current.foodType,
        }),
      );

      await this.loadRestaurantData();
    }, 'Menu item availability updated.');
  }

  toggleOrderDetails(id: number): void {
    this.expandedOrderId = this.expandedOrderId === id ? null : id;
  }

  togglePaymentDetails(id: number): void {
    this.expandedPaymentId = this.expandedPaymentId === id ? null : id;
  }

  toggleRefundDetails(id: number): void {
    this.expandedRefundId = this.expandedRefundId === id ? null : id;
  }

  toggleDltDetails(id: number): void {
    this.expandedDltId = this.expandedDltId === id ? null : id;
  }

  nextOrderStatus(status: OrderStatus): OrderStatus | null {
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

  async advanceOrder(order: OrderResponse): Promise<void> {
    const next = this.nextOrderStatus(order.orderStatus);

    if (!next) {
      return;
    }

    if (!window.confirm(`Update order #${order.orderId} to ${this.statusLabel(next)}?`)) {
      return;
    }

    await this.run(async () => {
      const latest = await firstValueFrom(this.api.getAllOrders());

      const current = latest.find((item) => item.orderId === order.orderId);

      if (!current || current.orderStatus !== order.orderStatus) {
        this.orders = latest;

        throw new Error('Order status has changed. Review the latest status.');
      }

      await firstValueFrom(this.api.updateOrderStatus(order.orderId, next));

      this.orders = await firstValueFrom(this.api.getAllOrders());
    }, 'Order status updated successfully.');
  }

  isStuck(id: number): boolean {
    return this.stuckEvents.some((event) => event.id === id);
  }

  private async loadDltEvents(): Promise<void> {
    const [events, stuck] = await Promise.all([
      firstValueFrom(this.api.getDltEvents()),

      firstValueFrom(this.api.getStuckDltEvents()),
    ]);

    this.dltEvents = events.sort((a, b) => b.id - a.id);

    this.stuckEvents = stuck;
  }

  async replayEvent(event: DltEventResponse): Promise<void> {
    if (event.status !== 'PENDING') {
      return;
    }

    if (!window.confirm(`Replay event #${event.id}? This may resend a notification.`)) {
      return;
    }

    await this.run(async () => {
      try {
        await firstValueFrom(this.api.replayDltEvent(event.id));
      } finally {
        await this.loadDltEvents();
      }
    }, 'Event replay request completed. Verify notification delivery separately.');
  }

  async markEventUnknown(event: DltEventResponse): Promise<void> {
    if (event.status !== 'REPLAYING' || !this.isStuck(event.id)) {
      return;
    }

    if (!window.confirm(`Mark stuck event #${event.id} as REPLAY_UNKNOWN?`)) {
      return;
    }

    await this.run(async () => {
      try {
        await firstValueFrom(this.api.markDltEventUnknown(event.id));
      } finally {
        await this.loadDltEvents();
      }
    }, 'Event marked as unknown.');
  }

  formatPayload(payload: string): string {
    try {
      return JSON.stringify(JSON.parse(payload), null, 2);
    } catch {
      return payload;
    }
  }

  async refreshProfile(): Promise<void> {
    await this.run(async () => {
      const user = await firstValueFrom(this.auth.getUser());

      if (user.id !== this.user?.id) {
        this.redirectToLogin();
        return;
      }

      this.user = user;
      this.profileName = user.name;

      this.auth.saveUser(user);
    });
  }

  async updateProfile(): Promise<void> {
    const name = this.profileName.trim();

    if (!name || name.length > 100) {
      this.error = 'Enter a valid name.';
      return;
    }

    await this.run(async () => {
      const user = await firstValueFrom(this.api.updateProfile(name));

      if (user.id !== this.user?.id) {
        this.redirectToLogin();
        return;
      }

      this.user = user;

      this.auth.saveUser(user);

      this.users = this.users.map((item) =>
        item.id === user.id ? { ...item, name: user.name } : item,
      );
    }, 'Profile updated successfully.');
  }

  async changePassword(): Promise<void> {
    if (!this.currentPassword || !this.newPassword || !this.confirmPassword) {
      this.error = 'Complete all password fields.';
      return;
    }

    if (this.newPassword.length < 8) {
      this.error = 'New password must contain at least 8 characters.';
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.error = 'Passwords do not match.';
      return;
    }

    if (this.currentPassword === this.newPassword) {
      this.error = 'New password must be different.';
      return;
    }

    await this.run(async () => {
      await firstValueFrom(this.api.changePassword(this.currentPassword, this.newPassword));

      this.currentPassword = '';
      this.newPassword = '';
      this.confirmPassword = '';

      window.alert('Password changed successfully. Please log in again.');

      this.redirectToLogin();
    });
  }

  logout(): void {
    if (this.loading) {
      return;
    }

    this.loading = true;

    this.auth.logout().subscribe({
      next: () => {
        this.redirectToLogin();
      },

      error: () => {
        this.redirectToLogin();
      },

      complete: () => {
        this.redirectToLogin();
      },
    });
  }
}
