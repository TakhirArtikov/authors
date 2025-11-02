package com.ts.authors.service;

import com.ts.authors.api.dto.AuthorResponse;
import com.ts.authors.exception.ResourceNotFoundException;
import com.ts.authors.openlibrary.OpenLibraryClient;
import com.ts.authors.openlibrary.dto.OpenLibraryAuthorDto;
import com.ts.authors.persistence.entity.AuthorEntity;
import com.ts.authors.persistence.repository.AuthorRepository;
import jakarta.transaction.Transactional;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final OpenLibraryClient openLibraryClient;

    public AuthorService(AuthorRepository authorRepository, OpenLibraryClient openLibraryClient) {
        this.authorRepository = authorRepository;
        this.openLibraryClient = openLibraryClient;
    }

    @Transactional
    public List<AuthorResponse> searchAuthors(String name) {
        String normalized = StringUtils.trimToNull(name);
        if (normalized == null) {
            return Collections.emptyList();
        }

        List<AuthorEntity> authors = authorRepository.findByNameContainingIgnoreCase(normalized);
        if (!authors.isEmpty()) {
            return authors.stream().map(this::mapAuthor).toList();
        }

        List<OpenLibraryAuthorDto> docs = openLibraryClient.searchAuthors(normalized);
        List<AuthorEntity> savedAuthors = docs.stream()
                .filter(Objects::nonNull)
                .map(this::upsertAuthor)
                .filter(Objects::nonNull)
                .toList();

        if (savedAuthors.isEmpty()) {
            throw new ResourceNotFoundException("Authors with name '%s' not found".formatted(normalized));
        }

        return savedAuthors.stream().map(this::mapAuthor).toList();
    }

    private AuthorResponse mapAuthor(AuthorEntity entity) {
        return AuthorResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .build();
    }

    private AuthorEntity upsertAuthor(OpenLibraryAuthorDto doc) {
        String externalId = extractKey(doc.getKey());
        if (externalId == null) {
            return null;
        }

        Optional<AuthorEntity> existingOptional = authorRepository.findByExternalId(externalId);
        AuthorEntity entity = existingOptional.orElseGet(AuthorEntity::new);
        entity.setExternalId(externalId);
        entity.setName(StringUtils.defaultIfBlank(doc.getName(), externalId));
        return authorRepository.save(entity);
    }

    private String extractKey(String key) {
        if (StringUtils.isBlank(key)) {
            return null;
        }
        int lastSlash = key.lastIndexOf('/') + 1;
        if (lastSlash <= 0 || lastSlash >= key.length()) {
            return key;
        }
        return key.substring(lastSlash);
    }
}
