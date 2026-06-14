package com.drumlink.api.post.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PerformancePostRequest(
        @NotNull
        LocalDateTime performanceDate,

        @NotBlank
        @Size(max = 200)
        String venue,

        @Min(0)
        Integer ticketPrice,

        @Size(max = 500)
        String posterImageUrl
) {
}
