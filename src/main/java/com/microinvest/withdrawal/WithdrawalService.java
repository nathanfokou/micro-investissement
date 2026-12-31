package com.microinvest.withdrawal;

import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.common.Outcome;
import com.microinvest.config.AppProperties;
import com.microinvest.exception.ApiException;
import com.microinvest.exception.NotFoundException;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import com.microinvest.withdrawal.dto.WithdrawalRequest;
import com.microinvest.withdrawal.dto.WithdrawalResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WithdrawalService {
  private final AccountRepository accountRepository;
  private final AccountTransactionRepository transactionRepository;
  private final BigDecimal taxRate;
  private final Clock clock;

  public WithdrawalService(AccountRepository accountRepository,
                           AccountTransactionRepository transactionRepository,
                           AppProperties properties, Clock clock) {
    this.accountRepository = accountRepository;
    this.transactionRepository = transactionRepository;
    this.taxRate = properties.invest().taxRate();
    this.clock = clock;
  }

  @Transactional
  public Outcome<WithdrawalResponse> withdraw(UUID userId, UUID accountId,
                                              WithdrawalRequest request) {
    Account account = accountRepository.lockUserAccount(accountId, userId)
        .orElseThrow(() -> new NotFoundException("Compte introuvable"));

    Optional<AccountTransaction> previous = transactionRepository.findByRequestId(request.id());
    if (previous.isPresent()) {
      return new Outcome.AlreadyExists<>(replay(account, request, previous.get()));
    }

    BigDecimal gross = request.amount().setScale(2);
    BigDecimal tax = gross.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    account.debit(gross);

    AccountTransaction transaction = transactionRepository.save(
        AccountTransaction.withdrawal(account, request.id(), gross, tax, clock.instant()));
    return new Outcome.Created<>(toResponse(transaction));
  }

  private WithdrawalResponse replay(Account account, WithdrawalRequest request,
                                    AccountTransaction previous) {
    boolean sameAccount = Objects.equals(previous.getAccount().getId(), account.getId());
    boolean sameAmount = previous.getAmount().compareTo(request.amount()) == 0;
    if (!sameAccount || !sameAmount) {
      throw new ApiException(HttpStatus.CONFLICT, "WITHDRAWAL_ID_ALREADY_USED",
          "Cet identifiant de retrait est déjà utilisé");
    }
    return toResponse(previous);
  }

  private static WithdrawalResponse toResponse(AccountTransaction t) {
    return new WithdrawalResponse(t.getId(), t.getAmount(), t.getTaxAmount(),
        t.getAmount().subtract(t.getTaxAmount()), t.getBalanceAfter(), t.getCreatedAt());
  }
}
