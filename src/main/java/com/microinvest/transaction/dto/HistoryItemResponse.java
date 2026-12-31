package com.microinvest.transaction.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HistoryItemResponse(UUID id, String type, BigDecimal amount, BigDecimal roundUp,
                                  BigDecimal taxAmount, BigDecimal balanceAfter,
                                  UUID purchaseId, String description, Instant createdAt) {}
