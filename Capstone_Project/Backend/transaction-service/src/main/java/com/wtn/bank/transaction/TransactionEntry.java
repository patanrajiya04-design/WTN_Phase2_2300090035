package com.wtn.bank.transaction;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/** One line in an account statement. */
@Entity
@Table(name = "transactions", uniqueConstraints = @UniqueConstraint(columnNames = {"reference", "accountNumber"}))
public class TransactionEntry {

    public enum Type { DEPOSIT, WITHDRAWAL, TRANSFER_OUT, TRANSFER_IN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String reference;
    @Column(nullable = false, length = 12)
    private String accountNumber;
    @Column(nullable = false)
    private Long customerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private Type type;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;
    @Column(length = 12)
    private String counterparty;
    @Column(length = 100)
    private String remark;
    @Column(nullable = false)
    private Instant time;

    protected TransactionEntry() { }

    public TransactionEntry(String reference, String accountNumber, Long customerId, Type type, BigDecimal amount,
                            BigDecimal balanceAfter, String counterparty, String remark, Instant time) {
        this.reference = reference;
        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.counterparty = counterparty;
        this.remark = remark;
        this.time = time;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public String getAccountNumber() { return accountNumber; }
    public Long getCustomerId() { return customerId; }
    public Type getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getCounterparty() { return counterparty; }
    public String getRemark() { return remark; }
    public Instant getTime() { return time; }
}
