package com.microinvest.fee;

import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.account.AccountStatus;
import com.microinvest.config.AppProperties;
import com.microinvest.exception.NotFoundException;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MonthlyFeeService {
  private final AccountRepository accountRepository;
  private final AccountTransactionRepository transactionRepository;
  private final BigDecimal fee;
  private final Clock clock;

  public MonthlyFeeService(AccountRepository accountRepository,
                           AccountTransactionRepository transactionRepository,
                           AppProperties properties, Clock clock) {
    this.accountRepository = accountRepository;
    this.transactionRepository = transactionRepository;
    this.fee = properties.invest().monthlyFee();
    this.clock = clock;
  }

  @Transactional
  public FeeResult charge(UUID accountId, YearMonth month) {
    LocalDate period = month.atDay(1);
    if (transactionRepository.existsByAccountIdAndFeePeriod(accountId, period)) {
      return FeeResult.ALREADY_CHARGED;
    }
    Account account = accountRepository.lockById(accountId)
        .orElseThrow(() -> new NotFoundException("Compte introuvable"));

    if (account.getStatus() != AccountStatus.ACTIVE || account.getBalance().compareTo(fee) < 0) {
      return FeeResult.SKIPPED;
    }
    account.debit(fee);
    transactionRepository.save(
        AccountTransaction.monthlyFee(account, fee, period, clock.instant()));
    return FeeResult.CHARGED;
  }
}
