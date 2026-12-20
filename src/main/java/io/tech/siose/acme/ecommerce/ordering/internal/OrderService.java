package io.tech.siose.acme.ecommerce.ordering.internal;

import io.tech.siose.acme.ecommerce.catalog.Catalog;
import io.tech.siose.acme.ecommerce.catalog.CatalogItem;
import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.ordering.OrderPlaced;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places and reads orders. Placing an order and recording {@link OrderPlaced} in the event
 * publication registry (the outbox) happen in the same transaction: both are stored, or neither.
 */
@Service
public class OrderService {

    static final int MAX_LINES = 50;
    static final int MAX_QUANTITY = 10_000;

    private final OrderRepository orders;
    private final Catalog catalog;
    private final ApplicationEventPublisher events;

    OrderService(OrderRepository orders, Catalog catalog, ApplicationEventPublisher events) {
        this.orders = orders;
        this.catalog = catalog;
        this.events = events;
    }

    @Transactional
    public Order place(Dealer dealer, List<RequestedLine> requested) {
        if (requested == null || requested.isEmpty()) {
            throw new IllegalArgumentException("An order needs at least one line");
        }
        if (requested.size() > MAX_LINES) {
            throw new IllegalArgumentException("An order may have at most " + MAX_LINES + " lines");
        }
        Set<String> seen = new HashSet<>();
        List<OrderLine> lines = requested.stream()
                .map(line -> {
                    if (line.sku() == null || !seen.add(line.sku())) {
                        throw new IllegalArgumentException("Each product may appear only once: " + line.sku());
                    }
                    if (line.quantity() < 1 || line.quantity() > MAX_QUANTITY) {
                        throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
                    }
                    // Another customer's SKU looks exactly like an unknown one: no hint that it exists.
                    CatalogItem item = catalog.find(dealer.customer(), line.sku())
                            .orElseThrow(() -> new IllegalArgumentException("Unknown product: " + line.sku()));
                    BigDecimal lineTotal = item.unitPrice()
                            .multiply(BigDecimal.valueOf(line.quantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return new OrderLine(
                            UUID.randomUUID(), item.sku(), item.name(), line.quantity(), item.unitPrice(), lineTotal);
                })
                .toList();
        BigDecimal total = lines.stream().map(OrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = orders.save(new Order(
                UUID.randomUUID(),
                null,
                dealer.customer(),
                dealer.code(),
                OrderStatus.PLACED,
                Instant.now().truncatedTo(ChronoUnit.MICROS),
                total,
                lines));

        events.publishEvent(toEvent(order));
        return order;
    }

    @Transactional(readOnly = true)
    public List<Order> ordersOf(Dealer dealer) {
        return orders.findByDealerCodeOrderByPlacedAtDesc(dealer.code());
    }

    /** The order, but only if it belongs to this dealer: someone else's order looks like a missing one. */
    @Transactional(readOnly = true)
    public Optional<Order> orderOf(Dealer dealer, UUID orderId) {
        return orders.findById(orderId).filter(order -> order.dealerCode().equals(dealer.code()));
    }

    static OrderPlaced toEvent(Order order) {
        return new OrderPlaced(
                order.id(),
                order.customerCode(),
                order.dealerCode(),
                order.placedAt(),
                order.total(),
                order.lines().stream()
                        .map(line -> new OrderPlaced.Line(
                                line.lineId(), line.sku(), line.quantity(), line.unitPrice(), line.lineTotal()))
                        .toList());
    }

    public record RequestedLine(String sku, int quantity) {}
}
