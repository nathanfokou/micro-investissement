package com.microinvest.transaction;

import com.microinvest.transaction.dto.HistoryItemResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class HistoryRepository {
  private static final String PAGE_SQL = """
      SELECT id, type, amount, round_up, tax_amount, balance_after,
             purchase_id, description, created_at
      FROM (
        SELECT p.id, 'PURCHASE' AS type, p.amount, p.round_up,
               NULL::numeric AS tax_amount, NULL::numeric AS balance_after,
               p.id AS purchase_id, p.description, p.created_at, 0 AS step
        FROM purchases p
        WHERE p.account_id = :accountId
        UNION ALL
        SELECT t.id, t.type, t.amount, NULL::numeric, t.tax_amount, t.balance_after,
               t.purchase_id, NULL::varchar, t.created_at, 1
        FROM account_transactions t
        WHERE t.account_id = :accountId
      ) history
      ORDER BY created_at DESC, step DESC, id
      LIMIT :limit OFFSET :offset
      """;

  private static final String COUNT_SQL = """
      SELECT (SELECT count(*) FROM purchases WHERE account_id = :accountId)
           + (SELECT count(*) FROM account_transactions WHERE account_id = :accountId)
      """;

  private final JdbcClient jdbcClient;

  public HistoryRepository(JdbcClient jdbcClient) {
    this.jdbcClient = jdbcClient;
  }

  public List<HistoryItemResponse> findPage(UUID accountId, int page, int size) {
    return jdbcClient.sql(PAGE_SQL)
        .param("accountId", accountId)
        .param("limit", size)
        .param("offset", (long) page * size)
        .query(HistoryRepository::map)
        .list();
  }

  public long count(UUID accountId) {
    return jdbcClient.sql(COUNT_SQL)
        .param("accountId", accountId)
        .query(Long.class)
        .single();
  }

  private static HistoryItemResponse map(ResultSet rs, int rowNum) throws SQLException {
    return new HistoryItemResponse(
        rs.getObject("id", UUID.class),
        rs.getString("type"),
        rs.getBigDecimal("amount"),
        rs.getBigDecimal("round_up"),
        rs.getBigDecimal("tax_amount"),
        rs.getBigDecimal("balance_after"),
        rs.getObject("purchase_id", UUID.class),
        rs.getString("description"),
        rs.getObject("created_at", OffsetDateTime.class).toInstant());
  }
}
