package com.microinvest.transaction;

import com.microinvest.account.Account;
import com.microinvest.purchase.Purchase;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "account_transactions")
public class AccountTransaction {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "account_id", nullable = false, updatable = false)
  private Account account;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private TransactionType type;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal taxAmount;

  @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
  private BigDecimal balanceAfter;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "purchase_id", updatable = false)
  private Purchase purchase;

  @Column(name = "fee_period")
  private LocalDate feePeriod;

  @Column(name = "request_id", updatable = false)
  private UUID requestId;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected AccountTransaction() {}

  private AccountTransaction(Account account, TransactionType type, BigDecimal amount,
                             BigDecimal taxAmount, Purchase purchase, LocalDate feePeriod,
                             Instant createdAt) {
    this.account = account;
    this.type = type;
    this.amount = amount;
    this.taxAmount = taxAmount;
    this.balanceAfter = account.getBalance();
    this.purchase = purchase;
    this.feePeriod = feePeriod;
    this.createdAt = createdAt;
  }

  public static AccountTransaction roundUp(Account account, Purchase purchase, Instant now) {
    return new AccountTransaction(account, TransactionType.ROUND_UP, purchase.getRoundUp(),
        BigDecimal.ZERO, purchase, null, now);
  }

  public static AccountTransaction monthlyFee(Account account, BigDecimal fee,
                                              LocalDate feePeriod, Instant now) {
    return new AccountTransaction(account, TransactionType.MONTHLY_FEE, fee,
        BigDecimal.ZERO, null, feePeriod, now);
  }

  public static AccountTransaction withdrawal(Account account, UUID requestId,
                                              BigDecimal amount, BigDecimal tax, Instant now) {
    AccountTransaction transaction = new AccountTransaction(account, TransactionType.WITHDRAWAL,
        amount, tax, null, null, now);
    transaction.requestId = requestId;
    return transaction;
  }

  public UUID getId() { return id; }
  public Account getAccount() { return account; }
  public TransactionType getType() { return type; }
  public BigDecimal getAmount() { return amount; }
  public BigDecimal getTaxAmount() { return taxAmount; }
  public BigDecimal getBalanceAfter() { return balanceAfter; }
  public Purchase getPurchase() { return purchase; }
  public LocalDate getFeePeriod() { return feePeriod; }
  public UUID getRequestId() { return requestId; }
  public Instant getCreatedAt() { return createdAt; }
}
