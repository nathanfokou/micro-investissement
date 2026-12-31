package com.microinvest.withdrawal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.microinvest.TestData;
import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.common.Outcome;
import com.microinvest.exception.ApiException;
import com.microinvest.exception.NotFoundException;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import com.microinvest.withdrawal.dto.WithdrawalRequest;
import com.microinvest.withdrawal.dto.WithdrawalResponse;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WithdrawalServiceTest {
  private final UUID userId = UUID.randomUUID();
  private final UUID accountId = UUID.randomUUID();
  private final UUID withdrawalId = UUID.randomUUID();

  @Mock private AccountRepository accountRepository;
  @Mock private AccountTransactionRepository transactionRepository;
  private WithdrawalService service;

  @BeforeEach
  void setUp() {
    service = new WithdrawalService(accountRepository, transactionRepository,
        TestData.properties(), TestData.CLOCK);
  }

  @Test
  void retientQuinzePourCentDeTaxe() {
    Account account = givenAccount("150.00");
    givenTransactionIsSaved();

    WithdrawalResponse response = withdraw("100.00");

    assertThat(response.taxAmount()).isEqualByComparingTo("15.00");
    assertThat(response.netAmount()).isEqualByComparingTo("85.00");
    assertThat(account.getBalance()).isEqualByComparingTo("50.00");
  }

  @Test
  void arronditLaTaxeAuCentime() {
    givenAccount("10.00");
    givenTransactionIsSaved();

    WithdrawalResponse response = withdraw("0.10");

    assertThat(response.taxAmount()).isEqualByComparingTo("0.02");
    assertThat(response.netAmount()).isEqualByComparingTo("0.08");
  }

  @Test
  void refuseUnRetraitSuperieurAuSolde() {
    Account account = givenAccount("5.00");

    assertThatThrownBy(() -> withdraw("5.01"))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("INSUFFICIENT_FUNDS"));
    assertThat(account.getBalance()).isEqualByComparingTo("5.00");
    verify(transactionRepository, never()).save(any());
  }

  @Test
  void refuseLeCompteDUnAutreUtilisateur() {
    when(accountRepository.lockUserAccount(accountId, userId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> withdraw("1.00")).isInstanceOf(NotFoundException.class);
  }

  @Test
  void neRetirePasDeuxFoisLeMemeRetrait() {
    Account account = givenAccount("10.00");
    givenPreviousWithdrawal(account, "1.00");

    Outcome<WithdrawalResponse> outcome = service.withdraw(userId, accountId, request("1.00"));

    assertThat(outcome).isInstanceOf(Outcome.AlreadyExists.class);
    assertThat(outcome.value().netAmount()).isEqualByComparingTo("0.85");
    assertThat(account.getBalance()).isEqualByComparingTo("10.00");
    verify(transactionRepository, never()).save(any());
  }

  @Test
  void refuseUnIdentifiantReutiliseAvecUnAutreMontant() {
    Account account = givenAccount("10.00");
    givenPreviousWithdrawal(account, "1.00");

    assertThatThrownBy(() -> withdraw("2.00"))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("WITHDRAWAL_ID_ALREADY_USED"));
    assertThat(account.getBalance()).isEqualByComparingTo("10.00");
  }

  @Test
  void refuseUnIdentifiantDejaUtiliseSurUnAutreCompte() {
    Account account = givenAccount("10.00");
    ReflectionTestUtils.setField(account, "id", accountId);
    Account otherAccount = TestData.account("10.00");
    ReflectionTestUtils.setField(otherAccount, "id", UUID.randomUUID());
    givenPreviousWithdrawal(otherAccount, "1.00");

    assertThatThrownBy(() -> withdraw("1.00"))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("WITHDRAWAL_ID_ALREADY_USED"));
  }

  private WithdrawalResponse withdraw(String amount) {
    return service.withdraw(userId, accountId, request(amount)).value();
  }

  private WithdrawalRequest request(String amount) {
    return new WithdrawalRequest(withdrawalId, new BigDecimal(amount));
  }

  private void givenPreviousWithdrawal(Account account, String amount) {
    BigDecimal gross = new BigDecimal(amount);
    AccountTransaction previous = AccountTransaction.withdrawal(account, withdrawalId, gross,
        gross.multiply(new BigDecimal("0.15")), TestData.NOW);
    when(transactionRepository.findByRequestId(withdrawalId)).thenReturn(Optional.of(previous));
  }

  private Account givenAccount(String balance) {
    Account account = TestData.account(balance);
    when(accountRepository.lockUserAccount(accountId, userId)).thenReturn(Optional.of(account));
    return account;
  }

  private void givenTransactionIsSaved() {
    when(transactionRepository.save(any(AccountTransaction.class)))
        .thenAnswer(call -> call.getArgument(0));
  }
}
