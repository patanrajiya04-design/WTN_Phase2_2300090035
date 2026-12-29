package com.wtn.bank.customer;

import jakarta.persistence.*;

/** The id is the same as the login id in auth-service. */
@Entity
@Table(name = "customers")
public class Customer {
    @Id
    private Long id;
    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(length = 100)
    private String email;
    @Column(length = 10)
    private String phone;
    @Column(length = 200)
    private String address;

    protected Customer() { }

    public Customer(Long id, String fullName, String email, String phone) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }

    void update(String fullName, String email, String phone, String address) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
    }
}
