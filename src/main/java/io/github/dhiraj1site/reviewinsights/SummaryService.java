package io.github.dhiraj1site.reviewinsights;

import io.github.dhiraj1site.reviewinsights.SummaryRequest.Review;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * The model does the reading; everything that can be computed or checked is done here.
 * Counts and averages come from the request, and a quote is only passed on if it really
 * appears in one of the reviews the model attributed it to.
 */
@Service
public class SummaryService {

    private final Summarizer summarizer;

    public SummaryService(Summarizer summarizer) {
        this.summarizer = summarizer;
    }

    public ReviewSummary summarize(SummaryRequest request) {
        List<Review> reviews = request.reviews();
        ModelSummary model = summarizer.summarize(request.business(), reviews);

        List<ReviewSummary.Theme> themes = model.themes().stream()
                .map(theme -> checkTheme(theme, reviews))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(ReviewSummary.Theme::mentions).reversed())
                .toList();

        double average = reviews.stream().mapToInt(Review::rating).average().orElseThrow();
        return new ReviewSummary(
                reviews.size(), Math.round(average * 10) / 10.0, model.sentiment(), model.summary(), themes);
    }

    private static ReviewSummary.Theme checkTheme(ModelSummary.Theme theme, List<Review> reviews) {
        List<Review> cited = theme.reviewNumbers().stream()
                .distinct()
                .filter(number -> number >= 1 && number <= reviews.size())
                .map(number -> reviews.get(number - 1))
                .toList();
        if (cited.isEmpty()) {
            return null;
        }
        String quote = normalise(theme.quote());
        boolean quoteFound = !quote.isEmpty() && cited.stream().anyMatch(r -> normalise(r.text()).contains(quote));
        return new ReviewSummary.Theme(
                theme.name(), theme.sentiment(), cited.size(), quoteFound ? theme.quote().strip() : null);
    }

    /** Lower-cases, straightens curly quotes and collapses whitespace so trivial differences still match. */
    static String normalise(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT)
                .replace('’', '\'')
                .replace('‘', '\'')
                .replace('“', '"')
                .replace('”', '"')
                .replaceAll("\\s+", " ")
                .strip();
    }
}
