package com.microinvest.purchase.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record CreatePurchaseRequest(
    @Schema(description = "UUID généré par le client ; le renvoyer ne crée pas de doublon")
    @NotNull UUID id,
    @Schema(example = "Café") @Size(max = 255) String description,
    @Schema(example = "3.50") @NotNull @Positive @Digits(integer = 15, fraction = 2)
    BigDecimal amount) {}
