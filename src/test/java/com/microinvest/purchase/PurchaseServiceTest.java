package com.microinvest.purchase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.microinvest.TestData;
import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.common.Outcome;
import com.microinvest.exception.ApiException;
import com.microinvest.funding.FundingSource;
import com.microinvest.purchase.dto.CreatePurchaseRequest;
import com.microinvest.purchase.dto.PurchaseResponse;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import com.microinvest.transaction.TransactionType;
import com.microinvest.user.User;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {
  private final UUID userId = UUID.randomUUID();
  private final UUID purchaseId = UUID.randomUUID();

  @Mock private PurchaseRepository purchaseRepository;
  @Mock private AccountRepository accountRepository;
  @Mock private AccountTransactionRepository transactionRepository;
  @Mock private FundingSource fundingSource;
  private PurchaseService service;

  @BeforeEach
  void setUp() {
    service = new PurchaseService(purchaseRepository, accountRepository, transactionRepository,
        fundingSource, TestData.CLOCK);
  }

  @Test
  void investitLArrondiSurLeCompteParDefaut() {
    Account account = TestData.account("10.00");
    givenNewPurchaseOn(account);

    Outcome<PurchaseResponse> outcome = service.record(userId, request("3.50"));

    assertThat(outcome).isInstanceOf(Outcome.Created.class);
    assertThat(outcome.value().roundUp()).isEqualByComparingTo("0.50");
    assertThat(account.getBalance()).isEqualByComparingTo("10.50");
    verify(fundingSource).debit(userId, new BigDecimal("0.50"), purchaseId);

    ArgumentCaptor<AccountTransaction> saved = ArgumentCaptor.forClass(AccountTransaction.class);
    verify(transactionRepository).saveAndFlush(saved.capture());
    assertThat(saved.getValue().getType()).isEqualTo(TransactionType.ROUND_UP);
    assertThat(saved.getValue().getAmount()).isEqualByComparingTo("0.50");
    assertThat(saved.getValue().getBalanceAfter()).isEqualByComparingTo("10.50");
  }

  @Test
  void ecritEnBaseAvantDePreleverLaSourceDeFinancement() {
    givenNewPurchaseOn(TestData.account("0"));

    service.record(userId, request("3.50"));

    InOrder order = inOrder(transactionRepository, fundingSource);
    order.verify(transactionRepository).saveAndFlush(any(AccountTransaction.class));
    order.verify(fundingSource).debit(userId, new BigDecimal("0.50"), purchaseId);
  }

  @Test
  void nInvestitRienPourUnMontantRond() {
    Account account = TestData.account("10.00");
    givenNewPurchaseOn(account);

    service.record(userId, request("4.00"));

    verify(purchaseRepository).save(any(Purchase.class));
    assertThat(account.getBalance()).isEqualByComparingTo("10.00");
    verifyNoInteractions(transactionRepository, fundingSource);
  }

  @Test
  void nInvestitPasDeuxFoisLeMemeAchat() {
    givenExistingPurchaseOf(userId, "3.50");

    Outcome<PurchaseResponse> outcome = service.record(userId, request("3.50"));

    assertThat(outcome).isInstanceOf(Outcome.AlreadyExists.class);
    verify(purchaseRepository, never()).save(any(Purchase.class));
    verifyNoInteractions(transactionRepository, fundingSource);
  }

  @Test
  void refuseUnIdentifiantReutiliseAvecUnAutreMontant() {
    givenExistingPurchaseOf(userId, "3.50");

    assertThatThrownBy(() -> service.record(userId, request("7.20")))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("PURCHASE_ID_ALREADY_USED"));
  }

  @Test
  void refuseLIdentifiantDAchatDUnAutreUtilisateur() {
    givenExistingPurchaseOf(UUID.randomUUID(), "3.50");

    assertThatThrownBy(() -> service.record(userId, request("3.50")))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("PURCHASE_ID_ALREADY_USED"));
  }

  @Test
  void refuseUnAchatSansCompteParDefaut() {
    when(accountRepository.lockDefaultAccount(userId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.record(userId, request("3.50")))
        .isInstanceOfSatisfying(ApiException.class,
            ex -> assertThat(ex.getCode()).isEqualTo("NO_DEFAULT_ACCOUNT"));
  }

  private CreatePurchaseRequest request(String amount) {
    return new CreatePurchaseRequest(purchaseId, "Café", new BigDecimal(amount));
  }

  private void givenNewPurchaseOn(Account account) {
    when(purchaseRepository.findById(purchaseId)).thenReturn(Optional.empty());
    when(accountRepository.lockDefaultAccount(userId)).thenReturn(Optional.of(account));
    when(purchaseRepository.save(any(Purchase.class))).thenAnswer(call -> call.getArgument(0));
  }

  private void givenExistingPurchaseOf(UUID ownerId, String amount) {
    User owner = mock(User.class);
    when(owner.getId()).thenReturn(ownerId);
    Account account = new Account(owner, "Retraite", true, TestData.NOW);
    when(accountRepository.lockDefaultAccount(userId))
        .thenReturn(Optional.of(TestData.account("0")));
    when(purchaseRepository.findById(purchaseId)).thenReturn(Optional.of(
        new Purchase(purchaseId, account, "Café", new BigDecimal(amount), TestData.NOW)));
  }
}
