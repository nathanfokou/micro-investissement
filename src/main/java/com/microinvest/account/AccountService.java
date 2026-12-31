package com.microinvest.account;

import com.microinvest.account.dto.AccountResponse;
import com.microinvest.account.dto.BalanceResponse;
import com.microinvest.account.dto.CreateAccountRequest;
import com.microinvest.exception.ApiException;
import com.microinvest.exception.NotFoundException;
import com.microinvest.user.User;
import com.microinvest.user.UserRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
  private final AccountRepository accountRepository;
  private final UserRepository userRepository;
  private final Clock clock;

  public AccountService(AccountRepository accountRepository, UserRepository userRepository,
                        Clock clock) {
    this.accountRepository = accountRepository;
    this.userRepository = userRepository;
    this.clock = clock;
  }

  @Transactional
  public AccountResponse create(UUID userId, CreateAccountRequest request) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new NotFoundException("Utilisateur introuvable"));
    String name = request.name().trim();
    if (accountRepository.existsByUserIdAndName(userId, name)) {
      throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_NAME_ALREADY_USED",
          "Vous avez déjà un compte portant ce nom");
    }
    boolean first = !accountRepository.existsByUserId(userId);
    Account account = new Account(user, name, first, clock.instant());
    return AccountResponse.from(accountRepository.save(account));
  }

  @Transactional(readOnly = true)
  public List<AccountResponse> list(UUID userId) {
    return accountRepository.findByUserIdOrderByCreatedAt(userId).stream()
        .map(AccountResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public BalanceResponse balance(UUID userId, UUID accountId) {
    Account account = getOwned(userId, accountId);
    return new BalanceResponse(account.getId(), account.getBalance(), "USD");
  }

  @Transactional
  public AccountResponse setDefault(UUID userId, UUID accountId) {
    Account account = getOwned(userId, accountId);
    if (account.isDefaultAccount()) {
      return AccountResponse.from(account);
    }

    accountRepository.clearDefault(userId);
    account = getOwned(userId, accountId);
    account.makeDefault();
    return AccountResponse.from(account);
  }

  private Account getOwned(UUID userId, UUID accountId) {
    return accountRepository.findByIdAndUserId(accountId, userId)
        .orElseThrow(() -> new NotFoundException("Compte introuvable"));
  }
}
