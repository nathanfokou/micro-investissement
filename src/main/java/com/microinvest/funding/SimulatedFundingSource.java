package com.microinvest.funding;

import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SimulatedFundingSource implements FundingSource {
  private static final Logger log = LoggerFactory.getLogger(SimulatedFundingSource.class);

  @Override
  public void debit(UUID userId, BigDecimal amount, UUID reference) {
    log.info("Prélèvement simulé de {} USD (utilisateur {}, achat {})", amount, userId, reference);
  }
}
