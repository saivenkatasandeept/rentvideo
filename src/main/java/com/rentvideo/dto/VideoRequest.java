package com.rentvideo.dto;

import jakarta.validation.constraints.NotBlank;

public record VideoRequest(
        @NotBlank(message = "Title is required") String title,
        @NotBlank(message = "Director is required") String director,
        @NotBlank(message = "Genre is required") String genre,
        Boolean available // optional, defaults to true on create
) {
}
