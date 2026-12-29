package com.wtn.bank.account;

import com.wtn.bank.common.ApiException;
import com.wtn.bank.common.CurrentUser;
import com.wtn.bank.common.MoneyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The only class in the whole system that changes a balance. */
@Service
public class AccountService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accounts;
    private final OperationRepository operations;
    private final ApplicationEventPublisher events;

    public AccountService(AccountRepository accounts, OperationRepository operations, ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.operations = operations;
        this.events = events;
    }

    @Transactional
    public Account open(CurrentUser user, Account.Type type) {
        String number;
        do {
            number = String.valueOf(100_000_000_000L + (long) (RANDOM.nextDouble() * 900_000_000_000L));
        } while (accounts.existsById(number));
        return accounts.save(new Account(number, user.id(), user.username(), type));
    }

    public List<Account> mine(CurrentUser user) {
        return accounts.findByCustomerIdOrderByOpenedAt(user.id());
    }

    public List<Account> all() {
        return accounts.findAll();
    }

    public BigDecimal totalBalance() {
        return accounts.totalBalance();
    }

    public Account find(String number) {
        return accounts.findById(number).orElseThrow(() -> ApiException.notFound("Account " + number + " not found"));
    }

    /** A customer may see only their own accounts; an admin may see any. */
    public Account findVisible(String number, CurrentUser user) {
        Account account = find(number);
        if (!user.admin() && !account.getCustomerId().equals(user.id())) {
            throw ApiException.notFound("Account " + number + " not found");
        }
        return account;
    }

    @Transactional
    public Account changeStatus(String number, Account.Status status, CurrentUser user) {
        Account account = accounts.lock(number).orElseThrow(() -> ApiException.notFound("Account not found"));
        boolean owner = account.getCustomerId().equals(user.id());
        if (!user.admin() && !(owner && status == Account.Status.CLOSED && account.getStatus() == Account.Status.ACTIVE)) {
            throw ApiException.forbidden("Only the bank can do that");
        }
        if (account.getStatus() == Account.Status.CLOSED) {
            throw ApiException.badRequest("A closed account cannot be changed");
        }
        if (status == Account.Status.CLOSED && account.getBalance().signum() != 0) {
            throw ApiException.badRequest("Withdraw the balance before closing the account");
        }
        account.setStatus(status);
        return account;
    }

    @Transactional
    public Account deposit(String number, BigDecimal amount, String remark, CurrentUser user) {
        Account account = lockOwned(number, user);
        requireActive(account);
        account.credit(amount);
        String reference = record(MoneyEvent.Type.DEPOSIT, null, number, amount);
        events.publishEvent(new MoneyEvent(reference, MoneyEvent.Type.DEPOSIT, amount, remark, Instant.now(),
                null, null, null, number, account.getCustomerId(), account.getBalance()));
        return account;
    }

    @Transactional
    public Account withdraw(String number, BigDecimal amount, String remark, CurrentUser user) {
        Account account = lockOwned(number, user);
        requireActive(account);
        requireFunds(account, amount);
        account.debit(amount);
        String reference = record(MoneyEvent.Type.WITHDRAWAL, number, null, amount);
        events.publishEvent(new MoneyEvent(reference, MoneyEvent.Type.WITHDRAWAL, amount, remark, Instant.now(),
                number, account.getCustomerId(), account.getBalance(), null, null, null));
        return account;
    }

    /**
     * Debit and credit in ONE database transaction: both happen or neither does.
     * Calling it again with the same reference returns the first result and moves no money.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Operation transfer(String reference, Long customerId, String from, String to, BigDecimal amount, String remark) {
        if (from.equals(to)) {
            throw ApiException.badRequest("Choose two different accounts");
        }
        // always lock the lower account number first, so A->B and B->A cannot deadlock
        boolean fromFirst = from.compareTo(to) < 0;
        Account first = lockExisting(fromFirst ? from : to);
        Account second = lockExisting(fromFirst ? to : from);
        Account source = fromFirst ? first : second;
        Account target = fromFirst ? second : first;

        if (!source.getCustomerId().equals(customerId)) {
            throw ApiException.forbidden("You can only send money from your own account");
        }
        Operation done = operations.findById(reference).orElse(null);
        if (done != null) {
            return done;
        }
        requireActive(source);
        requireActive(target);
        requireFunds(source, amount);
        source.debit(amount);
        target.credit(amount);
        Operation operation = operations.save(new Operation(reference, MoneyEvent.Type.TRANSFER, from, to, amount));
        events.publishEvent(new MoneyEvent(reference, MoneyEvent.Type.TRANSFER, amount, remark, Instant.now(),
                from, source.getCustomerId(), source.getBalance(), to, target.getCustomerId(), target.getBalance()));
        return operation;
    }

    private Account lockExisting(String number) {
        return accounts.lock(number).orElseThrow(() -> ApiException.notFound("Account " + number + " not found"));
    }

    private Account lockOwned(String number, CurrentUser user) {
        Account account = lockExisting(number);
        if (!account.getCustomerId().equals(user.id())) {
            throw ApiException.notFound("Account " + number + " not found");
        }
        return account;
    }

    private void requireActive(Account account) {
        if (account.getStatus() != Account.Status.ACTIVE) {
            throw ApiException.badRequest("Account " + account.getAccountNumber() + " is " + account.getStatus().name().toLowerCase());
        }
    }

    private void requireFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw ApiException.badRequest("Insufficient balance");
        }
    }

    private String record(MoneyEvent.Type type, String from, String to, BigDecimal amount) {
        String reference = (type == MoneyEvent.Type.DEPOSIT ? "DEP" : "WDL")
                + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        operations.save(new Operation(reference, type, from, to, amount));
        return reference;
    }
}
