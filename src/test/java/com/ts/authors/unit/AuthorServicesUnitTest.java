package com.ts.authors.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ts.authors.api.dto.AuthorResponse;
import com.ts.authors.api.dto.AuthorWorksResponse;
import com.ts.authors.exception.OpenLibraryClientException;
import com.ts.authors.exception.ResourceNotFoundException;
import com.ts.authors.openlibrary.OpenLibraryClient;
import com.ts.authors.openlibrary.dto.OpenLibraryAuthorDto;
import com.ts.authors.openlibrary.dto.OpenLibraryWorkDto;
import com.ts.authors.persistence.entity.AuthorEntity;
import com.ts.authors.persistence.entity.AuthorWorkEntity;
import com.ts.authors.persistence.repository.AuthorRepository;
import com.ts.authors.persistence.repository.AuthorWorkRepository;
import com.ts.authors.service.AuthorService;
import com.ts.authors.service.AuthorWorkService;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private OpenLibraryClient openLibraryClient;

    @InjectMocks
    private AuthorService authorService;

    @Test
    void searchAuthors_blankName_returnsEmpty() {
        List<AuthorResponse> result = authorService.searchAuthors("   ");

        assertThat(result).isEmpty();
        verify(authorRepository, never()).findByNameContainingIgnoreCase(any());
    }

    @Test
    void searchAuthors_whenAuthorsInDb_returnsExistingAuthors() {
        AuthorEntity entity = new AuthorEntity();
        entity.setId(1L);
        entity.setName("Test Author");

        when(authorRepository.findByNameContainingIgnoreCase("test"))
                .thenReturn(List.of(entity));

        List<AuthorResponse> result = authorService.searchAuthors("test");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Test Author");
        verify(openLibraryClient, never()).searchAuthors(any());
    }

    @Test
    void searchAuthors_whenNotInDb_fetchesAndSavesFromExternal() {
        when(authorRepository.findByNameContainingIgnoreCase("rowling"))
                .thenReturn(List.of());

        OpenLibraryAuthorDto doc = new OpenLibraryAuthorDto();
        doc.setKey("/authors/OL12345A");
        doc.setName("J. K. Rowling");

        when(openLibraryClient.searchAuthors("rowling"))
                .thenReturn(List.of(doc));

        ArgumentCaptor<AuthorEntity> entityCaptor = ArgumentCaptor.forClass(AuthorEntity.class);
        when(authorRepository.save(any(AuthorEntity.class))).thenAnswer(invocation -> {
            AuthorEntity saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });
        when(authorRepository.findByExternalId("OL12345A"))
                .thenReturn(Optional.empty());

        List<AuthorResponse> result = authorService.searchAuthors("rowling");

        assertThat(result).hasSize(1);
        AuthorResponse response = result.get(0);
        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getName()).isEqualTo("J. K. Rowling");

        verify(authorRepository).save(entityCaptor.capture());
        AuthorEntity savedEntity = entityCaptor.getValue();
        assertThat(savedEntity.getExternalId()).isEqualTo("OL12345A");
        assertThat(savedEntity.getName()).isEqualTo("J. K. Rowling");
    }

    @Test
    void searchAuthors_whenExternalReturnsEmpty_throwsResourceNotFound() {
        when(authorRepository.findByNameContainingIgnoreCase("unknown"))
                .thenReturn(List.of());
        when(openLibraryClient.searchAuthors("unknown"))
                .thenReturn(List.of());

        assertThatThrownBy(() -> authorService.searchAuthors("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authors with name 'unknown' not found");

        verify(authorRepository, never()).save(any());
    }

    @Test
    void searchAuthors_whenClientFails_propagatesException() {
        when(authorRepository.findByNameContainingIgnoreCase("tolkien"))
                .thenReturn(List.of());
        when(openLibraryClient.searchAuthors("tolkien"))
                .thenThrow(new OpenLibraryClientException("boom"));

        assertThatThrownBy(() -> authorService.searchAuthors("tolkien"))
                .isInstanceOf(OpenLibraryClientException.class)
                .hasMessage("boom");
    }
}

