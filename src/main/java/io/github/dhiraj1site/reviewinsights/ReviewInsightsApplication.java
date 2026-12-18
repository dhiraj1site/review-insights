package io.github.dhiraj1site.reviewinsights;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ReviewInsightsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReviewInsightsApplication.class, args);
    }

    @Bean
    Summarizer summarizer(@Value("${anthropic.api-key}") String apiKey, @Value("${anthropic.model}") String model) {
        if (apiKey.isBlank()) {
            return (business, reviews) -> {
                throw new SummarizerException("ANTHROPIC_API_KEY is not set.");
            };
        }
        return new ClaudeSummarizer(apiKey, model);
    }
}
