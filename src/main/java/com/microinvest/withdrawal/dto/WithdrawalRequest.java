package com.microinvest.withdrawal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public record WithdrawalRequest(
    @Schema(description = "UUID généré par le client ; le renvoyer ne retire pas deux fois")
    @NotNull UUID id,
    @Schema(example = "10.00") @NotNull @Positive @Digits(integer = 15, fraction = 2)
    BigDecimal amount) {}
