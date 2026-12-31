package com.microinvest.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.microinvest.TestData;
import com.microinvest.account.dto.AccountResponse;
import com.microinvest.account.dto.CreateAccountRequest;
import com.microinvest.exception.ApiException;
import com.microinvest.exception.NotFoundException;
import com.microinvest.user.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
  private final UUID userId = UUID.randomUUID();
  private final UUID accountId = UUID.randomUUID();

  @Mock private AccountRepository accountRepository;
  @Mock private UserRepository userRepository;
  private AccountService service;

  @BeforeEach
  void setUp() {
    service = new AccountService(accountRepository, userRepository, TestData.CLOCK);
  }

  @Test
  void lePremierCompteDevientLeCompteParDefaut() {
    givenUserWithAccounts(false);

    AccountResponse account = service.create(userId, new CreateAccountRequest("Retraite"));

    assertThat(account.isDefault()).isTrue();
    assertThat(account.balance()).isEqualByComparingTo("0");
  }

  @Test
  void lesComptesSuivantsNeSontPasParDefaut() {
    givenUserWithAccounts(true);

    AccountResponse account = service.create(userId, new CreateAccountRequest("Vacances"));

    assertThat(account.isDefault()).isFalse();
  }

  @Test
  void refuseUnNomDejaUtilise() {
    when(userRepository.findById(userId)).thenReturn(Optional.of(TestData.user()));
    when(accountRepository.existsByUserIdAndName(userId, "Vacances")).thenReturn(true);

    assertThatThrownBy(() -> service.create(userId, new CreateAccountRequest("  Vacances ")))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("ACCOUNT_NAME_ALREADY_USED"));
    verify(accountRepository, never()).save(any());
  }

  @Test
  void changeLeCompteParDefaut() {
    Account vacances = new Account(TestData.user(), "Vacances", false, TestData.NOW);
    when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.of(vacances));

    AccountResponse account = service.setDefault(userId, accountId);

    assertThat(account.isDefault()).isTrue();
    verify(accountRepository).clearDefault(userId);
  }

  @Test
  void neToucheARienSiLeCompteEstDejaParDefaut() {
    Account retraite = new Account(TestData.user(), "Retraite", true, TestData.NOW);
    when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.of(retraite));

    service.setDefault(userId, accountId);

    verify(accountRepository, never()).clearDefault(any());
  }

  @Test
  void leCompteDUnAutreUtilisateurEstIntrouvable() {
    when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.balance(userId, accountId))
        .isInstanceOf(NotFoundException.class);
  }

  private void givenUserWithAccounts(boolean hasAccounts) {
    when(userRepository.findById(userId)).thenReturn(Optional.of(TestData.user()));
    when(accountRepository.existsByUserId(userId)).thenReturn(hasAccounts);
    when(accountRepository.save(any(Account.class))).thenAnswer(call -> call.getArgument(0));
  }
}
