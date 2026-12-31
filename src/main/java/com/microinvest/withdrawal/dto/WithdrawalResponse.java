package com.microinvest.withdrawal.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WithdrawalResponse(UUID transactionId, BigDecimal grossAmount, BigDecimal taxAmount,
                                 BigDecimal netAmount, BigDecimal balanceAfter,
                                 Instant createdAt) {}
