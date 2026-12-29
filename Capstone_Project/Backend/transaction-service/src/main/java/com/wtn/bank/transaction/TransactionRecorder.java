package com.wtn.bank.transaction;

import com.wtn.bank.common.EventJson;
import com.wtn.bank.common.MoneyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static com.wtn.bank.transaction.TransactionEntry.Type.*;

/** Kafka CONSUMER: turns each money event into statement lines. Safe if Kafka delivers an event twice. */
@Component
public class TransactionRecorder {

    private static final Logger log = LoggerFactory.getLogger(TransactionRecorder.class);
    private final TransactionRepository transactions;

    public TransactionRecorder(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @KafkaListener(topics = MoneyEvent.TOPIC)
    public void onEvent(String json) {
        log.info("Received {}", json);
        MoneyEvent e = EventJson.read(json, MoneyEvent.class);
        boolean transfer = e.type() == MoneyEvent.Type.TRANSFER;
        if (e.fromAccount() != null) {
            save(e, e.fromAccount(), e.fromCustomerId(), transfer ? TRANSFER_OUT : WITHDRAWAL, e.fromBalance(), e.toAccount());
        }
        if (e.toAccount() != null) {
            save(e, e.toAccount(), e.toCustomerId(), transfer ? TRANSFER_IN : DEPOSIT, e.toBalance(), e.fromAccount());
        }
    }

    private void save(MoneyEvent e, String account, Long customer, TransactionEntry.Type type,
                      java.math.BigDecimal balance, String counterparty) {
        if (!transactions.existsByReferenceAndAccountNumber(e.reference(), account)) {
            transactions.save(new TransactionEntry(e.reference(), account, customer, type, e.amount(), balance,
                    counterparty, e.remark(), e.time()));
        }
    }
}
