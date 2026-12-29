package com.wtn.bank.notification;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications", uniqueConstraints = @UniqueConstraint(columnNames = {"eventKey", "customerId", "message"}))
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 50)
    private String eventKey;
    @Column(nullable = false)
    private Long customerId;
    @Column(nullable = false)
    private String message;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Notification() { }

    public Notification(String eventKey, Long customerId, String message) {
        this.eventKey = eventKey;
        this.customerId = customerId;
        this.message = message;
    }

    public Long getId() { return id; }
    public String getEventKey() { return eventKey; }
    public Long getCustomerId() { return customerId; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
