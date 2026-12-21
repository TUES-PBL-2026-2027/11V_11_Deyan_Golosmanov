# SceneIt

SceneIt is a social web app for friends who love movies and shows. Users log what they watched,
rate it from 1 to 10, comment on each other's logs, follow their friends' activity and get
recommendations based on what their friends enjoyed.

This is a school project (TUES PBL 2026/2027). The backend is a Spring Boot 3 application on
Java 21 with a PostgreSQL database managed by Flyway migrations.

## Requirements

- Docker with Docker Compose (to run the app)
- Java 21 and Maven 3.9+ (to build and test without Docker)

## Running locally

1. Copy the example environment file and fill in your own values:

   ```bash
   cp .env.example .env
   ```

2. Build and start the database and the API:

   ```bash
   docker compose up --build
   ```

3. Check that the API is running:

   ```bash
   curl localhost:8080/api/health
   ```

   Expected response: `{"status":"ok","app":"SceneIt"}`

All credentials come from environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`TMDB_API_KEY`). The real `.env` file is gitignored and must never be committed.

## Running the tests

```bash
mvn test
```

The tests do not need a database.

## Package structure

All code lives under `src/main/java/bg/tues/sceneit/`:

| Package          | Responsibility                                                                  |
|------------------|---------------------------------------------------------------------------------|
| `controller`     | REST controllers. Map HTTP requests to service calls; no SQL or business rules. |
| `service`        | Business rules. Depend only on repository interfaces.                           |
| `domain`         | Core entities and value objects.                                                |
| `recommendation` | Recommendation logic based on friends' activity and ratings.                    |
| `event`          | Domain events (for example a new watch log) that feed the activity stream.      |
| `repository`     | Repository interfaces used by the service layer.                                |
| `persistence`    | Database implementations of the repository interfaces.                          |
| `catalog`        | Integration with the external movie and show catalog (TMDB).                    |

Layer rule: `controller -> service -> repository` interfaces.

Database migrations are in `src/main/resources/db/migration/` and run automatically on startup.
