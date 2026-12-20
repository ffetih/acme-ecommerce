package io.tech.siose.acme.ecommerce.invoicing;

import io.tech.siose.acme.ecommerce.dealer.DealerResolver;
import io.tech.siose.acme.ecommerce.invoicing.internal.InvoiceRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** A dealer's invoices. They appear a moment after the order: the listener runs asynchronously. */
@RestController
class InvoiceController {

    private final InvoiceRepository invoices;
    private final DealerResolver dealers;

    InvoiceController(InvoiceRepository invoices, DealerResolver dealers) {
        this.invoices = invoices;
        this.dealers = dealers;
    }

    @GetMapping("/v1/invoices")
    List<InvoiceView> mine(@AuthenticationPrincipal Jwt jwt) {
        return invoices.findByDealerCodeOrderByIssuedAtDesc(dealers.from(jwt).code()).stream()
                .map(invoice -> new InvoiceView(
                        invoice.number(), invoice.orderId(), invoice.total(), invoice.issuedAt()))
                .toList();
    }

    record InvoiceView(String number, UUID orderId, BigDecimal total, Instant issuedAt) {}
}
