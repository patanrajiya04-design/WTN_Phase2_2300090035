package com.wtn.bank.common;

/** Published to the Kafka topic "customer-events" when a new customer registers. */
public record CustomerRegisteredEvent(Long customerId, String fullName, String email, String phone) {

    public static final String TOPIC = "customer-events";
}
