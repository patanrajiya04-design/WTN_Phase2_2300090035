package com.wtn.bank.account;

import com.wtn.bank.common.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    public record OpenRequest(@NotNull Account.Type type) { }
    public record MoneyRequest(
            @NotNull @DecimalMin("1.00") @DecimalMax("1000000.00") @Digits(integer = 7, fraction = 2) BigDecimal amount,
            @Size(max = 100) String remark) { }
    public record StatusRequest(@NotNull Account.Status status) { }
    public record BalanceResponse(String accountNumber, BigDecimal balance) { }
    public record LookupResponse(String accountNumber, String ownerName, Account.Status status) { }
    public record Summary(int accounts, long active, long frozen, long closed, BigDecimal totalBalance) { }

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public Account open(@Valid @RequestBody OpenRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.open(CurrentUser.of(jwt), request.type());
    }

    @GetMapping
    public List<Account> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(CurrentUser.of(jwt));
    }

    @GetMapping("/{number}")
    public Account one(@PathVariable String number, @AuthenticationPrincipal Jwt jwt) {
        return service.findVisible(number, CurrentUser.of(jwt));
    }

    @GetMapping("/{number}/balance")
    public BalanceResponse balance(@PathVariable String number, @AuthenticationPrincipal Jwt jwt) {
        Account account = service.findVisible(number, CurrentUser.of(jwt));
        return new BalanceResponse(account.getAccountNumber(), account.getBalance());
    }

    /** Used to check a beneficiary: shows the holder's login name, never the balance. */
    @GetMapping("/lookup/{number}")
    public LookupResponse lookup(@PathVariable String number) {
        Account account = service.find(number);
        return new LookupResponse(number, account.getOwnerName(), account.getStatus());
    }

    @PostMapping("/{number}/deposit")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Account deposit(@PathVariable String number, @Valid @RequestBody MoneyRequest request,
                           @AuthenticationPrincipal Jwt jwt) {
        return service.deposit(number, request.amount(), request.remark(), CurrentUser.of(jwt));
    }

    @PostMapping("/{number}/withdraw")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Account withdraw(@PathVariable String number, @Valid @RequestBody MoneyRequest request,
                            @AuthenticationPrincipal Jwt jwt) {
        return service.withdraw(number, request.amount(), request.remark(), CurrentUser.of(jwt));
    }

    @PutMapping("/{number}/status")
    public Account status(@PathVariable String number, @Valid @RequestBody StatusRequest request,
                          @AuthenticationPrincipal Jwt jwt) {
        return service.changeStatus(number, request.status(), CurrentUser.of(jwt));
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Account> all() {
        return service.all();
    }

    @GetMapping("/admin/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public Summary summary() {
        List<Account> all = service.all();
        return new Summary(all.size(), count(all, Account.Status.ACTIVE), count(all, Account.Status.FROZEN),
                count(all, Account.Status.CLOSED), service.totalBalance());
    }

    private long count(List<Account> all, Account.Status status) {
        return all.stream().filter(a -> a.getStatus() == status).count();
    }
}
