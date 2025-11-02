package com.ts.authors.api.dto;

import java.time.Instant;
import java.util.Map;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ApiErrorResponse {

    Instant timestamp;
    int status;
    String error;
    String message;
    String path;
    @Builder.Default
    Map<String, String> details = Map.of();
}
