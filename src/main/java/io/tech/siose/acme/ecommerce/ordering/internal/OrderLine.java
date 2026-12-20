package io.tech.siose.acme.ecommerce.ordering.internal;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.relational.core.mapping.Table;

/**
 * A line of an {@link Order}. Part of the order aggregate: stored and loaded with it, never alone.
 * Name and price are copied from the catalogue at ordering time, so later price changes do not
 * rewrite history.
 */
@Table(schema = "ordering", name = "order_line")
public record OrderLine(
        UUID lineId, String sku, String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
