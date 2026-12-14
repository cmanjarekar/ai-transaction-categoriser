package dev.chetan.categoriser.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One row from the uploaded statement. Negative amount = money out, positive = money in. */
public record Transaction(LocalDate date, String description, BigDecimal amount) {
}
