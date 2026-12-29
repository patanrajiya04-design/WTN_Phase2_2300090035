package com.wtn.bank.customer;

import com.wtn.bank.common.ApiException;
import com.wtn.bank.common.CurrentUser;
import feign.FeignException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/beneficiaries")
@PreAuthorize("hasRole('CUSTOMER')")
public class BeneficiaryController {

    public record NewBeneficiary(
            @NotBlank @Size(max = 50) String nickname,
            @NotBlank @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String accountNumber) { }

    public record Rename(@NotBlank @Size(max = 50) String nickname) { }

    private final BeneficiaryRepository beneficiaries;
    private final AccountClient accounts;

    public BeneficiaryController(BeneficiaryRepository beneficiaries, AccountClient accounts) {
        this.beneficiaries = beneficiaries;
        this.accounts = accounts;
    }

    @GetMapping
    public List<Beneficiary> mine(@AuthenticationPrincipal Jwt jwt) {
        return beneficiaries.findByCustomerIdOrderByNickname(CurrentUser.of(jwt).id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Beneficiary add(@Valid @RequestBody NewBeneficiary r, @AuthenticationPrincipal Jwt jwt) {
        Long customerId = CurrentUser.of(jwt).id();
        if (beneficiaries.existsByCustomerIdAndAccountNumber(customerId, r.accountNumber())) {
            throw ApiException.conflict("That account is already a beneficiary");
        }
        try {
            AccountClient.AccountInfo info = accounts.lookup("Bearer " + jwt.getTokenValue(), r.accountNumber());
            return beneficiaries.save(new Beneficiary(customerId, r.nickname(), r.accountNumber(), info.ownerName()));
        } catch (FeignException.NotFound e) {
            throw ApiException.notFound("No account with number " + r.accountNumber());
        }
    }

    @PutMapping("/{id}")
    public Beneficiary rename(@PathVariable Long id, @Valid @RequestBody Rename r, @AuthenticationPrincipal Jwt jwt) {
        Beneficiary b = owned(id, jwt);
        b.rename(r.nickname());
        return beneficiaries.save(b);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        beneficiaries.delete(owned(id, jwt));
    }

    private Beneficiary owned(Long id, Jwt jwt) {
        return beneficiaries.findByIdAndCustomerId(id, CurrentUser.of(jwt).id())
                .orElseThrow(() -> ApiException.notFound("Beneficiary not found"));
    }
}
