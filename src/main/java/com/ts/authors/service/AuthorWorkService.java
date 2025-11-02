package com.ts.authors.service;

import com.ts.authors.api.dto.AuthorWorksResponse;
import com.ts.authors.exception.ResourceNotFoundException;
import com.ts.authors.openlibrary.OpenLibraryClient;
import com.ts.authors.openlibrary.dto.OpenLibraryWorkDto;
import com.ts.authors.persistence.entity.AuthorEntity;
import com.ts.authors.persistence.entity.AuthorWorkEntity;
import com.ts.authors.persistence.repository.AuthorRepository;
import com.ts.authors.persistence.repository.AuthorWorkRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
public class AuthorWorkService {

    private final AuthorRepository authorRepository;
    private final AuthorWorkRepository authorWorkRepository;
    private final OpenLibraryClient openLibraryClient;

    public AuthorWorkService(AuthorRepository authorRepository,
                             AuthorWorkRepository authorWorkRepository,
                             OpenLibraryClient openLibraryClient) {
        this.authorRepository = authorRepository;
        this.authorWorkRepository = authorWorkRepository;
        this.openLibraryClient = openLibraryClient;
    }

    @Transactional
    public AuthorWorksResponse getAuthorWorks(Long authorId) {
        AuthorEntity author = authorRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("Author with id %d not found".formatted(authorId)));
        List<AuthorWorkEntity> works = authorWorkRepository.findByAuthor_Id(authorId);
        if (!works.isEmpty()) {
            return mapWorks(author, works);
        }

        List<OpenLibraryWorkDto> externalWorks = openLibraryClient.fetchAuthorWorks(author.getExternalId());
        if (externalWorks.isEmpty()) {
            return AuthorWorksResponse.builder()
                    .authorId(authorId)
                    .build();
        }

        List<AuthorWorkEntity> saved = externalWorks.stream()
                .map(work -> upsertWork(author, work))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (saved.isEmpty()) {
            return AuthorWorksResponse.builder()
                    .authorId(author.getId())
                    .works(authorWorkRepository.findByAuthor_Id(authorId)
                            .stream()
                            .map(AuthorWorkEntity::getTitle)
                            .toList())
                    .build();
        }

        List<AuthorWorkEntity> allWorks = authorWorkRepository.findByAuthor_Id(authorId);
        return mapWorks(author, allWorks);
    }

    private AuthorWorksResponse mapWorks(AuthorEntity author, List<AuthorWorkEntity> works) {
        return AuthorWorksResponse.builder()
                .authorId(author.getId())
                .works(works.stream().map(AuthorWorkEntity::getTitle).toList())
                .build();
    }

    private AuthorWorkEntity upsertWork(AuthorEntity author, OpenLibraryWorkDto workDto) {
        String externalId = extractKey(workDto.getKey());
        if (StringUtils.isBlank(externalId)) {
            return null;
        }

        if (authorWorkRepository.existsByAuthor_IdAndExternalId(author.getId(), externalId)) {
            return null;
        }

        AuthorWorkEntity entity = new AuthorWorkEntity();
        entity.setAuthor(author);
        entity.setExternalId(externalId);
        entity.setTitle(StringUtils.defaultIfBlank(workDto.getTitle(), externalId));
        return authorWorkRepository.save(entity);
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
