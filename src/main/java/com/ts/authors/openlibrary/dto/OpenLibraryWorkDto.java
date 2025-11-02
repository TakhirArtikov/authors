package com.ts.authors.openlibrary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenLibraryWorkDto {

    @JsonProperty("key")
    private String key;

    @JsonProperty("title")
    private String title;
}
