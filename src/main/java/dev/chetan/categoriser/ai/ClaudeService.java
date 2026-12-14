package dev.chetan.categoriser.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlockParam;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Thin wrapper around the Anthropic Java SDK.
 *
 * <p>Uses <b>structured outputs</b>: we pass a Java record type, the SDK derives a JSON schema
 * from it, and Claude's reply is guaranteed to match that schema, so we get a typed object back
 * instead of parsing free text.
 */
@Service
public class ClaudeService {

    private final AnthropicClient client;
    private final ClaudeProperties props;

    public ClaudeService(AnthropicClient client, ClaudeProperties props) {
        this.client = client;
        this.props = props;
    }

    public <T> AiResult<T> structured(String systemPrompt, String userMessage, Class<T> type) {
        return structured(systemPrompt,
                List.of(ContentBlockParam.ofText(TextBlockParam.builder().text(userMessage).build())), type);
    }

    /** Content blocks let one message mix text with documents (PDFs) or images. */
    public <T> AiResult<T> structured(String systemPrompt, List<ContentBlockParam> content, Class<T> type) {
        long start = System.currentTimeMillis();

        StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(props.maxTokens())
                .system(systemPrompt)
                .addUserMessageOfContentBlockParams(content)
                .outputConfig(type)
                .build();

        var response = client.messages().create(params);

        if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new AiException("Claude declined this request.");
        }
        if (response.stopReason().filter(StopReason.MAX_TOKENS::equals).isPresent()) {
            throw new AiException("Response was cut off. Send less input per request or raise claude.max-tokens.");
        }

        T value = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new AiException("Claude returned no structured output."));

        return new AiResult<>(value,
                response.usage().inputTokens(),
                response.usage().outputTokens(),
                System.currentTimeMillis() - start);
    }
}
