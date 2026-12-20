package io.tech.siose.acme.ecommerce.catalog.internal;

import java.math.BigDecimal;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** A row of catalog.product. Internal: other modules get a {@code CatalogItem} instead. */
@Table(schema = "catalog", name = "product")
public record Product(
        @Id String sku, String customerCode, String name, String category, BigDecimal unitPrice, boolean active) {}
