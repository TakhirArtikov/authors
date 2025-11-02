package com.ts.authors.openlibrary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenLibraryAuthorSearchResponse {

    @JsonProperty("docs")
    private List<OpenLibraryAuthorDto> docs;
}
