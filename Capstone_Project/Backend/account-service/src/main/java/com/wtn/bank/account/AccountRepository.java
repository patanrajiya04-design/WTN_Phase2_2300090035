package com.wtn.bank.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {

    List<Account> findByCustomerIdOrderByOpenedAt(Long customerId);

    /** SELECT ... FOR UPDATE: two transfers cannot change the same balance at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.accountNumber = :number")
    Optional<Account> lock(@Param("number") String number);

    @Query("select coalesce(sum(a.balance), 0) from Account a")
    BigDecimal totalBalance();
}
