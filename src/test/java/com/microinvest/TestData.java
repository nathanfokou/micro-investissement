package com.microinvest;

import com.microinvest.account.Account;
import com.microinvest.config.AppProperties;
import com.microinvest.user.User;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

public final class TestData {
  public static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
  public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

  private TestData() {}

  public static AppProperties properties() {
    return new AppProperties(
        new AppProperties.Jwt("0123456789abcdef0123456789abcdef", Duration.ofHours(1), "test"),
        new AppProperties.Cors(List.of()),
        new AppProperties.Invest(new BigDecimal("1.00"), new BigDecimal("0.15")));
  }

  public static User user() {
    return new User("awa@example.com", "Awa Test", "hash", NOW);
  }

  public static Account account(String balance) {
    Account account = new Account(user(), "Retraite", true, NOW);
    BigDecimal amount = new BigDecimal(balance);
    if (amount.signum() > 0) {
      account.credit(amount);
    }
    return account;
  }
}
