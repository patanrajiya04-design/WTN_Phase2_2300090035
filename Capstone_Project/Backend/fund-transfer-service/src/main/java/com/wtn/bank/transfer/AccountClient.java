package com.wtn.bank.transfer;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.math.BigDecimal;

/** OpenFeign finds account-service through Eureka. */
@FeignClient(name = "account-service")
public interface AccountClient {

    record TransferCommand(String reference, Long customerId, String fromAccount, String toAccount,
                           BigDecimal amount, String remark) { }

    @PostMapping("/internal/transfers")
    void transfer(@RequestHeader("X-Internal-Key") String key, @RequestBody TransferCommand command);
}
