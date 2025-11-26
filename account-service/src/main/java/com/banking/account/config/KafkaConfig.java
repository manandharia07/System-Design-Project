// KafkaConfig.java
package com.banking.account.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic debitApprovedTopic() {
        return TopicBuilder.name("banking.replies.debit-approved")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic debitRejectedTopic() {
        return TopicBuilder.name("banking.replies.debit-rejected")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic creditApprovedTopic() {
        return TopicBuilder.name("banking.replies.credit-approved")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic creditRejectedTopic() {
        return TopicBuilder.name("banking.replies.credit-rejected")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic refundApprovedTopic() {
        return TopicBuilder.name("banking.replies.refund-approved")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
