package io.tech.siose.acme.ecommerce.ordering.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

/**
 * The order aggregate: one dealer's order with its lines, saved and loaded as one unit by Spring
 * Data JDBC. The id is created in code; {@code version == null} tells Spring Data it is new.
 */
@Table(schema = "ordering", name = "orders")
public record Order(
        @Id UUID id,
        @Version Integer version,
        String customerCode,
        String dealerCode,
        OrderStatus status,
        Instant placedAt,
        BigDecimal total,

        @MappedCollection(idColumn = "order_id", keyColumn = "line_no")
        List<OrderLine> lines) {}
