package com.microinvest.fee;

import com.microinvest.account.AccountRepository;
import com.microinvest.account.AccountStatus;
import java.time.Clock;
import java.time.YearMonth;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MonthlyFeeJob {
  private static final Logger log = LoggerFactory.getLogger(MonthlyFeeJob.class);

  private final AccountRepository accountRepository;
  private final MonthlyFeeService feeService;
  private final Clock clock;

  public MonthlyFeeJob(AccountRepository accountRepository, MonthlyFeeService feeService,
                       Clock clock) {
    this.accountRepository = accountRepository;
    this.feeService = feeService;
    this.clock = clock;
  }

  @Scheduled(cron = "${app.fees.cron}", zone = "${app.fees.zone}")
  public void run() {
    chargeAll(YearMonth.now(clock));
  }

  public int chargeAll(YearMonth month) {
    int charged = 0;
    for (UUID accountId : accountRepository.findIdsByStatus(AccountStatus.ACTIVE)) {
      if (chargeOne(accountId, month)) {
        charged++;
      }
    }
    log.info("Frais de {} : {} compte(s) prélevé(s)", month, charged);
    return charged;
  }

  private boolean chargeOne(UUID accountId, YearMonth month) {
    try {
      return switch (feeService.charge(accountId, month)) {
        case CHARGED -> true;
        case ALREADY_CHARGED, SKIPPED -> false;
      };
    } catch (RuntimeException e) {
      log.error("Frais non prélevés sur le compte {}", accountId, e);
      return false;
    }
  }
}
