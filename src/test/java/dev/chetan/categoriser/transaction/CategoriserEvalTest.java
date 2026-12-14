package dev.chetan.categoriser.transaction;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import dev.chetan.categoriser.ai.ClaudeProperties;
import dev.chetan.categoriser.ai.ClaudeService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A small evaluation: runs the real model over hand-labelled transactions and measures accuracy.
 * Calls the paid API, so it only runs when ANTHROPIC_API_KEY is set
 * (run with: mvn test -Dtest=CategoriserEvalTest).
 */
@Tag("eval")
@EnabledIfEnvironmentVariable(named = "ANTHROPIC_API_KEY", matches = ".+")
class CategoriserEvalTest {

    @Test
    void accuracyOnLabelledSetIsAtLeast80Percent() throws Exception {
        List<Transaction> transactions = new ArrayList<>();
        List<String> expected = new ArrayList<>();
        try (var in = getClass().getResourceAsStream("/eval/labelled-transactions.csv");
             var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            reader.readLine(); // header
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> cols = CsvParser.splitLine(line);
                transactions.add(new Transaction(LocalDate.parse(cols.get(0)), cols.get(1), new BigDecimal(cols.get(2))));
                expected.add(cols.get(3));
            }
        }

        var claude = new ClaudeService(AnthropicOkHttpClient.fromEnv(), new ClaudeProperties("claude-opus-5-5", 16000));
        CategoriseResponse response = new TransactionCategoriser(claude).categorise(transactions);

        int correct = 0;
        for (int i = 0; i < expected.size(); i++) {
            String actual = response.rows().get(i).category();
            if (actual.equals(expected.get(i))) {
                correct++;
            } else {
                System.out.printf("MISS  %-35s expected=%-18s actual=%s%n", transactions.get(i).description(), expected.get(i), actual);
            }
        }
        double accuracy = (double) correct / expected.size();
        System.out.printf("Accuracy: %d/%d = %.0f%%, tokens in/out: %d/%d%n",
                correct, expected.size(), accuracy * 100, response.inputTokens(), response.outputTokens());
        assertThat(accuracy).isGreaterThanOrEqualTo(0.8);
    }
}
