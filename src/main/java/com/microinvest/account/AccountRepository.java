package com.microinvest.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, UUID> {
  Optional<Account> findByIdAndUserId(UUID id, UUID userId);

  boolean existsByIdAndUserId(UUID id, UUID userId);

  List<Account> findByUserIdOrderByCreatedAt(UUID userId);

  boolean existsByUserId(UUID userId);

  boolean existsByUserIdAndName(UUID userId, String name);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Account a where a.user.id = :userId and a.defaultAccount = true")
  Optional<Account> lockDefaultAccount(@Param("userId") UUID userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Account a where a.id = :id and a.user.id = :userId")
  Optional<Account> lockUserAccount(@Param("id") UUID id, @Param("userId") UUID userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Account a where a.id = :id")
  Optional<Account> lockById(@Param("id") UUID id);

  @Query("select a.id from Account a where a.status = :status")
  List<UUID> findIdsByStatus(@Param("status") AccountStatus status);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("""
      update Account a set a.defaultAccount = false, a.version = a.version + 1
      where a.user.id = :userId and a.defaultAccount = true
      """)
  void clearDefault(@Param("userId") UUID userId);
}
