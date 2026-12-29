package com.wtn.bank.common;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published to the Kafka topic "bank-transactions" after money has moved.
 * A DEPOSIT has only a "to" side, a WITHDRAWAL only a "from" side, a TRANSFER has both.
 */
public record MoneyEvent(String reference, Type type, BigDecimal amount, String remark, Instant time,
                         String fromAccount, Long fromCustomerId, BigDecimal fromBalance,
                         String toAccount, Long toCustomerId, BigDecimal toBalance) {

    public enum Type { DEPOSIT, WITHDRAWAL, TRANSFER }

    public static final String TOPIC = "bank-transactions";
}
