package com.wtn.bank.notification;

import com.wtn.bank.common.CustomerRegisteredEvent;
import com.wtn.bank.common.EventJson;
import com.wtn.bank.common.MoneyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Kafka CONSUMER: writes the messages a customer sees. (A real bank would also send SMS or e-mail here.) */
@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);
    private final NotificationRepository notifications;

    public NotificationListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = MoneyEvent.TOPIC)
    public void onMoney(String json) {
        MoneyEvent e = EventJson.read(json, MoneyEvent.class);
        String amount = "₹" + e.amount().setScale(2).toPlainString();
        switch (e.type()) {
            case DEPOSIT -> save(e.reference(), e.toCustomerId(),
                    amount + " deposited to " + mask(e.toAccount()) + ". Ref " + e.reference());
            case WITHDRAWAL -> save(e.reference(), e.fromCustomerId(),
                    amount + " withdrawn from " + mask(e.fromAccount()) + ". Ref " + e.reference());
            case TRANSFER -> {
                save(e.reference(), e.fromCustomerId(), amount + " sent from " + mask(e.fromAccount())
                        + " to " + mask(e.toAccount()) + ". Ref " + e.reference());
                save(e.reference(), e.toCustomerId(), amount + " received in " + mask(e.toAccount())
                        + " from " + mask(e.fromAccount()) + ". Ref " + e.reference());
            }
        }
    }

    @KafkaListener(topics = CustomerRegisteredEvent.TOPIC)
    public void onRegistration(String json) {
        CustomerRegisteredEvent e = EventJson.read(json, CustomerRegisteredEvent.class);
        save("REG" + e.customerId(), e.customerId(), "Welcome " + e.fullName() + "! Your banking profile is ready.");
    }

    private void save(String key, Long customerId, String message) {
        if (!notifications.existsByEventKeyAndCustomerIdAndMessage(key, customerId, message)) {
            notifications.save(new Notification(key, customerId, message));
            log.info("Notification for customer {}: {}", customerId, message);
        }
    }

    private static String mask(String account) {
        return "XXXX" + account.substring(account.length() - 4);
    }
}
