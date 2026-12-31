package com.microinvest.withdrawal;

import com.microinvest.common.Outcome;
import com.microinvest.security.CurrentUserId;
import com.microinvest.withdrawal.dto.WithdrawalRequest;
import com.microinvest.withdrawal.dto.WithdrawalResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Retraits")
@RestController
@RequestMapping("/api/v1/accounts/{accountId}/withdrawals")
public class WithdrawalController {
  private final WithdrawalService withdrawalService;

  public WithdrawalController(WithdrawalService withdrawalService) {
    this.withdrawalService = withdrawalService;
  }

  @Operation(summary = "Retirer des fonds (taxe de 15 % retenue)")
  @PostMapping
  public ResponseEntity<WithdrawalResponse> withdraw(
      @CurrentUserId UUID userId, @PathVariable UUID accountId,
      @Valid @RequestBody WithdrawalRequest request) {
    return switch (withdrawalService.withdraw(userId, accountId, request)) {
      case Outcome.Created(var withdrawal) ->
          ResponseEntity.status(HttpStatus.CREATED).body(withdrawal);
      case Outcome.AlreadyExists(var withdrawal) -> ResponseEntity.ok(withdrawal);
    };
  }
}
