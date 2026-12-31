package com.microinvest.withdrawal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.microinvest.common.Outcome;
import com.microinvest.config.AppProperties;
import com.microinvest.exception.ApiException;
import com.microinvest.security.JwtConfig;
import com.microinvest.security.SecurityConfig;
import com.microinvest.security.SecurityErrorHandler;
import com.microinvest.withdrawal.dto.WithdrawalResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(controllers = WithdrawalController.class,
    properties = "app.jwt.secret=secret-reserve-aux-tests-0123456789")
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class})
@EnableConfigurationProperties(AppProperties.class)
class WithdrawalControllerTest {
  private final UUID userId = UUID.randomUUID();
  private final UUID accountId = UUID.randomUUID();
  private final String body = """
      {"id":"%s","amount":1.00}""".formatted(UUID.randomUUID());

  @Autowired private MockMvc mvc;
  @MockitoBean private WithdrawalService withdrawalService;

  @Test
  void repond201PourUnNouveauRetrait() throws Exception {
    when(withdrawalService.withdraw(eq(userId), eq(accountId), any()))
        .thenReturn(new Outcome.Created<>(withdrawal()));

    withdraw(body).andExpect(status().isCreated())
        .andExpect(jsonPath("$.netAmount").value(0.85));
  }

  @Test
  void repond200QuandLeRetraitExisteDeja() throws Exception {
    when(withdrawalService.withdraw(eq(userId), eq(accountId), any()))
        .thenReturn(new Outcome.AlreadyExists<>(withdrawal()));

    withdraw(body).andExpect(status().isOk());
  }

  @Test
  void detailleLesChampsInvalides() throws Exception {
    withdraw("""
        {"amount":-1}""")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors.id").exists())
        .andExpect(jsonPath("$.errors.amount").exists());
  }

  @Test
  void renvoieLeCodeDesErreursMetier() throws Exception {
    when(withdrawalService.withdraw(eq(userId), eq(accountId), any()))
        .thenThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS",
            "Solde insuffisant"));

    withdraw(body).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"))
        .andExpect(jsonPath("$.detail").value("Solde insuffisant"));
  }

  @Test
  void refuseUnJsonIllisible() throws Exception {
    withdraw("{\"amount\":").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void exigeUnJeton() throws Exception {
    mvc.perform(post("/api/v1/accounts/{id}/withdrawals", accountId)
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  private ResultActions withdraw(String json) throws Exception {
    return mvc.perform(post("/api/v1/accounts/{id}/withdrawals", accountId)
        .with(jwt().jwt(token -> token.subject(userId.toString())))
        .contentType(MediaType.APPLICATION_JSON)
        .content(json));
  }

  private static WithdrawalResponse withdrawal() {
    return new WithdrawalResponse(UUID.randomUUID(), new BigDecimal("1.00"),
        new BigDecimal("0.15"), new BigDecimal("0.85"), new BigDecimal("9.00"), Instant.now());
  }
}
