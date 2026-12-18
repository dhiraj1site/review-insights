package io.github.dhiraj1site.reviewinsights;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SummaryRequest(
        @NotBlank @Size(max = 200) String business,
        @NotEmpty @Size(max = 200) List<@Valid Review> reviews) {

    public record Review(@Min(1) @Max(5) int rating, @NotBlank @Size(max = 5000) String text) {}
}
