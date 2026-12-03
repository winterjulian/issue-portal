package de.winterjulian.issueportal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
class DemoHandoffConfiguration {
    @Bean
    TicketGateway demoTicketGateway() {
        return (jobId, unitReference, description) -> "DEMO-" + jobId;
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "issue-portal.handoff.demo-enabled", havingValue = "true")
    @EnableScheduling
    static class Scheduling {
        private final HandoffDelivery delivery;

        Scheduling(HandoffDelivery delivery) {
            this.delivery = delivery;
        }

        @Scheduled(fixedDelay = 1000)
        void deliverNext() {
            delivery.deliverNext();
        }
    }
}
