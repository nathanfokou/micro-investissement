package com.microinvest.funding;

import java.math.BigDecimal;
import java.util.UUID;

public interface FundingSource {
  void debit(UUID userId, BigDecimal amount, UUID reference);
}
