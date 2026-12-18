package io.github.dhiraj1site.reviewinsights;

import io.github.dhiraj1site.reviewinsights.SummaryRequest.Review;
import java.util.List;

public interface Summarizer {

    ModelSummary summarize(String business, List<Review> reviews);
}
