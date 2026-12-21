# FinLedger

FinLedger is a personal finance REST API built with Java 21, Spring Boot and PostgreSQL. Users can register, sign in and manage their own financial accounts.

**Tech stack:** Java 21 · Spring Boot 4.2 · PostgreSQL 16 · Flyway · Spring Security (JWT) · JUnit 5 · Mockito · Testcontainers · GitHub Actions

**In development.** Authentication, category management and account management are available on `main`. Deposits, withdrawals, transfers and budget reports are planned.

## How account access works

The API takes the user ID from the authenticated principal. When a user requests or closes an account, the service looks it up by both account ID and owner ID.

For example, if Ana creates account 42, her request to `GET /api/v1/accounts/42` returns `200 OK`. If another user requests the same account or tries to close it, the API returns `404 Not Found`.

[Account service](src/main/java/com/finledger/account/AccountService.java) · [Integration test](src/test/java/com/finledger/security/AuthIntegrationTest.java) — `accounts_shouldBeIsolatedBetweenUsers`

## Run locally

Install JDK 21 and start Docker with Compose support. From the repository root, start PostgreSQL, then run the application with the Maven wrapper.

```sh
docker compose up -d
./mvnw spring-boot:run
```

On Linux or macOS, if `./mvnw` reports `Permission denied`, run `chmod +x mvnw` once.

On Windows PowerShell, use `.\mvnw.cmd` instead of `./mvnw`. PostgreSQL uses port 5432. Flyway applies schema migrations on startup. The default configuration is for local development only.

## API

Base URL: `http://localhost:8080/api/v1`

| Method | Path | Action |
| --- | --- | --- |
| POST | `/auth/register` | Register and receive an access token |
| POST | `/auth/login` | Sign in and receive an access token |
| POST | `/accounts` | Create an account |
| GET | `/accounts` | List your accounts |
| GET | `/accounts/{id}` | View an account |
| PATCH | `/accounts/{id}/close` | Close an account |
| GET | `/categories` | List categories |
| GET | `/categories/{id}` | View a category |
| POST | `/categories` | Create a category |
| PUT | `/categories/{id}` | Update a category |
| DELETE | `/categories/{id}` | Delete a category |

For protected endpoints, send the returned `accessToken` in the `Authorization: Bearer <token>` header.

## Run the tests

With Docker running, execute:

```sh
./mvnw verify
```

On Windows PowerShell, use `.\mvnw.cmd verify`. Testcontainers starts a separate PostgreSQL instance for integration tests. The tests cover invalid credentials, missing or invalid tokens, account ownership and repeated account closure.

The project uses JUnit 5, Mockito and MockMvc. GitHub Actions runs Maven verification on pushes and pull requests to `main`.
