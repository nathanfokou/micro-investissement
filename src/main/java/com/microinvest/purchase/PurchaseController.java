package com.microinvest.purchase;

import com.microinvest.common.Outcome;
import com.microinvest.purchase.dto.CreatePurchaseRequest;
import com.microinvest.purchase.dto.PurchaseResponse;
import com.microinvest.security.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Achats")
@RestController
@RequestMapping("/api/v1/purchases")
public class PurchaseController {
  private final PurchaseService purchaseService;

  public PurchaseController(PurchaseService purchaseService) {
    this.purchaseService = purchaseService;
  }

  @Operation(summary = "Enregistrer un achat et investir l'arrondi sur le compte par défaut")
  @ApiResponse(responseCode = "201", description = "Achat enregistré")
  @ApiResponse(responseCode = "200", description = "Achat déjà enregistré, rien n'est réinvesti")
  @PostMapping
  public ResponseEntity<PurchaseResponse> record(
      @CurrentUserId UUID userId, @Valid @RequestBody CreatePurchaseRequest request) {
    return switch (purchaseService.record(userId, request)) {
      case Outcome.Created(var purchase) ->
          ResponseEntity.status(HttpStatus.CREATED).body(purchase);
      case Outcome.AlreadyExists(var purchase) -> ResponseEntity.ok(purchase);
    };
  }
}
