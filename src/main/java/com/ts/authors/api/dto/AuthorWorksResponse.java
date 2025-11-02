package com.ts.authors.api.dto;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AuthorWorksResponse {

    Long authorId;

    @Builder.Default
    List<String> works = Collections.emptyList();
}
