package io.tech.siose.acme.ecommerce.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.tech.siose.acme.ecommerce.TestcontainersConfiguration;
import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.ordering.internal.Order;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService.RequestedLine;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * OrderPlaced leaves the application: after the order commits, the outbox publishes it to Kafka,
 * keyed by the order id, as plain JSON that a consumer in another service can read.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("OrderPlaced on Kafka")
class OrderPlacedExternalizationIT {

    private static final Dealer DNN_34_0012 = new Dealer("DNN-34-0012", "DNN");

    @Autowired
    private OrderService orders;

    @Autowired
    private ConsumerFactory<?, ?> consumerFactory; // Boot's: String keys and values by default

    @MockitoBean
    private JwtDecoder jwtDecoder; // no issuer discovery in tests

    @Test
    @DisplayName("A placed order is published once to ecommerce.orders, keyed by its id, as JSON without type headers")
    void orderPlacedIsPublished() {
        Order order = orders.place(DNN_34_0012, List.of(new RequestedLine("DNN-KFR-001", 3)));
        String key = order.id().toString();

        Properties fromTheStart = new Properties();
        fromTheStart.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        List<ConsumerRecord<?, ?>> received = new ArrayList<>();
        try (Consumer<?, ?> consumer = consumerFactory.createConsumer("order-placed-it", null, null, fromTheStart)) {
            consumer.subscribe(List.of(OrderPlaced.TOPIC));
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(received::add);
                assertThat(received).anySatisfy(r -> assertThat(String.valueOf(r.key()))
                        .isEqualTo(key));
            });
        }

        List<ConsumerRecord<?, ?>> mine = received.stream()
                .filter(r -> key.equals(String.valueOf(r.key())))
                .toList();
        assertThat(mine).hasSize(1);
        ConsumerRecord<?, ?> record = mine.getFirst();
        assertThat(record.headers().lastHeader("__TypeId__")).isNull();

        Map<?, ?> json = JsonMapper.builder().build().readValue(String.valueOf(record.value()), Map.class);
        assertThat(json.get("orderId")).isEqualTo(key);
        assertThat(json.get("customerCode")).isEqualTo("DNN");
        assertThat(json.get("dealerCode")).isEqualTo("DNN-34-0012");
        assertThat(new BigDecimal(String.valueOf(json.get("total")))).isEqualByComparingTo("165.00"); // 3 x 55
        assertThat(json.get("placedAt")).isInstanceOf(String.class); // ISO-8601, not epoch numbers
        assertThat((List<?>) json.get("lines")).hasSize(1);
    }
}
