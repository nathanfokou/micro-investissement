package com.microinvest.account;

import com.microinvest.exception.ApiException;
import com.microinvest.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;

@Entity
@Table(name = "accounts")
public class Account {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  private User user;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal balance;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private AccountStatus status;

  @Column(name = "is_default", nullable = false)
  private boolean defaultAccount;

  @Version
  @Column(nullable = false)
  private long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Account() {}

  public Account(User user, String name, boolean defaultAccount, Instant createdAt) {
    this.user = user;
    this.name = name;
    this.balance = new BigDecimal("0.00");
    this.status = AccountStatus.ACTIVE;
    this.defaultAccount = defaultAccount;
    this.createdAt = createdAt;
  }

  public void credit(BigDecimal amount) {
    requireActive();
    balance = balance.add(amount);
  }

  public void debit(BigDecimal amount) {
    requireActive();
    if (balance.compareTo(amount) < 0) {
      throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS",
          "Solde insuffisant");
    }
    balance = balance.subtract(amount);
  }

  public void makeDefault() {
    requireActive();
    defaultAccount = true;
  }

  private void requireActive() {
    if (status != AccountStatus.ACTIVE) {
      throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_CLOSED", "Ce compte est fermé");
    }
  }

  public UUID getId() { return id; }
  public User getUser() { return user; }
  public String getName() { return name; }
  public BigDecimal getBalance() { return balance; }
  public AccountStatus getStatus() { return status; }
  public boolean isDefaultAccount() { return defaultAccount; }
  public Instant getCreatedAt() { return createdAt; }
}
