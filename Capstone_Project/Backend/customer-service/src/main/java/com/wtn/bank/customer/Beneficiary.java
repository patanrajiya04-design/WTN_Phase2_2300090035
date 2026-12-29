package com.wtn.bank.customer;

import jakarta.persistence.*;

@Entity
@Table(name = "beneficiaries", uniqueConstraints = @UniqueConstraint(columnNames = {"customerId", "accountNumber"}))
public class Beneficiary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long customerId;
    @Column(nullable = false, length = 50)
    private String nickname;
    @Column(nullable = false, length = 12)
    private String accountNumber;
    @Column(nullable = false, length = 50)
    private String holderName;

    protected Beneficiary() { }

    public Beneficiary(Long customerId, String nickname, String accountNumber, String holderName) {
        this.customerId = customerId;
        this.nickname = nickname;
        this.accountNumber = accountNumber;
        this.holderName = holderName;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public String getNickname() { return nickname; }
    public String getAccountNumber() { return accountNumber; }
    public String getHolderName() { return holderName; }

    void rename(String nickname) { this.nickname = nickname; }
}
