package com.ts.authors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ts.authors.api.dto.ApiErrorResponse;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class JacksonInstantSerializationTest {

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void serializeApiErrorResponse() throws Exception {
        ApiErrorResponse resp = ApiErrorResponse.builder()
                .timestamp(Instant.now())
                .status(500)
                .error("Internal Server Error")
                .message("Something went wrong")
                .path("/v3/api-docs")
                .details(Map.of("k", "v"))
                .build();

        String json = objectMapper.writeValueAsString(resp);
        System.out.println(json);
    }
}

