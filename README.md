# AI Transaction Categoriser

Upload a bank statement CSV. **Claude** sorts each transaction into a spending category, flags unusual payments (possible duplicates, oddly large amounts, risky merchants) and gives a short reason. The web page then shows a spending chart.

Built with **Java 21, Spring Boot 3 and the official [Anthropic Java SDK](https://github.com/anthropics/anthropic-sdk-java)**.

![screenshot](docs/screenshot.png) <!-- add a screenshot after your first run -->

## What this project demonstrates

| Skill | Where |
|---|---|
| Calling an LLM from Spring Boot | [`ClaudeService`](src/main/java/dev/chetan/categoriser/ai/ClaudeService.java) |
| **Structured outputs**: the model returns JSON that matches a Java record | [`CategorisationResult`](src/main/java/dev/chetan/categoriser/transaction/CategorisationResult.java) |
| Prompt design (system prompt, allowed values, clear rules) | [`TransactionCategoriser`](src/main/java/dev/chetan/categoriser/transaction/TransactionCategoriser.java) |
| Batching large inputs and validating model output | `TransactionCategoriser.categorise` / `merge` |
| Tracking token usage and latency per request | `AiResult`, shown in the UI |
| **An evaluation**: accuracy measured against a hand-labelled set | [`CategoriserEvalTest`](src/test/java/dev/chetan/categoriser/transaction/CategoriserEvalTest.java) |

## How it works

```
CSV upload ──► CsvParser ──► batches of 40 ──► Claude (structured output) ──► validate + merge ──► JSON + chart
```

1. The CSV is parsed into `Transaction` records.
2. Each batch is sent to Claude with a system prompt listing the allowed categories.
3. `.outputConfig(CategorisationResult.class)` tells the SDK to derive a JSON schema from the record. Claude's reply is guaranteed to match it, so there is no fragile text parsing.
4. The output is still validated: a category that isn't on the list becomes `Other`, and missing ids are handled.

## Run it

Prerequisites: JDK 21+ and Maven (or import into Eclipse/IntelliJ as a Maven project).

1. Get API access: run `ant auth login` (Anthropic CLI), **or** create a key in the [Claude Console](https://platform.claude.com) and set it:
   ```bash
   export ANTHROPIC_API_KEY=sk-ant-...      # Windows PowerShell: $env:ANTHROPIC_API_KEY="sk-ant-..."
   ```
2. Start the app:
   ```bash
   mvn spring-boot:run
   ```
3. Open http://localhost:8081 and upload [`sample-data/statement.csv`](sample-data/statement.csv).

API only:
```bash
curl -F file=@sample-data/statement.csv http://localhost:8081/api/categorise
```

## Run the evaluation

```bash
mvn test -Dtest=CategoriserEvalTest
```
It prints each miss and the overall accuracy, and fails below 80%. It calls the real API (a few pence), so it is skipped when `ANTHROPIC_API_KEY` is not set.

## Configuration

| Property | Default | Notes |
|---|---|---|
| `claude.model` | `claude-opus-5-5` | Any Claude model id |
| `claude.max-tokens` | `16000` | Max output tokens per request |

## Ideas to extend

- Let users correct a category, and add the corrections to the prompt as examples
- Store results in PostgreSQL and show month-on-month trends
- Replace the static page with a React + TypeScript front end
- Run large statements through the Message Batches API at 50% cost

## Security notes

- API keys are read from the environment and never committed (see `.gitignore`).
- Uploaded files are processed in memory and not stored.
- Use synthetic data only. Don't upload real bank statements to a public demo.
