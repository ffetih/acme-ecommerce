package io.tech.siose.acme.ecommerce.ordering.internal;

import io.tech.siose.acme.ecommerce.ordering.OrderPlaced;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * The topics the ordering module publishes to. Spring Boot's KafkaAdmin creates them at startup
 * if they are missing, so the partition count is a decision in code, not a broker default.
 */
@Configuration
class OrderingTopics {

    @Bean
    NewTopic orderPlacedTopic() {
        // 3 partitions: up to 3 consumers of one group can share the work. One order's events
        // always go to the same partition (key = order id), so they stay in order.
        return TopicBuilder.name(OrderPlaced.TOPIC).partitions(3).replicas(1).build();
    }
}
