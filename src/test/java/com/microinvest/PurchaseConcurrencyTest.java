package com.microinvest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.microinvest.account.AccountService;
import com.microinvest.account.dto.CreateAccountRequest;
import com.microinvest.common.Outcome;
import com.microinvest.funding.FundingSource;
import com.microinvest.purchase.PurchaseService;
import com.microinvest.purchase.dto.CreatePurchaseRequest;
import com.microinvest.purchase.dto.PurchaseResponse;
import com.microinvest.user.UserService;
import com.microinvest.user.dto.CreateUserRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {
    "app.jwt.secret=secret-reserve-aux-tests-0123456789",
    "spring.datasource.password=non-utilise"})
@Testcontainers(disabledWithoutDocker = true)
class PurchaseConcurrencyTest {

  @Container
  @ServiceConnection
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @Autowired private UserService userService;
  @Autowired private AccountService accountService;
  @Autowired private PurchaseService purchaseService;
  @Autowired private JdbcClient jdbc;
  @MockitoSpyBean private FundingSource fundingSource;

  private UUID userId;
  private UUID accountId;

  @Test
  void aucunAchatSimultaneNEstPerdu() throws Exception {
    givenUserWithAccount();

    List<Outcome<PurchaseResponse>> results = runInParallel(20,
        () -> purchaseService.record(userId, purchase(UUID.randomUUID(), "3.90")));

    assertThat(results).hasSize(20).allMatch(Outcome.Created.class::isInstance);
    assertThat(balance()).isEqualByComparingTo("2.00");
    assertThat(count("account_transactions")).isEqualTo(20);
    verify(fundingSource, times(20)).debit(eq(userId), any(), any());
  }

  @Test
  void unAchatRenvoyePlusieursFoisNestInvestiQuUneFois() throws Exception {
    givenUserWithAccount();
    UUID purchaseId = UUID.randomUUID();

    List<Outcome<PurchaseResponse>> results = runInParallel(10,
        () -> purchaseService.record(userId, purchase(purchaseId, "3.50")));

    assertThat(results).filteredOn(Outcome.Created.class::isInstance).hasSize(1);
    assertThat(balance()).isEqualByComparingTo("0.50");
    verify(fundingSource, times(1)).debit(eq(userId), any(), eq(purchaseId));
  }

  @Test
  void unPrelevementRefuseAnnuleToutLAchat() {
    givenUserWithAccount();
    doThrow(new IllegalStateException("prélèvement refusé"))
        .when(fundingSource).debit(any(), any(), any());

    assertThatThrownBy(() -> purchaseService.record(userId, purchase(UUID.randomUUID(), "3.50")))
        .hasMessage("prélèvement refusé");

    assertThat(balance()).isEqualByComparingTo("0.00");
    assertThat(count("purchases")).isZero();
    assertThat(count("account_transactions")).isZero();
  }

  private void givenUserWithAccount() {
    userId = userService.register(
        new CreateUserRequest(UUID.randomUUID() + "@example.com", "Awa Test", "motdepasse")).id();
    accountId = accountService.create(userId, new CreateAccountRequest("Retraite")).id();
  }

  private CreatePurchaseRequest purchase(UUID id, String amount) {
    return new CreatePurchaseRequest(id, "Cafe", new BigDecimal(amount));
  }

  private BigDecimal balance() {
    return accountService.balance(userId, accountId).balance();
  }

  private long count(String table) {
    return jdbc.sql("select count(*) from " + table + " where account_id = ?")
        .param(accountId)
        .query(Long.class)
        .single();
  }

  private static <T> List<T> runInParallel(int threads, Callable<T> task) throws Exception {
    CountDownLatch start = new CountDownLatch(1);
    List<Future<T>> futures = new ArrayList<>();
    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      for (int i = 0; i < threads; i++) {
        futures.add(executor.submit(() -> {
          start.await();
          return task.call();
        }));
      }
      start.countDown();
      List<T> results = new ArrayList<>();
      for (Future<T> future : futures) {
        results.add(future.get());
      }
      return results;
    }
  }
}
