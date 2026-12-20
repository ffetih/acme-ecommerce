package io.tech.siose.acme.ecommerce.invoicing.internal;

import io.tech.siose.acme.ecommerce.ordering.OrderPlaced;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Issues the invoice for a placed order.
 *
 * <p>{@code @ApplicationModuleListener} = after the order's transaction commits, asynchronously, in
 * a transaction of its own. If this fails, the order still stands and the publication stays
 * incomplete in the event publication registry, to be delivered again (on restart, or by
 * resubmitting). So this listener must be idempotent: a second delivery of the same event must not
 * issue a second invoice. The unique {@code order_id} column backs that up in the database.
 */
@Component
class InvoiceOnOrderPlaced {

    private final InvoiceRepository invoices;
    private final JdbcClient jdbc;

    InvoiceOnOrderPlaced(InvoiceRepository invoices, JdbcClient jdbc) {
        this.invoices = invoices;
        this.jdbc = jdbc;
    }

    @ApplicationModuleListener
    void on(OrderPlaced event) {
        if (invoices.existsByOrderId(event.orderId())) {
            return;
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        invoices.save(new Invoice(
                UUID.randomUUID(),
                null,
                nextNumber(now),
                event.orderId(),
                event.customerCode(),
                event.dealerCode(),
                event.total(),
                now));
    }

    private String nextNumber(Instant now) {
        long next = jdbc.sql("SELECT nextval('invoicing.invoice_number_seq')")
                .query(Long.class)
                .single();
        int year = now.atZone(ZoneOffset.UTC).getYear();
        return "INV-%d-%06d".formatted(year, next);
    }
}
