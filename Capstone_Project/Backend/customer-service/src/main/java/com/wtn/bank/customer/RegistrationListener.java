package com.wtn.bank.customer;

import com.wtn.bank.common.CustomerRegisteredEvent;
import com.wtn.bank.common.EventJson;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Kafka CONSUMER: creates the customer profile when someone registers in auth-service. */
@Component
public class RegistrationListener {

    private final CustomerRepository customers;

    public RegistrationListener(CustomerRepository customers) {
        this.customers = customers;
    }

    @KafkaListener(topics = CustomerRegisteredEvent.TOPIC)
    public void onRegistration(String json) {
        CustomerRegisteredEvent e = EventJson.read(json, CustomerRegisteredEvent.class);
        Customer customer = customers.findById(e.customerId())
                .orElseGet(() -> new Customer(e.customerId(), e.fullName(), e.email(), e.phone()));
        if (customer.getEmail() == null) {   // fill a placeholder profile
            customer.update(e.fullName(), e.email(), e.phone(), customer.getAddress());
        }
        customers.save(customer);
    }
}
