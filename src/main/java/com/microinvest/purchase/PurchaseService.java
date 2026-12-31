package com.microinvest.purchase;

import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.common.Outcome;
import com.microinvest.exception.ApiException;
import com.microinvest.funding.FundingSource;
import com.microinvest.purchase.dto.CreatePurchaseRequest;
import com.microinvest.purchase.dto.PurchaseResponse;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseService {
  private final PurchaseRepository purchaseRepository;
  private final AccountRepository accountRepository;
  private final AccountTransactionRepository transactionRepository;
  private final FundingSource fundingSource;
  private final Clock clock;

  public PurchaseService(PurchaseRepository purchaseRepository,
                         AccountRepository accountRepository,
                         AccountTransactionRepository transactionRepository,
                         FundingSource fundingSource,
                         Clock clock) {
    this.purchaseRepository = purchaseRepository;
    this.accountRepository = accountRepository;
    this.transactionRepository = transactionRepository;
    this.fundingSource = fundingSource;
    this.clock = clock;
  }

  @Transactional
  public Outcome<PurchaseResponse> record(UUID userId, CreatePurchaseRequest request) {
    Account account = accountRepository.lockDefaultAccount(userId)
        .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "NO_DEFAULT_ACCOUNT",
            "Créez d'abord un compte d'investissement"));

    Optional<Purchase> existing = purchaseRepository.findById(request.id());
    if (existing.isPresent()) {
      return new Outcome.AlreadyExists<>(replay(userId, request, existing.get()));
    }

    Instant now = clock.instant();
    Purchase purchase = purchaseRepository.save(
        new Purchase(request.id(), account, request.description(), request.amount(), now));
    if (purchase.getRoundUp().signum() > 0) {
      invest(userId, account, purchase, now);
    }
    return new Outcome.Created<>(PurchaseResponse.from(purchase));
  }

  private void invest(UUID userId, Account account, Purchase purchase, Instant now) {
    account.credit(purchase.getRoundUp());
    transactionRepository.saveAndFlush(AccountTransaction.roundUp(account, purchase, now));
    fundingSource.debit(userId, purchase.getRoundUp(), purchase.getId());
  }

  private PurchaseResponse replay(UUID userId, CreatePurchaseRequest request, Purchase existing) {
    boolean sameOwner = existing.getAccount().getUser().getId().equals(userId);
    boolean sameAmount = existing.getAmount().compareTo(request.amount()) == 0;
    if (!sameOwner || !sameAmount) {
      throw new ApiException(HttpStatus.CONFLICT, "PURCHASE_ID_ALREADY_USED",
          "Cet identifiant d'achat est déjà utilisé");
    }
    return PurchaseResponse.from(existing);
  }
}
