package io.github.dhiraj1site.reviewinsights;

import java.util.List;

public record ReviewSummary(
        int reviewCount, double averageRating, Sentiment sentiment, String summary, List<Theme> themes) {

    /** `quote` is null when the model's quote could not be found in the reviews it cited. */
    public record Theme(String name, Sentiment sentiment, int mentions, String quote) {}
}
