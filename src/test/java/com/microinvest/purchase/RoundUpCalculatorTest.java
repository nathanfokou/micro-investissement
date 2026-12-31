package com.microinvest.purchase;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RoundUpCalculatorTest {
  @ParameterizedTest
  @CsvSource({"3.50,0.50", "4.00,0.00", "4,0.00", "0.01,0.99", "9.99,0.01", "12.3,0.70"})
  void arronditAuDollarSuperieur(BigDecimal amount, BigDecimal expected) {
    assertThat(RoundUpCalculator.roundUp(amount)).isEqualTo(expected);
  }
}
