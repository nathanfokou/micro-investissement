package com.microinvest.purchase.dto;

import com.microinvest.purchase.Purchase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PurchaseResponse(UUID id, UUID accountId, String description, BigDecimal amount,
                               BigDecimal roundUp, Instant createdAt) {
  public static PurchaseResponse from(Purchase purchase) {
    return new PurchaseResponse(purchase.getId(), purchase.getAccount().getId(),
        purchase.getDescription(), purchase.getAmount(), purchase.getRoundUp(),
        purchase.getCreatedAt());
  }
}
