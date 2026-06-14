package com.drumlink.api.post.dto;

import com.drumlink.domain.post.PostCategory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PostCreateRequest(
        @NotNull
        PostCategory category,

        @NotBlank
        @Size(max = 200)
        String title,

        @NotBlank
        @Size(max = 10000)
        String content,

        @Size(max = 100)
        String region,

        @Valid
        PerformancePostRequest performance,

        @Valid
        RecruitPostRequest recruit
) {
}
