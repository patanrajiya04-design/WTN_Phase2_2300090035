package com.wtn.bank.account;

import com.wtn.bank.common.ApiException;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Called only by fund-transfer-service. The API gateway has no route to /internal/**,
 * and a customer's token is not enough: the caller must also know the internal key.
 */
@Hidden
@RestController
public class InternalTransferController {

    public record TransferCommand(
            @NotBlank String reference, @NotNull Long customerId,
            @NotBlank String fromAccount, @NotBlank String toAccount,
            @NotNull @DecimalMin("1.00") @Digits(integer = 7, fraction = 2) BigDecimal amount,
            String remark) { }

    private final AccountService service;
    private final byte[] key;

    public InternalTransferController(AccountService service, @Value("${app.internal-key}") String key) {
        this.service = service;
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/internal/transfers")
    public void transfer(@RequestHeader(value = "X-Internal-Key", required = false) String given,
                         @Valid @RequestBody TransferCommand command) {
        if (given == null || !MessageDigest.isEqual(key, given.getBytes(StandardCharsets.UTF_8))) {
            throw ApiException.forbidden("Internal endpoint");
        }
        service.transfer(command.reference(), command.customerId(), command.fromAccount(), command.toAccount(),
                command.amount(), command.remark());
    }
}
