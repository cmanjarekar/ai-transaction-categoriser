package dev.chetan.categoriser.transaction;

import dev.chetan.categoriser.ai.AiResult;
import dev.chetan.categoriser.ai.ClaudeService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TransactionCategoriser {

    public static final List<String> CATEGORIES = List.of(
            "Groceries", "Dining", "Transport", "Travel", "Bills & Utilities", "Rent & Mortgage",
            "Shopping", "Entertainment", "Subscriptions", "Health", "Income", "Transfers", "Cash", "Other");

    /** Rows per request: keeps each answer well under the output limit. */
    private static final int BATCH_SIZE = 40;

    private static final String SYSTEM_PROMPT = """
            You are a UK personal-finance assistant. You categorise bank statement transactions.
            Allowed categories (use exactly one, spelled exactly like this): %s.
            Negative amounts are money out, positive amounts are money in (salary, refunds).
            Mark a transaction unusual only when there is a clear reason: far larger than similar
            transactions, a likely duplicate charge, or an unfamiliar or risky-looking merchant.
            Return one item for every transaction id you are given.
            """.formatted(String.join(", ", CATEGORIES));

    private final ClaudeService claude;

    public TransactionCategoriser(ClaudeService claude) {
        this.claude = claude;
    }

    public CategoriseResponse categorise(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            throw new IllegalArgumentException("The file has no transactions.");
        }
        List<CategoriseResponse.Row> rows = new ArrayList<>();
        long inTokens = 0, outTokens = 0, latency = 0;

        for (int from = 0; from < transactions.size(); from += BATCH_SIZE) {
            List<Transaction> batch = transactions.subList(from, Math.min(from + BATCH_SIZE, transactions.size()));
            AiResult<CategorisationResult> result = claude.structured(SYSTEM_PROMPT, toPrompt(batch), CategorisationResult.class);
            inTokens += result.inputTokens();
            outTokens += result.outputTokens();
            latency += result.latencyMs();
            rows.addAll(merge(batch, result.value()));
        }

        return new CategoriseResponse(rows, spendByCategory(rows), inTokens, outTokens, latency);
    }

    private static String toPrompt(List<Transaction> batch) {
        StringBuilder sb = new StringBuilder("Categorise these transactions (id | date | description | amount GBP):\n");
        for (int i = 0; i < batch.size(); i++) {
            Transaction t = batch.get(i);
            sb.append(i).append(" | ").append(t.date()).append(" | ").append(t.description())
                    .append(" | ").append(t.amount().toPlainString()).append('\n');
        }
        return sb.toString();
    }

    private static List<CategoriseResponse.Row> merge(List<Transaction> batch, CategorisationResult result) {
        Map<Integer, CategorisationResult.Item> byId = new LinkedHashMap<>();
        for (CategorisationResult.Item item : result.items()) {
            byId.put(item.id(), item);
        }
        Set<String> allowed = Set.copyOf(CATEGORIES);
        List<CategoriseResponse.Row> rows = new ArrayList<>();
        for (int i = 0; i < batch.size(); i++) {
            Transaction t = batch.get(i);
            CategorisationResult.Item item = byId.get(i);
            // Never trust model output blindly: fall back if an id is missing or a category is invented.
            String category = item != null && allowed.contains(item.category()) ? item.category() : "Other";
            rows.add(new CategoriseResponse.Row(t.date(), t.description(), t.amount(), category,
                    item != null ? item.confidence() : 0.0,
                    item != null && item.unusual(),
                    item != null ? item.reason() : "Not returned by the model"));
        }
        return rows;
    }

    private static Map<String, BigDecimal> spendByCategory(List<CategoriseResponse.Row> rows) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (CategoriseResponse.Row row : rows) {
            if (row.amount().signum() < 0) {
                totals.merge(row.category(), row.amount().negate(), BigDecimal::add);
            }
        }
        return totals;
    }
}
