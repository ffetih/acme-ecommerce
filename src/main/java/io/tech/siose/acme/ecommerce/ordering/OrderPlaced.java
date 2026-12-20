package io.tech.siose.acme.ecommerce.ordering;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published when a dealer places an order: the ordering module's contract with everyone else.
 *
 * <p>Today invoicing listens in-process. Later the same event goes out through Kafka to
 * acme-logistic (which plans the delivery) and to acme-reporting's loader (which fills
 * {@code order_line_fact}); {@code lineId} is the key that ties those together.
 */
public record OrderPlaced(
        UUID orderId, String customerCode, String dealerCode, Instant placedAt, BigDecimal total, List<Line> lines) {

    public record Line(UUID lineId, String sku, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
}
