package com.hotdeal.config;

import com.hotdeal.event.TopicNames;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    @Bean
    NewTopic orderCreatedTopic() {
        return TopicBuilder.name(TopicNames.ORDER_CREATED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic paymentRequestedTopic() {
        return TopicBuilder.name(TopicNames.PAYMENT_REQUESTED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic paymentCompletedTopic() {
        return TopicBuilder.name(TopicNames.PAYMENT_COMPLETED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic inventoryReleaseRequestedTopic() {
        return TopicBuilder.name(TopicNames.INVENTORY_RELEASE_REQUESTED).partitions(3).replicas(1).build();
    }
}
