package com.quickbite.order.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "order_saga_reservations",uniqueConstraints = @UniqueConstraint(columnNames = {"order_id", "menuitem_id"}))
public class OrderSagaReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "menuitem_id", nullable = false)
    private Long menuItemId;

    @Column(name = "reservation_id", nullable = false)
    private Long reservationId;

    public OrderSagaReservation() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public void setMenuItemId(Long menuItemId) {
        this.menuItemId = menuItemId;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
    }
}