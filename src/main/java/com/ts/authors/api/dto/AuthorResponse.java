package com.ts.authors.api.dto;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AuthorResponse {
    Long id;
    String name;
}
