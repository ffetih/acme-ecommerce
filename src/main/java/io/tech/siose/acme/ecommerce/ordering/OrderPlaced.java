package io.tech.siose.acme.ecommerce.ordering;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

/**
 * Published when a dealer places an order: the ordering module's contract with everyone else.
 *
 * <p>Invoicing listens in-process. The same event also leaves the application: it is
 * {@link Externalized externalized} to the Kafka topic {@value #TOPIC}, keyed by the order id, so all
 * events of one order land on the same partition, in order. Consumers outside (acme-logistic,
 * acme-reporting's loader) see it as JSON; {@code lineId} is the key that ties their records together.
 *
 * <p>This is a public contract now: add fields, never rename or remove them. A breaking change gets
 * a new event and a new topic.
 */
@Externalized(OrderPlaced.TOPIC + "::#{#this.orderId().toString()}")
public record OrderPlaced(
        UUID orderId, String customerCode, String dealerCode, Instant placedAt, BigDecimal total, List<Line> lines) {

    public static final String TOPIC = "ecommerce.orders";

    public record Line(UUID lineId, String sku, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
}
