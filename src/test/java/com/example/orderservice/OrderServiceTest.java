package com.example.orderservice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderServiceTest {

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService();
    }

    @Test
    void getAllOrders_initiallyEmpty() {
        List<Order> orders = orderService.getAllOrders();
        assertThat(orders).isEmpty();
    }

    @Test
    void createOrder_assignsIdAndStatus() {
        Order order = new Order(null, "Alice", "Widget", 3, new BigDecimal("29.97"), null);

        Order created = orderService.createOrder(order);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getStatus()).isEqualTo("CREATED");
    }

    @Test
    void createOrder_addsToList() {
        Order order = new Order(null, "Bob", "Gadget", 1, new BigDecimal("9.99"), null);
        orderService.createOrder(order);

        assertThat(orderService.getAllOrders()).hasSize(1);
    }

    @Test
    void getOrderById_existingOrder() {
        Order order = new Order(null, "Carol", "Sprocket", 5, new BigDecimal("49.95"), null);
        Order created = orderService.createOrder(order);

        Optional<Order> found = orderService.getOrderById(created.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getCustomerName()).isEqualTo("Carol");
    }

    @Test
    void getOrderById_notFound() {
        Optional<Order> found = orderService.getOrderById("nonexistent");
        assertThat(found).isEmpty();
    }

    @Test
    void searchByCustomerName_matchesPartialIgnoreCase() {
        orderService.createOrder(new Order(null, "Alice Smith", "Widget", 1, BigDecimal.ONE, null));
        orderService.createOrder(new Order(null, "Bob Jones", "Gadget", 1, BigDecimal.TEN, null));

        List<Order> results = orderService.searchByCustomerName("alice");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCustomerName()).isEqualTo("Alice Smith");
    }

    @Test
    void searchByCustomerName_noMatch() {
        orderService.createOrder(new Order(null, "Alice", "Widget", 1, BigDecimal.ONE, null));

        List<Order> results = orderService.searchByCustomerName("Zara");

        assertThat(results).isEmpty();
    }

    @Test
    void calculateTotal_basic() {
        BigDecimal total = orderService.calculateTotal(3, new BigDecimal("10.00"));
        assertThat(total).isEqualByComparingTo(new BigDecimal("30.00"));
    }

    @Test
    void calculateTotal_zeroQuantity() {
        BigDecimal total = orderService.calculateTotal(0, new BigDecimal("10.00"));
        assertThat(total).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
