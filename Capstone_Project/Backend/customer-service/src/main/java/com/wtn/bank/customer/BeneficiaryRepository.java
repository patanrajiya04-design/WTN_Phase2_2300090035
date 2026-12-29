package com.wtn.bank.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByCustomerIdOrderByNickname(Long customerId);
    Optional<Beneficiary> findByIdAndCustomerId(Long id, Long customerId);
    boolean existsByCustomerIdAndAccountNumber(Long customerId, String accountNumber);
}
