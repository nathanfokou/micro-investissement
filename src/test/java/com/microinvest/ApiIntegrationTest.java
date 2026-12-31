package com.microinvest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.microinvest.fee.MonthlyFeeJob;
import com.jayway.jsonpath.JsonPath;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {
    "app.jwt.secret=secret-reserve-aux-tests-0123456789",
    "spring.datasource.password=non-utilise"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiIntegrationTest {
  @Container
  @ServiceConnection
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @Autowired private MockMvc mvc;
  @Autowired private MonthlyFeeJob feeJob;

  @Test
  void traiteLesTransactionsDeBoutEnBout() throws Exception {
    String token = registerAndLogin();
    String retraite = createAccount(token, "Retraite");
    String vacances = createAccount(token, "Vacances");

    String purchaseId = UUID.randomUUID().toString();
    purchase(token, purchaseId, "3.50").andExpect(status().isCreated())
        .andExpect(jsonPath("$.roundUp").value(0.50))
        .andExpect(jsonPath("$.accountId").value(retraite))
        .andExpect(jsonPath("$.created").doesNotExist());

    purchase(token, purchaseId, "3.50").andExpect(status().isOk());
    assertBalance(token, retraite, 0.50);

    purchase(token, UUID.randomUUID().toString(), "4.00").andExpect(status().isCreated());
    assertBalance(token, retraite, 0.50);

    mvc.perform(auth(put("/api/v1/accounts/{id}/default", vacances), token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isDefault").value(true));
    purchase(token, UUID.randomUUID().toString(), "0.10").andExpect(status().isCreated());
    purchase(token, UUID.randomUUID().toString(), "0.10").andExpect(status().isCreated());
    assertBalance(token, vacances, 1.80);

    YearMonth month = YearMonth.of(2026, 1);
    assertThat(feeJob.chargeAll(month)).isEqualTo(1);
    assertThat(feeJob.chargeAll(month)).isZero();
    assertBalance(token, vacances, 0.80);
    assertBalance(token, retraite, 0.50);

    String withdrawalId = UUID.randomUUID().toString();
    withdraw(token, vacances, withdrawalId, "0.40").andExpect(status().isCreated())
        .andExpect(jsonPath("$.taxAmount").value(0.06))
        .andExpect(jsonPath("$.netAmount").value(0.34))
        .andExpect(jsonPath("$.balanceAfter").value(0.40));
    withdraw(token, vacances, withdrawalId, "0.40").andExpect(status().isOk());
    assertBalance(token, vacances, 0.40);
    withdraw(token, vacances, "100.00").andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));

    mvc.perform(auth(get("/api/v1/accounts/{id}/transactions?page=0&size=2", retraite), token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(2)))
        .andExpect(jsonPath("$.content[0].type").value("PURCHASE"))
        .andExpect(jsonPath("$.content[1].type").value("ROUND_UP"))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @Test
  void isoleLesUtilisateurs() throws Exception {
    String owner = registerAndLogin();
    String accountId = createAccount(owner, "Retraite");
    String intruder = registerAndLogin();

    mvc.perform(auth(get("/api/v1/accounts/{id}/balance", accountId), intruder))
        .andExpect(status().isNotFound());
    mvc.perform(auth(get("/api/v1/accounts/{id}/transactions", accountId), intruder))
        .andExpect(status().isNotFound());
    mvc.perform(auth(put("/api/v1/accounts/{id}/default", accountId), intruder))
        .andExpect(status().isNotFound());
    withdraw(intruder, accountId, "1.00").andExpect(status().isNotFound());
  }

  @Test
  void renvoieDesErreursStandardisees() throws Exception {
    mvc.perform(get("/api/v1/accounts"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

    String token = registerAndLogin();
    purchase(token, UUID.randomUUID().toString(), "3.50").andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("NO_DEFAULT_ACCOUNT"));
    purchase(token, UUID.randomUUID().toString(), "-1").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors.amount").exists());

    String accountId = createAccount(token, "Retraite");
    mvc.perform(auth(get("/api/v1/accounts/{id}/transactions?size=1000", accountId), token))
        .andExpect(status().isBadRequest());
  }

  private String registerAndLogin() throws Exception {
    String email = UUID.randomUUID() + "@example.com";
    json(post("/api/v1/users"), """
        {"email":"%s","fullName":"Awa Test","password":"motdepasse"}""".formatted(email))
        .andExpect(status().isCreated());
    String body = json(post("/api/v1/auth/login"), """
        {"email":"%s","password":"motdepasse"}""".formatted(email))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.accessToken");
  }

  private String createAccount(String token, String name) throws Exception {
    String body = json(auth(post("/api/v1/accounts"), token), """
        {"name":"%s"}""".formatted(name))
        .andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private ResultActions purchase(String token, String id, String amount) throws Exception {
    return json(auth(post("/api/v1/purchases"), token), """
        {"id":"%s","description":"Cafe","amount":%s}""".formatted(id, amount));
  }

  private ResultActions withdraw(String token, String accountId, String amount) throws Exception {
    return withdraw(token, accountId, UUID.randomUUID().toString(), amount);
  }

  private ResultActions withdraw(String token, String accountId, String id, String amount)
      throws Exception {
    return json(auth(post("/api/v1/accounts/{id}/withdrawals", accountId), token), """
        {"id":"%s","amount":%s}""".formatted(id, amount));
  }

  private void assertBalance(String token, String accountId, double expected) throws Exception {
    mvc.perform(auth(get("/api/v1/accounts/{id}/balance", accountId), token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.balance").value(expected));
  }

  private ResultActions json(MockHttpServletRequestBuilder request, String body) throws Exception {
    return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request,
                                                    String token) {
    return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
  }
}
