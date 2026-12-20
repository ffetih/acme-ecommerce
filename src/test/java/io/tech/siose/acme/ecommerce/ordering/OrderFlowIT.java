package io.tech.siose.acme.ecommerce.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.tech.siose.acme.ecommerce.TestcontainersConfiguration;
import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.ordering.internal.Order;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService.RequestedLine;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * The whole flow on a real Postgres (Flyway migrations included): a dealer orders, the order and its
 * OrderPlaced publication are stored together, and invoicing reacts asynchronously.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Placing an order, end to end")
class OrderFlowIT {

    private static final Dealer DNN_34_0012 = new Dealer("DNN-34-0012", "DNN");
    private static final Dealer DNN_06_0003 = new Dealer("DNN-06-0003", "DNN");

    @Autowired
    private OrderService orders;

    @Autowired
    private JdbcClient jdbc;

    @MockitoBean
    private JwtDecoder jwtDecoder; // no issuer discovery in tests

    @Test
    @DisplayName("Prices come from the catalogue and the total adds up")
    void pricesFromCatalogue() {
        Order order = orders.place(
                DNN_34_0012, List.of(new RequestedLine("DNN-YOG-001", 10), new RequestedLine("DNN-AYR-001", 24)));

        assertThat(order.lines()).hasSize(2);
        assertThat(order.total()).isEqualByComparingTo(new BigDecimal("738.00")); // 10 x 45 + 24 x 12
        assertThat(order.version()).isNotNull();
    }

    @Test
    @DisplayName("OrderPlaced is delivered: invoicing issues exactly one invoice, and the publication completes")
    void invoiceIsIssued() {
        Order order = orders.place(DNN_34_0012, List.of(new RequestedLine("DNN-BTR-001", 4)));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(jdbc.sql("SELECT count(*) FROM invoicing.invoice WHERE order_id = :id")
                            .param("id", order.id())
                            .query(Long.class)
                            .single())
                    .isEqualTo(1L);
            assertThat(jdbc.sql("SELECT count(*) FROM event_publication WHERE completion_date IS NULL")
                            .query(Long.class)
                            .single())
                    .isZero();
        });
    }

    @Test
    @DisplayName("A DNN dealer cannot order an NST product: it looks like an unknown product")
    void otherCustomersProductIsUnknown() {
        assertThatThrownBy(() -> orders.place(DNN_34_0012, List.of(new RequestedLine("NST-COF-001", 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unknown product: NST-COF-001");
    }

    @Test
    @DisplayName("A dealer sees only its own orders, even within the same customer")
    void dealersSeeOnlyTheirOwnOrders() {
        Order istanbul = orders.place(DNN_34_0012, List.of(new RequestedLine("DNN-MLK-001", 5)));
        Order ankara = orders.place(DNN_06_0003, List.of(new RequestedLine("DNN-MLK-001", 7)));

        assertThat(orders.ordersOf(DNN_06_0003))
                .extracting(Order::id)
                .contains(ankara.id())
                .doesNotContain(istanbul.id());
        assertThat(orders.orderOf(DNN_06_0003, istanbul.id())).isEmpty();
    }
}
