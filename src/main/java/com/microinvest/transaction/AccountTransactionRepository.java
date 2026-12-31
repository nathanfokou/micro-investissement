package com.microinvest.transaction;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, UUID> {
  boolean existsByAccountIdAndFeePeriod(UUID accountId, LocalDate feePeriod);

  Optional<AccountTransaction> findByRequestId(UUID requestId);
}
