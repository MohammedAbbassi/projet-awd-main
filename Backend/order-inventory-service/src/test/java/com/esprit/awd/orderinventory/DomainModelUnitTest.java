package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelUnitTest {

    @Test
    void orderAndOrderItemsCalculateTotalsAndValidateQuantities() {
        Inventory inv1 = new Inventory(1L, 1L, 20, 5, new BigDecimal("25.50"));
        Inventory inv2 = new Inventory(2L, 1L, 10, 2, new BigDecimal("40.00"));

        Order order = Order.createOrder("ORD-TEST-001", 1L, 7L, "Test");
        OrderItem item1 = new OrderItem(inv1, "Produit A", 2, new BigDecimal("25.50"));
        OrderItem item2 = new OrderItem(inv2, "Produit B", 3, new BigDecimal("40.00"));

        order.addItem(item1);
        order.addItem(item2);

        assertThat(item1.calculateSubtotal()).isEqualByComparingTo("51.00");
        assertThat(item1.getSubtotal()).isEqualByComparingTo("51.00");
        assertThat(item2.calculateSubtotal()).isEqualByComparingTo("120.00");
        assertThat(order.calculateTotal()).isEqualByComparingTo("171.00");
        assertThat(item1.checkInventoryAvailability(2)).isTrue();
        assertThat(item1.checkInventoryAvailability(25)).isFalse();

        item1.updateQuantity(4);
        assertThat(item1.getSubtotal()).isEqualByComparingTo("102.00");
        assertThat(order.calculateTotal()).isEqualByComparingTo("222.00");

        assertThatThrownBy(() -> item1.updateQuantity(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void inventoryManagesReservationsPreventsNegativeStockAndDetectsLowStock() {
        Inventory inventory = new Inventory(10L, 1L, 6, 5, new BigDecimal("15.00"));

        assertThat(inventory.checkAvailability(6)).isTrue();
        assertThat(inventory.checkAvailability(7)).isFalse();
        assertThat(inventory.checkLowStock()).isFalse();
        assertThat(inventory.getTotalQuantity()).isEqualTo(6);

        inventory.reserveQuantity(2);
        assertThat(inventory.getQuantityAvailable()).isEqualTo(4);
        assertThat(inventory.getQuantityReserved()).isEqualTo(2);
        assertThat(inventory.getTotalQuantity()).isEqualTo(6);
        assertThat(inventory.checkLowStock()).isTrue();

        inventory.releaseReservedQuantity(1);
        assertThat(inventory.getQuantityAvailable()).isEqualTo(5);
        assertThat(inventory.getQuantityReserved()).isEqualTo(1);

        inventory.commitReservedQuantity(1);
        assertThat(inventory.getQuantityReserved()).isEqualTo(0);
        assertThat(inventory.getTotalQuantity()).isEqualTo(5);

        assertThatThrownBy(() -> inventory.decrementStock(6))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> inventory.updateStock(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statusTransitionsAndDeliveryHelpersWorkAsExpected() {
        assertThat(OrderStatus.PENDING.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.PENDING)).isFalse();
        assertThat(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.CONFIRMED)).isFalse();

        assertThat(DeliveryStatus.PENDING.canTransitionTo(DeliveryStatus.IN_TRANSIT)).isTrue();
        assertThat(DeliveryStatus.DELIVERED.canTransitionTo(DeliveryStatus.PENDING)).isFalse();
        assertThat(DeliveryStatus.DELIVERED.canTransitionTo(DeliveryStatus.RETURNED)).isTrue();

        Delivery delivery = Delivery.createDelivery("10 Rue Liberte", "Tunis", "Tunisie", "Aramex", "TRK-12345678");
        assertThat(delivery.trackDelivery()).isEqualTo("TRK-12345678 [PENDING]");
        assertThat(delivery.getEstimatedDeliveryDate()).isNotNull();
        delivery.updateDeliveryStatus(DeliveryStatus.DELIVERED);
        assertThat(delivery.getDeliveredAt()).isNotNull();
        assertThat(delivery.trackDelivery()).isEqualTo("TRK-12345678 [DELIVERED]");
    }
}
