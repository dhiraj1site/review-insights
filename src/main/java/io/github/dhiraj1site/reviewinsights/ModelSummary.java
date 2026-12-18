package io.github.dhiraj1site.reviewinsights;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** The shape the model is asked to return. Its JSON schema is derived from these records. */
public record ModelSummary(
        @JsonPropertyDescription("Overall sentiment across all reviews") Sentiment sentiment,
        @JsonPropertyDescription("Two or three plain sentences for the business owner") String summary,
        @JsonPropertyDescription("At most six themes, most mentioned first") List<Theme> themes) {

    public record Theme(
            @JsonPropertyDescription("Short label, such as 'Wait times'") String name,
            Sentiment sentiment,
            @JsonPropertyDescription("Numbers of the reviews that mention this theme") List<Integer> reviewNumbers,
            @JsonPropertyDescription("A short phrase copied word for word from one of those reviews") String quote) {}
}
