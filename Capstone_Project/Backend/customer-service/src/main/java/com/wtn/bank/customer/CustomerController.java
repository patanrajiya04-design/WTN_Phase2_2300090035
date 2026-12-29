package com.wtn.bank.customer;

import com.wtn.bank.common.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    public record ProfileRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Pattern(regexp = "\\d{10}", message = "must be 10 digits") String phone,
            @Size(max = 200) String address) { }

    private final CustomerRepository customers;

    public CustomerController(CustomerRepository customers) {
        this.customers = customers;
    }

    @GetMapping("/me")
    public Customer me(@AuthenticationPrincipal Jwt jwt) {
        CurrentUser user = CurrentUser.of(jwt);
        // the Kafka event may not have arrived yet: show a placeholder without saving it
        return customers.findById(user.id()).orElseGet(() -> new Customer(user.id(), user.username(), null, null));
    }

    @PutMapping("/me")
    public Customer update(@Valid @RequestBody ProfileRequest r, @AuthenticationPrincipal Jwt jwt) {
        Customer customer = me(jwt);
        customer.update(r.fullName(), r.email(), r.phone(), r.address());
        return customers.save(customer);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Customer> all() {
        return customers.findAll();
    }
}
