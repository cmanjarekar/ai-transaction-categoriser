package dev.chetan.categoriser.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record CategoriseResponse(
        List<Row> rows,
        Map<String, BigDecimal> spendByCategory,
        long inputTokens,
        long outputTokens,
        long latencyMs) {

    public record Row(LocalDate date, String description, BigDecimal amount,
                      String category, double confidence, boolean unusual, String reason) {
    }
}
