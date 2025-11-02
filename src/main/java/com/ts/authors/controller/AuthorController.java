package com.ts.authors.controller;

import com.ts.authors.api.dto.AuthorResponse;
import com.ts.authors.api.dto.AuthorWorksResponse;
import com.ts.authors.service.AuthorService;
import com.ts.authors.service.AuthorWorkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/authors", produces = MediaType.APPLICATION_JSON_VALUE)
@Validated
public class AuthorController {

    private final AuthorService authorService;
    private final AuthorWorkService authorWorkService;

    public AuthorController(AuthorService authorService, AuthorWorkService authorWorkService) {
        this.authorService = authorService;
        this.authorWorkService = authorWorkService;
    }

    @Operation(summary = "Search authors", description = "Searches authors locally and falls back to Open Library when not found.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authors found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = AuthorResponse.class)))),
            @ApiResponse(responseCode = "404", description = "No authors found", content = @Content)
    })
    @GetMapping("/search")
    public List<AuthorResponse> searchAuthors(
            @Parameter(description = "Author name to search", required = true)
            @RequestParam("name") @NotBlank String name) {
        return authorService.searchAuthors(name);
    }

    @Operation(summary = "Get author works", description = "Returns works for the specified author. Falls back to Open Library if absent locally.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Works returned",
                    content = @Content(schema = @Schema(implementation = AuthorWorksResponse.class))),
            @ApiResponse(responseCode = "404", description = "Author not found", content = @Content)
    })
    @GetMapping("/{authorId}/works")
    public AuthorWorksResponse getAuthorWorks(@PathVariable("authorId") Long authorId) {
        return authorWorkService.getAuthorWorks(authorId);
    }
}
