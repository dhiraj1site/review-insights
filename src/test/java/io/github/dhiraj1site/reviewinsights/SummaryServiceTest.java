package io.github.dhiraj1site.reviewinsights;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.dhiraj1site.reviewinsights.SummaryRequest.Review;
import java.util.List;
import org.junit.jupiter.api.Test;

class SummaryServiceTest {

    private static final List<Review> REVIEWS = List.of(
            new Review(5, "Great coffee and the staff were lovely."),
            new Review(2, "Waited  forty minutes for a flat white. Won’t be back."),
            new Review(4, "Lovely staff, a bit pricey."));

    private static ReviewSummary summarize(ModelSummary.Theme... themes) {
        Summarizer fake = (business, reviews) -> new ModelSummary(Sentiment.MIXED, "Summary.", List.of(themes));
        return new SummaryService(fake).summarize(new SummaryRequest("Maple Coffee", REVIEWS));
    }

    private static ModelSummary.Theme theme(String name, List<Integer> reviewNumbers, String quote) {
        return new ModelSummary.Theme(name, Sentiment.POSITIVE, reviewNumbers, quote);
    }

    @Test
    void countsAndAverageComeFromTheRequest() {
        ReviewSummary summary = summarize();

        assertThat(summary.reviewCount()).isEqualTo(3);
        assertThat(summary.averageRating()).isEqualTo(3.7);
        assertThat(summary.sentiment()).isEqualTo(Sentiment.MIXED);
    }

    @Test
    void keepsAQuoteThatAppearsInACitedReview() {
        ReviewSummary summary = summarize(theme("Staff", List.of(1, 3), "the staff were lovely"));

        assertThat(summary.themes().getFirst().quote()).isEqualTo("the staff were lovely");
        assertThat(summary.themes().getFirst().mentions()).isEqualTo(2);
    }

    @Test
    void dropsAQuoteTheModelMadeUp() {
        ReviewSummary summary = summarize(theme("Staff", List.of(1), "friendliest baristas in town"));

        assertThat(summary.themes().getFirst().quote()).isNull();
    }

    @Test
    void dropsAQuoteAttributedToTheWrongReview() {
        ReviewSummary summary = summarize(theme("Price", List.of(1), "a bit pricey"));

        assertThat(summary.themes().getFirst().quote()).isNull();
    }

    @Test
    void matchesQuotesDespiteCaseSpacingAndCurlyQuotes() {
        ReviewSummary summary = summarize(theme("Wait", List.of(2), "waited forty minutes for a flat white. Won't be back."));

        assertThat(summary.themes().getFirst().quote()).isNotNull();
    }

    @Test
    void ignoresReviewNumbersThatDoNotExist() {
        ReviewSummary summary = summarize(
                theme("Staff", List.of(1, 1, 3, 9, 0), "lovely"),
                theme("Parking", List.of(7), "no parking"));

        assertThat(summary.themes()).hasSize(1);
        assertThat(summary.themes().getFirst().mentions()).isEqualTo(2);
    }

    @Test
    void ordersThemesByMentions() {
        ReviewSummary summary = summarize(
                theme("Price", List.of(3), "pricey"),
                theme("Staff", List.of(1, 3), "lovely"));

        assertThat(summary.themes()).extracting(ReviewSummary.Theme::name).containsExactly("Staff", "Price");
    }

    @Test
    void promptNumbersReviewsFromOne() {
        String prompt = ClaudeSummarizer.buildPrompt("Maple Coffee", REVIEWS);

        assertThat(prompt).startsWith("Reviews for Maple Coffee:");
        assertThat(prompt).contains("<review number=\"1\" rating=\"5\">\nGreat coffee");
        assertThat(prompt).contains("<review number=\"3\" rating=\"4\">");
    }
}
