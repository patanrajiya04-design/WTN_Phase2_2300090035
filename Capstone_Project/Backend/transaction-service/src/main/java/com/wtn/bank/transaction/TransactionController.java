package com.wtn.bank.transaction;

import com.wtn.bank.common.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    public record TypeTotal(TransactionEntry.Type type, long count, BigDecimal total) { }

    private final TransactionRepository transactions;

    public TransactionController(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    /** Only the caller's own lines, even if another account number is asked for. */
    @GetMapping
    public List<TransactionEntry> history(@RequestParam(required = false) String accountNumber,
                                          @AuthenticationPrincipal Jwt jwt) {
        Long id = CurrentUser.of(jwt).id();
        return accountNumber == null || accountNumber.isBlank()
                ? transactions.findByCustomerIdOrderByTimeDescIdDesc(id)
                : transactions.findByCustomerIdAndAccountNumberOrderByTimeDescIdDesc(id, accountNumber);
    }

    /** Admin report. A transfer is counted once (its outgoing side). */
    @GetMapping("/admin/report")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TypeTotal> report() {
        List<TransactionEntry> all = transactions.findAll();
        return java.util.stream.Stream.of(TransactionEntry.Type.DEPOSIT, TransactionEntry.Type.WITHDRAWAL,
                        TransactionEntry.Type.TRANSFER_OUT)
                .map(type -> {
                    List<TransactionEntry> of = all.stream().filter(t -> t.getType() == type).toList();
                    return new TypeTotal(type, of.size(),
                            of.stream().map(TransactionEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
                })
                .toList();
    }
}
