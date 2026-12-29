package com.wtn.bank.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wtn.bank.common.ApiException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Validates a transfer, gives it a reference number and asks account-service to move the money. */
@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final TransferRepository transfers;
    private final AccountClient accounts;
    private final String internalKey;

    public TransferService(TransferRepository transfers, AccountClient accounts,
                           @Value("${app.internal-key}") String internalKey) {
        this.transfers = transfers;
        this.accounts = accounts;
        this.internalKey = internalKey;
    }

    public Transfer transfer(Long customerId, String requestId, String from, String to, BigDecimal amount, String remark) {
        if (from.equals(to)) {
            throw ApiException.badRequest("Choose two different accounts");
        }
        Transfer transfer = transfers.findByCustomerIdAndRequestId(customerId, requestId).orElse(null);
        if (transfer == null) {
            transfer = transfers.save(new Transfer(newReference(), customerId, requestId, from, to, amount, remark));
        } else if (!transfer.getFromAccount().equals(from) || !transfer.getToAccount().equals(to)
                || transfer.getAmount().compareTo(amount) != 0) {
            throw ApiException.conflict("This request id was already used for a different transfer");
        }
        if (transfer.getStatus() == Transfer.Status.SUCCESS) {
            return transfer;                       // repeated request: same reference, no second debit
        }
        if (transfer.getStatus() == Transfer.Status.FAILED) {
            throw ApiException.badRequest(transfer.getFailureReason());
        }
        try {
            accounts.transfer(internalKey, new AccountClient.TransferCommand(transfer.getReference(), customerId,
                    from, to, amount, remark));
        } catch (FeignException e) {
            HttpStatus status = HttpStatus.resolve(e.status());
            if (status != null && status.is4xxClientError()) {
                String reason = message(e);
                transfer.fail(reason);             // account-service said no: nothing moved
                transfers.save(transfer);
                throw new ApiException(status, reason);
            }
            // no clear answer: keep it PENDING. Sending the same request again is safe.
            log.error("Transfer {} has no answer from account-service", transfer.getReference(), e);
            throw ApiException.unavailable("The bank could not confirm transfer " + transfer.getReference()
                    + ". Press send again; you will not be charged twice.");
        }
        transfer.succeed();
        log.info("Transfer {} of {} from {} to {} succeeded", transfer.getReference(), amount, from, to);
        return transfers.save(transfer);
    }

    private String newReference() {
        return "TXN" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private String message(FeignException e) {
        try {
            return MAPPER.readTree(e.contentUTF8()).path("message").asText("Transfer was rejected");
        } catch (Exception ignored) {
            return "Transfer was rejected";
        }
    }
}
