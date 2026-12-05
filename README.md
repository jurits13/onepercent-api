# OnePercent API

REST API for a daily self-improvement tracker, built around the idea of getting 1% better every day. Each day you write a short log of what you did, tag it with categories, and mark whether you improved. The API tracks your streak and a compounding multiplier: every improved day multiplies it by 1.01, so 30 improved days give 1.01³⁰ ≈ 1.35.

This is the backend only. A frontend is planned.

## Tech stack

- Java 21, Spring Boot 4
- Spring Security with stateless JWT authentication
- Spring Data JPA, PostgreSQL
- Bean Validation, global exception handling
- JUnit 5 and Mockito (31 tests)
- Docker Compose for the database
- Swagger UI (springdoc-openapi) for API docs

## Running it locally

Requires Java 21 and Docker.

```bash
# 1. Start PostgreSQL
docker compose up -d

# 2. Create your local config (it is gitignored)
cp src/main/resources/application.properties.example src/main/resources/application.properties
#    then set jwt.secret to a random string of at least 32 characters

# 3. Run the API
./mvnw spring-boot:run
```

Open **http://localhost:8080/swagger-ui.html** to try the API in the browser: register, log in, click **Authorize** and paste the token.

Run the tests with `./mvnw test`.

## Endpoints

All endpoints except `/api/auth/**` need an `Authorization: Bearer <token>` header. Users only ever see and change their own data: asking for someone else's log or category returns 404.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Log in, returns a JWT |
| GET | `/api/users/me` | Current user |
| POST | `/api/categories` | Create a category (e.g. "Fitness", "Reading") |
| GET | `/api/categories` | List your categories |
| PUT | `/api/categories/{id}` | Rename a category |
| DELETE | `/api/categories/{id}` | Delete a category (logs using it are kept) |
| POST | `/api/logs` | Write today's log. Posting again the same day updates it |
| GET | `/api/logs` | All your logs, newest first |
| PUT | `/api/logs/{id}` | Edit any log, including past days |
| DELETE | `/api/logs/{id}` | Delete a log |
| GET | `/api/stats/dashboard` | Current and longest streak, multiplier, improved days, last 7 logs |

Example log:

```json
POST /api/logs
{
  "rawText": "30 minutes of reading before bed",
  "improvedToday": true,
  "categoryIds": ["<category-uuid>"]
}
```

## How the streak works

- One log per user per day, enforced by a unique constraint on `(user_id, date)`.
- **Writing today's log** updates the streak incrementally: if the last log was yesterday the streak grows by one, otherwise it restarts at 1. Re-posting on the same day only adjusts the multiplier if the "improved" flag changed.
- **Editing or deleting a past log** can change any part of the history, so the streak is then recalculated from all remaining logs: the current run of consecutive days, the longest run, and the multiplier (1.01 to the power of improved days).
- **Reading the dashboard** checks whether the streak is still alive. If the last log is older than yesterday, the current streak is reset to 0.

## Project structure

```
controller/   REST endpoints
service/      business logic (auth, logs and streaks, categories, stats)
repository/   Spring Data JPA repositories
entity/       User, GrowthLog, Category, Streak
dto/          request and response objects, so entities are never exposed directly
filter/       JWT authentication filter
exception/    custom exceptions and a global handler that returns consistent JSON errors
config/       security and OpenAPI configuration
```

## Next steps

- Frontend
- Use each user's time zone for "today" (currently the server's date is used)
- Statistics per category and over time
- Database migrations with Liquibase instead of `ddl-auto=update`
