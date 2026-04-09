package com.example.orderservice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    // ── Edge case tests ────────────────────────────────────────

    @Test
    void searchByCustomerName_nullName_throwsException() {
        orderService.createOrder(new Order(null, "Alice", "Widget", 1, BigDecimal.ONE, null));

        assertThatThrownBy(() -> orderService.searchByCustomerName(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void searchByCustomerName_orderWithNullCustomerName_skipsIt() {
        orderService.createOrder(new Order(null, null, "Widget", 1, BigDecimal.ONE, null));
        orderService.createOrder(new Order(null, "Bob", "Gadget", 1, BigDecimal.TEN, null));

        List<Order> results = orderService.searchByCustomerName("Bob");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getProduct()).isEqualTo("Gadget");
    }

    @Test
    void calculateTotal_negativeQuantity_returnsNegative() {
        BigDecimal total = orderService.calculateTotal(-2, new BigDecimal("10.00"));
        assertThat(total).isEqualByComparingTo(new BigDecimal("-20.00"));
    }

    @Test
    void calculateTotal_nullUnitPrice_throwsException() {
        assertThatThrownBy(() -> orderService.calculateTotal(1, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void createOrder_nullCustomerName_stillCreates() {
        Order order = new Order(null, null, "Widget", 1, BigDecimal.ONE, null);
        Order created = orderService.createOrder(order);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getCustomerName()).isNull();
    }

    @Test
    void createOrder_negativeQuantity_stillCreates() {
        Order order = new Order(null, "Alice", "Widget", -5, BigDecimal.ONE, null);
        Order created = orderService.createOrder(order);

        assertThat(created.getQuantity()).isEqualTo(-5);
    }

    @Test
    void concurrentOrderCreation_allOrdersCreated() throws Exception {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<Order>> futures = new CopyOnWriteArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() ->
                    orderService.createOrder(new Order(null, "Customer-" + idx, "Product", 1, BigDecimal.ONE, null))
            ));
        }

        executor.shutdown();
        for (Future<Order> f : futures) {
            Order result = f.get();
            assertThat(result.getId()).isNotNull();
        }

        // All orders should have unique IDs
        List<String> ids = orderService.getAllOrders().stream()
                .map(Order::getId)
                .toList();
        assertThat(ids).doesNotHaveDuplicates();
    }
}
