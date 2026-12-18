package io.github.dhiraj1site.reviewinsights;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(SummaryController.class)
@Import({SummaryService.class, SummaryControllerTest.Fakes.class})
class SummaryControllerTest {

    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        Summarizer fakeSummarizer() {
            return (business, reviews) -> {
                if (business.equals("Broken")) {
                    throw new SummarizerException("The summary request failed: overloaded");
                }
                return new ModelSummary(
                        Sentiment.POSITIVE,
                        "People like the coffee.",
                        List.of(new ModelSummary.Theme("Coffee", Sentiment.POSITIVE, List.of(1), "Great coffee")));
            };
        }
    }

    @Autowired
    private MockMvc mvc;

    private ResultActions send(String body) throws Exception {
        return mvc.perform(post("/api/summaries").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void returnsASummary() throws Exception {
        send("""
                {"business": "Maple Coffee", "reviews": [{"rating": 5, "text": "Great coffee."}, {"rating": 4, "text": "Nice."}]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(2))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.sentiment").value("POSITIVE"))
                .andExpect(jsonPath("$.themes[0].name").value("Coffee"))
                .andExpect(jsonPath("$.themes[0].mentions").value(1))
                .andExpect(jsonPath("$.themes[0].quote").value("Great coffee"));
    }

    @Test
    void rejectsARequestWithNoReviews() throws Exception {
        send("""
                {"business": "Maple Coffee", "reviews": []}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnOutOfRangeRating() throws Exception {
        send("""
                {"business": "Maple Coffee", "reviews": [{"rating": 9, "text": "Great."}]}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsAModelFailureAsBadGateway() throws Exception {
        send("""
                {"business": "Broken", "reviews": [{"rating": 5, "text": "Great."}]}
                """)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("The summary request failed: overloaded"));
    }
}