@ExtendWith(MockitoExtension.class)
class AuthorWorkServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private AuthorWorkRepository authorWorkRepository;

    @Mock
    private OpenLibraryClient openLibraryClient;

    @InjectMocks
    private AuthorWorkService authorWorkService;

    private AuthorEntity author;

    @BeforeEach
    void setUp() {
        author = new AuthorEntity();
        author.setId(100L);
        author.setExternalId("OL123");
        author.setName("Test Author");
    }

    @Test
    void getAuthorWorks_authorNotFound_throwsNotFound() {
        when(authorRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorWorkService.getAuthorWorks(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Author with id 999 not found");

        verify(authorWorkRepository, never()).findByAuthor_Id(any());
    }

    @Test
    void getAuthorWorks_existingWorks_returnsFromDb() {
        when(authorRepository.findById(100L)).thenReturn(Optional.of(author));

        AuthorWorkEntity work = new AuthorWorkEntity();
        work.setAuthor(author);
        work.setTitle("Work One");

        when(authorWorkRepository.findByAuthor_Id(100L)).thenReturn(List.of(work));

        AuthorWorksResponse response = authorWorkService.getAuthorWorks(100L);

        assertThat(response.getAuthorId()).isEqualTo(100L);
        assertThat(response.getWorks()).containsExactly("Work One");
        verify(openLibraryClient, never()).fetchAuthorWorks(any());
    }

    @Test
    void getAuthorWorks_fetchesFromExternalAndSaves() {
        when(authorRepository.findById(100L)).thenReturn(Optional.of(author));
        when(authorWorkRepository.findByAuthor_Id(100L))
                .thenReturn(Collections.emptyList(), List.of(createWork(author, "OL456W", "External Work")));

        OpenLibraryWorkDto workDto = new OpenLibraryWorkDto();
        workDto.setKey("/works/OL456W");
        workDto.setTitle("External Work");

        when(openLibraryClient.fetchAuthorWorks("OL123"))
                .thenReturn(List.of(workDto));

        when(authorWorkRepository.existsByAuthor_IdAndExternalId(100L, "OL456W"))
                .thenReturn(false);

        ArgumentCaptor<AuthorWorkEntity> workCaptor = ArgumentCaptor.forClass(AuthorWorkEntity.class);
        when(authorWorkRepository.save(any(AuthorWorkEntity.class))).thenAnswer(invocation -> {
            AuthorWorkEntity saved = invocation.getArgument(0);
            saved.setId(500L);
            return saved;
        });

        AuthorWorksResponse response = authorWorkService.getAuthorWorks(100L);

        assertThat(response.getAuthorId()).isEqualTo(100L);
        assertThat(response.getWorks()).containsExactly("External Work");

        verify(authorWorkRepository).save(workCaptor.capture());
        AuthorWorkEntity saved = workCaptor.getValue();
        assertThat(saved.getExternalId()).isEqualTo("OL456W");
        assertThat(saved.getTitle()).isEqualTo("External Work");
    }

    @Test
    void getAuthorWorks_whenClientFails_propagatesException() {
        when(authorRepository.findById(100L)).thenReturn(Optional.of(author));
        when(authorWorkRepository.findByAuthor_Id(100L)).thenReturn(Collections.emptyList());
        when(openLibraryClient.fetchAuthorWorks("OL123"))
                .thenThrow(new OpenLibraryClientException("failure"));

        assertThatThrownBy(() -> authorWorkService.getAuthorWorks(100L))
                .isInstanceOf(OpenLibraryClientException.class)
                .hasMessage("failure");
    }

    private AuthorWorkEntity createWork(AuthorEntity author, String externalId, String title) {
        AuthorWorkEntity work = new AuthorWorkEntity();
        work.setAuthor(author);
        work.setExternalId(externalId);
        work.setTitle(title);
        return work;
    }
}
