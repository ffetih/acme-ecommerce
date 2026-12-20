package io.tech.siose.acme.ecommerce.invoicing.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

@Table(schema = "invoicing", name = "invoice")
public record Invoice(
        @Id UUID id,
        @Version Integer version,
        String number,
        UUID orderId,
        String customerCode,
        String dealerCode,
        BigDecimal total,
        Instant issuedAt) {}
