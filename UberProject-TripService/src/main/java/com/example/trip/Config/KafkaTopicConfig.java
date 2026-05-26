package com.example.trip.Config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic tripRequestsTopic() {
        return TopicBuilder.name("trip-requests")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic tripUpdatesTopic() {
        return TopicBuilder.name("trip-updates")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic tripAcceptsTopic() {
        return TopicBuilder.name("trip-accepts")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic tripCompletedTopic() {
        return TopicBuilder.name("trip-completed")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
