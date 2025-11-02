package com.ts.authors.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ts.authors.persistence.entity.AuthorEntity;
import com.ts.authors.persistence.entity.AuthorWorkEntity;
import com.ts.authors.persistence.repository.AuthorRepository;
import com.ts.authors.persistence.repository.AuthorWorkRepository;
import java.io.IOException;
import java.util.List;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthorControllerIntegrationTest {

    private static MockWebServer mockWebServer;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private AuthorWorkRepository authorWorkRepository;

    @AfterAll
    static void shutdownServer() throws IOException {
        if (mockWebServer != null) {
            mockWebServer.shutdown();
            mockWebServer = null;
        }
    }

    @BeforeEach
    void setUp() {
        authorWorkRepository.deleteAll();
        authorRepository.deleteAll();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        if (mockWebServer == null) {
            mockWebServer = new MockWebServer();
            try {
                mockWebServer.start();
            } catch (IOException e) {
                throw new RuntimeException("Failed to start MockWebServer", e);
            }
        }
        registry.add("app.openlibrary.base-url", () -> mockWebServer.url("/").toString());
        registry.add("spring.liquibase.enabled", () -> true);
    }

    @Test
    void searchAuthors_whenNotInDb_fetchesFromOpenLibraryAndPersists() throws Exception {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody("{" +
                        "\"docs\":[{" +
                        "\"key\":\"/authors/OL12345A\",\"name\":\"Sample Author\"" +
                        "}]" +
                        "}"));

        String json = mockMvc.perform(get("/api/authors/search").param("name", "Sample"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<JsonNode> authors = objectMapper.readTree(json).findValues("name");
        assertThat(authors).hasSize(1);
        assertThat(authors.get(0).asText()).isEqualTo("Sample Author");

        List<AuthorEntity> saved = authorRepository.findAll();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getExternalId()).isEqualTo("OL12345A");
    }

    @Test
    void getAuthorWorks_whenMissingLocally_fetchesFromOpenLibraryAndPersists() throws Exception {
        AuthorEntity author = new AuthorEntity();
        author.setExternalId("OL6789A");
        author.setName("Author Works");
        author = authorRepository.save(author);

        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody("{" +
                        "\"entries\":[{" +
                        "\"key\":\"/works/OL1111W\",\"title\":\"Work Title\"" +
                        "}]" +
                        "}"));

        String json = mockMvc.perform(get("/api/authors/{id}/works", author.getId()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode node = objectMapper.readTree(json);
        assertThat(node.get("authorId").asLong()).isEqualTo(author.getId());
        assertThat(node.get("works")).hasSize(1);
        assertThat(node.get("works").get(0).asText()).isEqualTo("Work Title");

        List<AuthorWorkEntity> works = authorWorkRepository.findByAuthor_Id(author.getId());
        assertThat(works).hasSize(1);
        assertThat(works.get(0).getExternalId()).isEqualTo("OL1111W");
    }
}
