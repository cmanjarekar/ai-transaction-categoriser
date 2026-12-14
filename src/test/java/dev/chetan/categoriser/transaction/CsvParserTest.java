package dev.chetan.categoriser.transaction;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvParserTest {

    private static List<Transaction> parse(String csv) throws Exception {
        return CsvParser.parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void parsesRowsIncludingQuotedCommas() throws Exception {
        List<Transaction> rows = parse("""
                date,description,amount
                2026-11-01,TESCO,-54.20
                2026-11-02,"SHOP, LONDON",-3.00
                """);
        assertThat(rows).hasSize(2);
        assertThat(rows.get(1).description()).isEqualTo("SHOP, LONDON");
        assertThat(rows.get(0).amount()).isEqualByComparingTo(new BigDecimal("-54.20"));
    }

    @Test
    void rejectsWrongHeader() {
        assertThatThrownBy(() -> parse("foo,bar\n1,2"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("header");
    }

    @Test
    void reportsBadLineNumber() {
        assertThatThrownBy(() -> parse("date,description,amount\n2026-11-01,TESCO,abc"))
                .hasMessageContaining("Line 2");
    }
}
