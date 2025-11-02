# Authors Service

Simple Spring Boot application providing author lookup backed by MySQL with a fallback to the Open Library API.

## Prerequisites

- Java 21+
- Maven 3.9+
- MySQL 8.x (or compatible)

## Configuration

The application expects the following environment variables or JVM system properties:

- `DB_URL` (default: `jdbc:mysql://localhost:3306/authors?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: `password`)

Update `src/main/resources/application.properties` if you need different defaults.

## Database Migrations

Liquibase is configured with change sets under `src/main/resources/db/changelog/`. Tables are created automatically during application startup.

## Running Locally

```bash
./mvnw spring-boot:run
```

Alternatively, build a jar and run it:

```bash
./mvnw clean package
java -jar target/authors-0.0.1-SNAPSHOT.jar
```

### Using Docker Compose

Build the project and run the stack (application + MySQL) via Docker Compose:

```bash
./mvnw clean package
docker-compose up --build
```

The API will be available at `http://localhost:8080` (or the mapped host port if changed).

## API

- `GET /api/authors/search?name={query}`
  - Searches authors in the local database. If none found, falls back to Open Library search and persists results.
  - Response:
    ```json
    [
      {
        "id": 1,
        "name": "Author Name"
      }
    ]
    ```
- `GET /api/authors/{authorId}/works`
  - Returns works for a specific author. Falls back to Open Library when absent and persists results.
  - Response:
    ```json
    {
      "authorId": 1,
      "works": ["Work Title"]
    }
    ```

### OpenAPI Documentation

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI specification: `http://localhost:8080/v3/api-docs`

## Testing

Integration and service tests run against an in-memory H2 database:

```bash
./mvnw test
```

## Error Handling

Global exception handling standardizes error responses:

```json
{
  "timestamp": "2025-10-30T17:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Author with id 99 not found",
  "path": "/api/authors/99/works",
  "details": {}
}
```

- `ResourceNotFoundException` → `404 Not Found`
- `OpenLibraryClientException` → `502 Bad Gateway`
- Validation issues → `400 Bad Request` with field details

## Publishing to Git

1. Initialize a new repository:
   ```bash
   git init
   git add .
   git commit -m "Initial commit"
   ```
2. Create a repository on GitHub, GitLab, or Bitbucket.
3. Add the remote and push:
   ```bash
   git remote add origin <your-remote-url>
   git push -u origin main
   ```

## Notes

- External API documentation: <https://openlibrary.org/dev/docs/api/authors>
- Default Open Library base URL and timeout can be adjusted through `app.openlibrary.base-url` and `app.openlibrary.timeout` properties.
