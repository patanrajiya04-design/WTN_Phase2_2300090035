package com.wtn.bank.account;

import com.wtn.bank.common.MoneyEvent;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/** One row per money movement. The unique reference stops the same transfer being applied twice. */
@Entity
@Table(name = "operations")
public class Operation {
    @Id @Column(length = 40)
    private String reference;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private MoneyEvent.Type type;
    @Column(length = 12)
    private String fromAccount;
    @Column(length = 12)
    private String toAccount;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private Instant time = Instant.now();

    protected Operation() { }

    public Operation(String reference, MoneyEvent.Type type, String fromAccount, String toAccount, BigDecimal amount) {
        this.reference = reference;
        this.type = type;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
    }

    public String getReference() { return reference; }
    public MoneyEvent.Type getType() { return type; }
    public String getFromAccount() { return fromAccount; }
    public String getToAccount() { return toAccount; }
    public BigDecimal getAmount() { return amount; }
    public Instant getTime() { return time; }
}
