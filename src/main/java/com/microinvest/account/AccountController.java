package com.microinvest.account;

import com.microinvest.account.dto.AccountResponse;
import com.microinvest.account.dto.BalanceResponse;
import com.microinvest.account.dto.CreateAccountRequest;
import com.microinvest.security.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Comptes d'investissement")
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
  private final AccountService accountService;

  public AccountController(AccountService accountService) {
    this.accountService = accountService;
  }

  @Operation(summary = "Créer un compte (le premier devient le compte par défaut)")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AccountResponse create(@CurrentUserId UUID userId,
                                @Valid @RequestBody CreateAccountRequest request) {
    return accountService.create(userId, request);
  }

  @Operation(summary = "Lister ses comptes")
  @GetMapping
  public List<AccountResponse> list(@CurrentUserId UUID userId) {
    return accountService.list(userId);
  }

  @Operation(summary = "Consulter le solde d'un compte")
  @GetMapping("/{accountId}/balance")
  public BalanceResponse balance(@CurrentUserId UUID userId, @PathVariable UUID accountId) {
    return accountService.balance(userId, accountId);
  }

  @Operation(summary = "Définir le compte par défaut, qui reçoit les arrondis")
  @PutMapping("/{accountId}/default")
  public AccountResponse setDefault(@CurrentUserId UUID userId, @PathVariable UUID accountId) {
    return accountService.setDefault(userId, accountId);
  }
}
