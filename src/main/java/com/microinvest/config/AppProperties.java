package com.microinvest.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
    @Valid @NotNull Jwt jwt,
    @Valid @NotNull Cors cors,
    @Valid @NotNull Invest invest) {
  public record Jwt(
      @NotNull @Size(min = 32, message = "JWT_SECRET doit contenir au moins 32 caractères")
      String secret,
      @NotNull Duration ttl,
      @NotBlank String issuer) {}

  public record Cors(@NotNull List<String> allowedOrigins) {}

  public record Invest(
      @NotNull @Positive BigDecimal monthlyFee,
      @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal taxRate) {}
}
