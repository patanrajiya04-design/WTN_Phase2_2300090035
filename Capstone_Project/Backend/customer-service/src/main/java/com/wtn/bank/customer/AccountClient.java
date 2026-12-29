package com.wtn.bank.customer;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "account-service")
public interface AccountClient {

    record AccountInfo(String accountNumber, String ownerName, String status) { }

    @GetMapping("/accounts/lookup/{number}")
    AccountInfo lookup(@RequestHeader("Authorization") String token, @PathVariable("number") String number);
}
