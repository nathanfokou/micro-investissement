package com.microinvest.transaction;

import com.microinvest.account.AccountRepository;
import com.microinvest.exception.NotFoundException;
import com.microinvest.transaction.dto.HistoryItemResponse;
import com.microinvest.transaction.dto.PageResponse;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoryService {
  private final AccountRepository accountRepository;
  private final HistoryRepository historyRepository;

  public HistoryService(AccountRepository accountRepository, HistoryRepository historyRepository) {
    this.accountRepository = accountRepository;
    this.historyRepository = historyRepository;
  }

  @Transactional(readOnly = true)
  public PageResponse<HistoryItemResponse> history(UUID userId, UUID accountId,
                                                   int page, int size) {
    if (!accountRepository.existsByIdAndUserId(accountId, userId)) {
      throw new NotFoundException("Compte introuvable");
    }
    return PageResponse.of(historyRepository.findPage(accountId, page, size),
        page, size, historyRepository.count(accountId));
  }
}
