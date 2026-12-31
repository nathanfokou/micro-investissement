package com.microinvest.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.microinvest.TestData;
import com.microinvest.account.Account;
import com.microinvest.account.AccountRepository;
import com.microinvest.transaction.AccountTransaction;
import com.microinvest.transaction.AccountTransactionRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonthlyFeeServiceTest {
  private static final YearMonth MONTH = YearMonth.of(2026, 1);
  private static final LocalDate PERIOD = LocalDate.of(2026, 1, 1);

  private final UUID accountId = UUID.randomUUID();

  @Mock private AccountRepository accountRepository;
  @Mock private AccountTransactionRepository transactionRepository;
  private MonthlyFeeService service;

  @BeforeEach
  void setUp() {
    service = new MonthlyFeeService(accountRepository, transactionRepository,
        TestData.properties(), TestData.CLOCK);
  }

  @Test
  void preleveUnDollar() {
    Account account = TestData.account("10.00");
    when(accountRepository.lockById(accountId)).thenReturn(Optional.of(account));

    assertThat(service.charge(accountId, MONTH)).isEqualTo(FeeResult.CHARGED);

    assertThat(account.getBalance()).isEqualByComparingTo("9.00");
    ArgumentCaptor<AccountTransaction> saved = ArgumentCaptor.forClass(AccountTransaction.class);
    verify(transactionRepository).save(saved.capture());
    assertThat(saved.getValue().getFeePeriod()).isEqualTo(PERIOD);
  }

  @Test
  void nePrelevePasSiLeSoldeEstInsuffisant() {
    Account account = TestData.account("0.99");
    when(accountRepository.lockById(accountId)).thenReturn(Optional.of(account));

    assertThat(service.charge(accountId, MONTH)).isEqualTo(FeeResult.SKIPPED);

    assertThat(account.getBalance()).isEqualByComparingTo("0.99");
    verify(transactionRepository, never()).save(any(AccountTransaction.class));
  }

  @Test
  void nePrelevePasDeuxFoisLeMemeMois() {
    when(transactionRepository.existsByAccountIdAndFeePeriod(accountId, PERIOD)).thenReturn(true);

    assertThat(service.charge(accountId, MONTH)).isEqualTo(FeeResult.ALREADY_CHARGED);

    verifyNoInteractions(accountRepository);
  }
}
