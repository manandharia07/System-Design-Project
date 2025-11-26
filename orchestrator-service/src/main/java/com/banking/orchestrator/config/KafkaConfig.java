// KafkaConfig.java
package com.banking.orchestrator.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic debitCommandTopic() {
        return TopicBuilder.name("banking.commands.debit")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic creditCommandTopic() {
        return TopicBuilder.name("banking.commands.credit")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic refundCommandTopic() {
        return TopicBuilder.name("banking.commands.refund")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic transferCompletedTopic() {
        return TopicBuilder.name("banking.events.transfer-completed")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic transferFailedTopic() {
        return TopicBuilder.name("banking.events.transfer-failed")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
