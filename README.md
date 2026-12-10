# extensibility-service

Maven service generated with [Spring Initializr](https://start.spring.io) for group `com.poc`.

| Setting | Value |
| --- | --- |
| Spring Boot | 4.2.0 |
| Java | 21 |
| Packaging | jar |
| Package | `com.poc.extensibilityservice` |

Dependencies: Spring Web, JDBC, PostgreSQL, Flyway, Validation, Spring Cache, Caffeine, and Actuator.

Caffeine is `com.github.ben-manes.caffeine:caffeine`, with the version managed by Spring Boot 4.2.0. Initializr’s Boot 4 catalog has no Caffeine dependency id, so that library is declared in `pom.xml`. `spring.cache.type=caffeine` selects it as the cache provider.

## Requirements

- Java 21
- PostgreSQL, for running the application

## Build

```bash
./mvnw -DskipTests package
```

The Maven wrapper downloads Maven 3.10.2 on first use.

## Run

The process needs a PostgreSQL datasource before it will start. Put this in `src/main/resources/application.properties`, or pass the same keys as environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/extensibility
spring.datasource.username=extensibility
spring.datasource.password=extensibility
```

```bash
./mvnw spring-boot:run
```

Flyway applies SQL files from `src/main/resources/db/migration`. Actuator is served under `/actuator`.

`GET /metadata/objects/Opportunity` returns the Opportunity definition from `src/main/resources/metadata/Opportunity.json`, with any custom attributes stored in `attribute_customization` appended to `attributes`.

`POST /metadata/objects/Opportunity/attributes` creates a custom attribute. The service rejects a name that already exists on a standard or custom attribute, assigns the first unused extension column of the requested data type, and returns that attribute with HTTP 201.

`./mvnw test` uses an in-memory H2 database. Running the application still requires PostgreSQL.
