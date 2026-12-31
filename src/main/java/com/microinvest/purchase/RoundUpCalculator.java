package com.microinvest.purchase;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class RoundUpCalculator {
  private RoundUpCalculator() {}

  public static BigDecimal roundUp(BigDecimal amount) {
    return amount.setScale(0, RoundingMode.CEILING).subtract(amount).setScale(2);
  }
}
