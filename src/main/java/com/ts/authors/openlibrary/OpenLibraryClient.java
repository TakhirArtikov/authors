package com.ts.authors.openlibrary;

import com.ts.authors.openlibrary.dto.OpenLibraryAuthorDto;
import com.ts.authors.openlibrary.dto.OpenLibraryAuthorSearchResponse;
import com.ts.authors.openlibrary.dto.OpenLibraryWorkDto;
import com.ts.authors.openlibrary.dto.OpenLibraryWorksResponse;
import com.ts.authors.exception.OpenLibraryClientException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class OpenLibraryClient {

    private final WebClient webClient;
    private final Duration requestTimeout;

    public OpenLibraryClient(
            WebClient openLibraryWebClient,
            @Value("${app.openlibrary.timeout:5s}") Duration requestTimeout) {
        this.webClient = openLibraryWebClient;
        this.requestTimeout = requestTimeout;
    }

    public List<OpenLibraryAuthorDto> searchAuthors(String query) {
        try {
            OpenLibraryAuthorSearchResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/search/authors.json")
                            .queryParam("q", query)
                            .build())
                    .retrieve()
                    .bodyToMono(OpenLibraryAuthorSearchResponse.class)
                    .timeout(requestTimeout)
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        log.warn("OpenLibrary author search failed with status {}", ex.getStatusCode(), ex);
                        return Mono.empty();
                    })
                    .blockOptional()
                    .orElse(null);

            if (response == null || response.getDocs() == null) {
                return Collections.emptyList();
            }
            return response.getDocs();
        } catch (Exception ex) {
            log.error("OpenLibrary author search call failed", ex);
            throw new OpenLibraryClientException("Failed to search authors from Open Library", ex);
        }
    }

    public List<OpenLibraryWorkDto> fetchAuthorWorks(String authorKey) {
        try {
            OpenLibraryWorksResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/authors/{authorKey}/works.json")
                            .build(authorKey))
                    .retrieve()
                    .bodyToMono(OpenLibraryWorksResponse.class)
                    .timeout(requestTimeout)
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        log.warn("OpenLibrary works fetch failed with status {}", ex.getStatusCode(), ex);
                        return Mono.empty();
                    })
                    .blockOptional()
                    .orElse(null);

            if (response == null || response.getEntries() == null) {
                return Collections.emptyList();
            }
            return response.getEntries();
        } catch (Exception ex) {
            log.error("OpenLibrary works fetch call failed", ex);
            throw new OpenLibraryClientException("Failed to fetch author works from Open Library", ex);
        }
    }
}
