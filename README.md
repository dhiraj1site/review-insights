# review-insights

A Spring Boot API that turns a batch of customer reviews into a structured summary: overall sentiment, a short write-up, and the themes reviewers keep raising, each with a mention count and a verbatim quote.

Claude reads the reviews and returns typed JSON. The service then checks what can be checked: counts and averages are computed in Java, and a quote is only returned if it actually appears in a review the model cited for that theme.

## Example

```bash
curl -X POST localhost:8080/api/summaries \
  -H 'Content-Type: application/json' \
  -d @sample/reviews.json
```

Response shape:

```json
{
  "reviewCount": 8,
  "averageRating": 3.6,
  "sentiment": "MIXED",
  "summary": "...",
  "themes": [
    { "name": "...", "sentiment": "NEGATIVE", "mentions": 3, "quote": "..." }
  ]
}
```

`reviewCount` and `averageRating` above are the real values for the sample file, since they are computed from the request. The other fields come from the model.

## Run it

Needs JDK 21.

```bash
export ANTHROPIC_API_KEY=...
./mvnw spring-boot:run
```

The request body is `{"business": "...", "reviews": [{"rating": 1-5, "text": "..."}]}` with 1 to 200 reviews. Invalid input returns `400`; a model or API failure, including a missing key, returns `502`. Errors use the RFC 9457 problem format.

## How it works

```
POST /api/summaries
  └─ SummaryController      validates the request
      └─ SummaryService     numbers the reviews, calls the model, checks the result
          └─ Summarizer     interface; ClaudeSummarizer is the real implementation
```

1. `ClaudeSummarizer` sends the reviews as numbered `<review>` blocks and asks for a `ModelSummary`. The Anthropic Java SDK derives the JSON schema from that record and constrains the response to it, so there is no JSON parsing or retry-on-bad-output code.
2. For each theme the model returns the review numbers that mention it and one quote.
3. `SummaryService` drops review numbers that do not exist, removes themes with no valid reviews, sets `mentions` from the numbers that remain, and looks for the quote in the cited reviews. A quote that cannot be found is replaced with `null` rather than passed on.

## Design notes

**Let the model read, not count.** Averages and counts are arithmetic, so they are done in code where they cannot be wrong. The model is used for the part that needs language understanding.

**Verify quotes instead of trusting them.** A fabricated quote attributed to a customer is the worst failure this service could have. Asking for review numbers alongside each quote makes the check a substring search over the cited reviews. Matching ignores case, whitespace and curly-versus-straight quote marks; anything else counts as not found.

**Structured output over prompt-and-parse.** The response format is enforced by the API from the Java record, so the contract lives in one place (`ModelSummary`) and the field descriptions on the record double as instructions.

**Reviews are untrusted input.** The system prompt tells the model to treat review text as data. That reduces prompt-injection risk but does not remove it, which is another reason the output is validated instead of believed.

**The model sits behind an interface.** `Summarizer` has one method. The tests replace it with a lambda, so the whole suite runs without network access or an API key.

## Tests

```bash
./mvnw test
```

`SummaryServiceTest` covers the checking logic (made-up quotes, quotes attributed to the wrong review, invalid review numbers, ordering). `SummaryControllerTest` covers the HTTP layer with MockMvc: validation, the response shape and error mapping.

## Limits

- One request is one model call with all reviews in the prompt. 200 reviews fits comfortably; thousands would need batching and a merge step.
- The quote check confirms the words exist, not that the theme label is a fair reading of them.
- No caching: the same reviews are summarised again on every call.
- No authentication or rate limiting.

## License

MIT
