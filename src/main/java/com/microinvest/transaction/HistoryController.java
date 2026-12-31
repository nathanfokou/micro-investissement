package com.microinvest.transaction;

import com.microinvest.security.CurrentUserId;
import com.microinvest.transaction.dto.HistoryItemResponse;
import com.microinvest.transaction.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Historique")
@RestController
@RequestMapping("/api/v1/accounts/{accountId}/transactions")
public class HistoryController {
  private final HistoryService historyService;

  public HistoryController(HistoryService historyService) {
    this.historyService = historyService;
  }

  @Operation(summary = "Historique paginé : achats, arrondis investis, frais et retraits")
  @GetMapping
  public PageResponse<HistoryItemResponse> history(
      @CurrentUserId UUID userId,
      @PathVariable UUID accountId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return historyService.history(userId, accountId, page, size);
  }
}
