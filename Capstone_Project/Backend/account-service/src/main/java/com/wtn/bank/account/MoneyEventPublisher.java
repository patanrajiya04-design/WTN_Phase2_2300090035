package com.wtn.bank.account;

import com.wtn.bank.common.EventJson;
import com.wtn.bank.common.MoneyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Kafka PRODUCER. Runs only AFTER the database commit, so a rolled-back transfer is never announced. */
@Component
public class MoneyEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MoneyEventPublisher.class);
    private final KafkaTemplate<String, String> kafka;

    public MoneyEventPublisher(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(MoneyEvent event) {
        try {
            kafka.send(MoneyEvent.TOPIC, event.reference(), EventJson.write(event));
            log.info("Published {} {} of {}", event.type(), event.reference(), event.amount());
        } catch (RuntimeException e) {
            // the money has already moved: never fail the request because Kafka is down
            log.error("Could not publish event {}: {}", event.reference(), EventJson.write(event), e);
        }
    }
}
