package com.microinvest.purchase;

import com.microinvest.account.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "purchases")
public class Purchase implements Persistable<UUID> {
  @Id
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "account_id", nullable = false, updatable = false)
  private Account account;

  private String description;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(name = "round_up", precision = 19, scale = 2, insertable = false, updatable = false)
  private BigDecimal roundUp;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Transient
  private boolean isNew = true;

  protected Purchase() {}

  public Purchase(UUID id, Account account, String description, BigDecimal amount,
                  Instant createdAt) {
    this.id = id;
    this.account = account;
    this.description = description;
    this.amount = amount.setScale(2);
    this.roundUp = RoundUpCalculator.roundUp(amount);
    this.createdAt = createdAt;
  }

  @PostLoad
  @PostPersist
  void markNotNew() {
    isNew = false;
  }

  @Override
  public UUID getId() { return id; }

  @Override
  public boolean isNew() { return isNew; }

  public Account getAccount() { return account; }
  public String getDescription() { return description; }
  public BigDecimal getAmount() { return amount; }
  public BigDecimal getRoundUp() { return roundUp; }
  public Instant getCreatedAt() { return createdAt; }
}
