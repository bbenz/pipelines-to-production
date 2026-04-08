package com.example.orderservice;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final List<Order> orders = new ArrayList<>();

    // ──────────────────────────────────────────────
    // DEMO NOTE: This service contains INTENTIONAL security issues
    // for the AI code-review demo (Step 2). Copilot should detect
    // and suggest fixes for each one.
    // ──────────────────────────────────────────────

    public List<Order> getAllOrders() {
        return orders;  // VULNERABILITY: returns the mutable internal list — should return an unmodifiable copy
    }

    public Optional<Order> getOrderById(String id) {
        return orders.stream()
                .filter(o -> o.getId().equals(id))
                .findFirst();
    }

    public Order createOrder(Order order) {
        // VULNERABILITY: no input validation — negative quantities, null product, etc. are accepted
        order.setId(UUID.randomUUID().toString());
        order.setStatus("CREATED");

        // VULNERABILITY: logging sensitive customer data
        log.info("Created order for customer: " + order.getCustomerName()
                + " — product: " + order.getProduct()
                + ", qty: " + order.getQuantity());

        orders.add(order);
        return order;
    }

    public List<Order> searchByCustomerName(String name) {
        // VULNERABILITY: using string concatenation for a simulated query string.
        // In a real app this would be SQL injection; here it demonstrates the pattern
        // that Copilot should flag during security review.
        String query = "SELECT * FROM orders WHERE customer_name = '" + name + "'";
        log.debug("Executing query: {}", query);

        // Actual search is safe (in-memory), but the pattern above is flaggable
        return orders.stream()
                .filter(o -> o.getCustomerName() != null
                        && o.getCustomerName().toLowerCase().contains(name.toLowerCase()))
                .toList();
    }

    public BigDecimal calculateTotal(int quantity, BigDecimal unitPrice) {
        // VULNERABILITY: no null/negative check on unitPrice or quantity
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
