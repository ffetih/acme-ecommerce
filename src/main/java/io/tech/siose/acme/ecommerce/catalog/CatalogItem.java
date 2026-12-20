package io.tech.siose.acme.ecommerce.catalog;

import java.math.BigDecimal;

/** A product as other modules see it: what it is and what it costs today. */
public record CatalogItem(String sku, String name, String category, BigDecimal unitPrice) {}
