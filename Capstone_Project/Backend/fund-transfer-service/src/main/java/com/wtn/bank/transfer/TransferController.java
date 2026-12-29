package com.wtn.bank.transfer;

import com.wtn.bank.common.ApiException;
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
@RequestMapping("/transfers")
public class TransferController {

    public record TransferRequest(
            @NotBlank @Size(max = 64) String requestId,
            @NotBlank @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String fromAccount,
            @NotBlank @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String toAccount,
            @NotNull @DecimalMin("1.00") @DecimalMax("200000.00") @Digits(integer = 6, fraction = 2) BigDecimal amount,
            @Size(max = 100) String remark) { }

    private final TransferService service;
    private final TransferRepository transfers;

    public TransferController(TransferService service, TransferRepository transfers) {
        this.service = service;
        this.transfers = transfers;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public Transfer send(@Valid @RequestBody TransferRequest r, @AuthenticationPrincipal Jwt jwt) {
        return service.transfer(CurrentUser.of(jwt).id(), r.requestId(), r.fromAccount(), r.toAccount(),
                r.amount(), r.remark());
    }

    @GetMapping
    public List<Transfer> mine(@AuthenticationPrincipal Jwt jwt) {
        return transfers.findByCustomerIdOrderByCreatedAtDesc(CurrentUser.of(jwt).id());
    }

    @GetMapping("/{reference}")
    public Transfer one(@PathVariable String reference, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser user = CurrentUser.of(jwt);
        return transfers.findById(reference)
                .filter(t -> user.admin() || t.getCustomerId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Transfer not found"));
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Transfer> all() {
        return transfers.findAllByOrderByCreatedAtDesc();
    }
}
