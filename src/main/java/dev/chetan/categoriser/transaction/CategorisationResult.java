package dev.chetan.categoriser.transaction;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * The JSON shape Claude must return. The SDK turns these records (and the descriptions)
 * into a JSON schema, so the descriptions double as instructions to the model.
 */
public record CategorisationResult(List<Item> items) {

    public record Item(
            @JsonPropertyDescription("The id of the transaction exactly as given in the input")
            int id,
            @JsonPropertyDescription("One category from the allowed list")
            String category,
            @JsonPropertyDescription("Confidence from 0.0 to 1.0")
            double confidence,
            @JsonPropertyDescription("True if the transaction looks unusual: very large, duplicated, odd merchant or odd time")
            boolean unusual,
            @JsonPropertyDescription("One short sentence explaining the category, and why it is unusual if it is")
            String reason) {
    }
}
