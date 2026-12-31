package com.microinvest.account.dto;

import com.microinvest.account.Account;
import com.microinvest.account.AccountStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(UUID id, String name, BigDecimal balance, AccountStatus status,
                              boolean isDefault, Instant createdAt) {
  public static AccountResponse from(Account account) {
    return new AccountResponse(account.getId(), account.getName(), account.getBalance(),
        account.getStatus(), account.isDefaultAccount(), account.getCreatedAt());
  }
}
