# FinLedger — Arhitektura, Standardi i Plan Rada

## 1. Pregled i tehnološki stek
- **Domen:** FinTech backend za račune, transakcije, budžete i izveštaje (modularni monolit, **Package-by-Feature**).
- **Java:** Eclipse Temurin JDK 21.0.13.1 LTS.
- **Framework:** Spring Boot 4.2.0 (Maven Wrapper `.\mvnw.cmd`), Hibernate ORM 7.4.15.Final.
- **Baza:** PostgreSQL 16 (`postgres:16-alpine` u Docker Compose `finledger-postgres`), Flyway migracije (`V1__init_schema.sql`).

## 2. Obavezna pravila arhitekture i koda
1. **Paketi (Package-by-Feature):** `com.finledger.user`, `.account`, `.category`, `.transaction`, `.budget`, `.exception` (kasnije `.security`).
2. **Granica slojeva:** `Controller -> Service -> Repository`. JPA `@Entity` klase NIKADA ne izlaze iz `Service` sloja u kontrolere.
3. **DTO-ovi:** Isključivo Java 21 `record` klase sa Jakarta Bean Validation anotacijama (`@NotBlank`, `@NotNull`, `@Size`, `@Pattern`).
4. **Bez Lombok-a:** Pišemo čistu Javu (bez `@Data`, `@Getter`, `@RequiredArgsConstructor`).
5. **JPA/Hibernate:**
   - `ddl-auto: validate` (šemu menja isključivo Flyway; V1 se nikad ne edituje).
   - `open-in-view: false`.
   - Sve `@ManyToOne` veze su `FetchType.LAZY` (uz query-level strategiju učitavanja gde je potrebno).
   - `@Enumerated(EnumType.STRING)` (nikad `ORDINAL`), `Instant` za `TIMESTAMPTZ`.
   - Prazan `protected` konstruktor na entitetima; domenske metode za izmene umesto setera za sva polja.
6. **Novac i konkurentnost:** Isključivo `BigDecimal` (`NUMERIC(19, 4)`), `@Version` na `Account` (bez inicijalizacije u Javi), determinističko zaključavanje pri transferu, `idempotency_key` (`UNIQUE`) na `Transaction`.
7. **Obrada grešaka:** Centralizovani `GlobalExceptionHandler` (`@RestControllerAdvice`) sa RFC 7807 `ProblemDetail` odgovorima (`400`, `404`, `409`).
8. **Git:** Prirodne commit poruke na srpskom bez kvačica (`c, s, z, dj`).

## 3. Šema baze podataka (`V1__init_schema.sql` — primenjena v1)
- `users` (id, email UNIQUE, password_hash, full_name, role DEFAULT 'USER', created_at)
- `accounts` (id, user_id FK, account_number UNIQUE, currency VARCHAR(3), balance NUMERIC(19,4) CHECK >= 0, status DEFAULT 'ACTIVE', version BIGINT, created_at)
- `categories` (id, name UNIQUE, type CHECK INCOME/EXPENSE)
- `budgets` (id, user_id FK, category_id FK, monthly_limit > 0, month_year YYYY-MM, UNIQUE(user_id, category_id, month_year))
- `transactions` (id, idempotency_key UNIQUE, from_account_id FK, to_account_id FK, category_id FK, amount > 0, type DEPOSIT/WITHDRAWAL/TRANSFER, status DEFAULT 'COMPLETED', description, created_at) + kompozitni indeksi na `(from_account_id, created_at)` i `(to_account_id, created_at)`.

## 4. Plan izrade (14 tiketa u 4 sprinta)

### Sprint 1 — Setup i baza (ZAVRŠEN)
- [x] **T1:** Lokalno okruženje (JDK 21 Temurin, Git, WSL 2, Docker Desktop).
- [x] **T2:** Spring Boot 4.2.0 (Maven), `docker-compose.yml` (PostgreSQL 16), `application.yml`, GitHub repo.
- [x] **T3:** Flyway `V1__init_schema.sql` + svih 5 JPA entiteta, enum-a i repozitorijuma (`ddl-auto: validate` prošao).

### Sprint 2 — Core biznis logika (U TOKU)
- [ ] **T4 (U TOKU):** CRUD za račune i kategorije + DTO `record`-i + Bean Validation + RFC 7807 `GlobalExceptionHandler`.
  - [x] `com.finledger.exception` (`ResourceNotFoundException`, `DuplicateResourceException`, `GlobalExceptionHandler`).
  - [x] `com.finledger.category` kompletan CRUD (verifikovan HTTP zahtevima).
  - [ ] `com.finledger.account` CRUD (sledeće — uvođenje CLI agenta).
- [ ] **T5:** Uplate i isplate (`DEPOSIT` / `WITHDRAWAL`) + paginacija i filtriranje transakcija.
- [ ] **T6:** Atomični `TRANSFER` između računa + `idempotency_key` + zaključavanje (concurrency / sprečavanje deadlock-a i double-spending-a).
- [ ] **T7:** Budžeti i analitički izveštaji (mesečna potrošnja po kategoriji, SQL/JPQL optimizacija, provera N+1 upita).

### Sprint 3 — Security & API dokumentacija
- [ ] **T8:** Spring Security + JWT (registracija, login, Access + Refresh tokeni) + provera vlasništva resursa.
- [ ] **T9:** Role-based pristup (`USER` vs `ADMIN` — zamrzavanje računa, audit pregled) + CORS konfiguracija.
- [ ] **T10:** OpenAPI / Swagger UI dokumentacija sa primerima i Bearer Auth podrškom.

### Sprint 4 — Testiranje, DevOps, Demo & Intervju
- [ ] **T11:** Unit testovi (JUnit + Mockito) + integracioni testovi sa Testcontainers (uklj. test konkurentnog transfera).
- [ ] **T12:** Multi-stage `Dockerfile` + GitHub Actions CI.
- [ ] **T13:** Minimalistički frontend dashboard (Login, Računi/Transferi, Budžet) povezan na API.
- [ ] **T14:** Profesionalni `README.md` (dijagram arhitekture, pokretanje, tehničke odluke) + simulacija intervjua.
