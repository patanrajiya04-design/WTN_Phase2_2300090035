package com.wtn.bank.account;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {

    public enum Type { SAVINGS, CURRENT }
    public enum Status { ACTIVE, FROZEN, CLOSED }

    @Id @Column(length = 12)
    private String accountNumber;
    @Column(nullable = false)
    private Long customerId;
    @Column(nullable = false, length = 50)
    private String ownerName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Type type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Status status = Status.ACTIVE;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);
    @Column(nullable = false)
    private Instant openedAt = Instant.now();

    protected Account() { }

    public Account(String accountNumber, Long customerId, String ownerName, Type type) {
        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.ownerName = ownerName;
        this.type = type;
    }

    public String getAccountNumber() { return accountNumber; }
    public Long getCustomerId() { return customerId; }
    public String getOwnerName() { return ownerName; }
    public Type getType() { return type; }
    public Status getStatus() { return status; }
    public BigDecimal getBalance() { return balance; }
    public Instant getOpenedAt() { return openedAt; }

    void setStatus(Status status) { this.status = status; }
    void credit(BigDecimal amount) { balance = balance.add(amount); }
    void debit(BigDecimal amount) { balance = balance.subtract(amount); }
}
