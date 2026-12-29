package com.wtn.bank.transfer;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transfers", uniqueConstraints = @UniqueConstraint(columnNames = {"customerId", "requestId"}))
public class Transfer {

    public enum Status { PENDING, SUCCESS, FAILED }

    @Id @Column(length = 40)
    private String reference;
    @Column(nullable = false)
    private Long customerId;
    @Column(nullable = false, length = 64)
    private String requestId;       // chosen by the browser: a double click sends the same one
    @Column(nullable = false, length = 12)
    private String fromAccount;
    @Column(nullable = false, length = 12)
    private String toAccount;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(length = 100)
    private String remark;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Status status = Status.PENDING;
    @Column(length = 200)
    private String failureReason;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Transfer() { }

    public Transfer(String reference, Long customerId, String requestId, String fromAccount, String toAccount,
                    BigDecimal amount, String remark) {
        this.reference = reference;
        this.customerId = customerId;
        this.requestId = requestId;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.remark = remark;
    }

    public String getReference() { return reference; }
    public Long getCustomerId() { return customerId; }
    public String getRequestId() { return requestId; }
    public String getFromAccount() { return fromAccount; }
    public String getToAccount() { return toAccount; }
    public BigDecimal getAmount() { return amount; }
    public String getRemark() { return remark; }
    public Status getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }

    void succeed() { status = Status.SUCCESS; }
    void fail(String reason) { status = Status.FAILED; failureReason = reason; }
}
