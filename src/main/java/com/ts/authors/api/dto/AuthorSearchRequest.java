package com.ts.authors.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Value;

@Value
public class AuthorSearchRequest {

    @NotBlank
    String name;
}
