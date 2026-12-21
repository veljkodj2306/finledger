# FinLedger — Arhitektura, Standardi i Plan Rada (Single Source of Truth)

> **Napomena:** Ovaj dokument je glavni izvor istine za projekat **FinLedger** (Portfolio projekat #1). Ažurira se pri svakoj značajnoj arhitekturnoj odluci i na kraju sprinta. U svakom novom chatu koristi skill `java-portfolio-mentor`.

---

## 1. Pregled projekta i cilj

- **Naziv:** FinLedger *(nakon njega sledi Projekat #2: TicketPulse — event-driven mikroservisi sa Kafkom i Redisom)*.
- **Cilj:** Sticanje stvarnih, odbranjivih Java Backend kompetencija kroz produkcijski kvalitetan FinTech projekat (računi, transakcije, budžeti, izveštaji) spreman za tehnički intervju i prvi posao.
- **Arhitekturni stil:** Slojeviti monolit organizovan po funkcionalnostima (**Package-by-Feature**). *(Zašto: čistija struktura od paketa po slojevima, bez nepotrebne kompleksnosti mikroservisa ili stroge Spring Modulith izolacije.)*
- **Repozitorijum:** GitHub `veljkodj2306/finledger` (javni repo, grana `main`).
- **Fokus (pravilo 90/10):** 90% vrhunski Java backend + automatski testovi + Swagger UI; minimalistički demo UI (T13) je opcioni bonus tek kada je backend kompletno završen i testiran.

---

## 2. Tehnološki stek i okruženje

- **Okruženje:** Windows, IntelliJ IDEA Ultimate, Git, Docker Desktop (WSL 2). PostgreSQL se podiže isključivo kroz `docker-compose.yml`.
- **Core:** Java 21 LTS (Eclipse Temurin), Spring Boot 4.2.0, Maven Wrapper (`./mvnw`). Verzije zavisnosti (uključujući Hibernate) kontroliše Spring Boot BOM — bez ručnog pinovanja patch verzija.
- **Podaci:** PostgreSQL 16 (`postgres:16-alpine`), Spring Data JPA, Flyway.
- **API & Bezbednost:** Spring Web, Bean Validation, Spring Security (JWT), Springdoc OpenAPI, RFC 7807 `ProblemDetail`.
- **Kvalitet & DevOps:** JUnit 5, Mockito, Testcontainers (pravi PostgreSQL u testovima), GitHub Actions CI, multi-stage Docker.

---

## 3. Pravila rada sa AI i Definition of Done

### Pravila rada sa AI (`agy` Antigravity CLI i chat)
- **Šta pišeš sam (obavezno):** Poslovnu logiku u servisima, SQL/JPQL upite, transakcije i zaključavanje (T6), Spring Security / JWT tok (T8) i ključne testove. *(Zašto: ovo su tačno teme na kojima kandidati padaju na tehničkom intervjuu ako je kod izgenerisao AI.)*
- **Za šta koristiš `agy` (Antigravity CLI):** Boilerplate (DTO `record`-i, Swagger anotacije), predlog rubnih slučajeva, pomoć pri debagovanju i Code Review.
- **Sigurnosna podešavanja agenta:** `Agent Mode: Default`, `Tool Permission: Request-review`, Sandbox uključen, `Non-Workspace Access` isključen. Svaka izmena prolazi kroz `git diff` pregled.
- **Zlatno pravilo:** Nikada ne commituješ liniju koda koju ne umeš da objasniš red po red.
- **Ekonomija modela:** Neon Medium za svakodnevni razvoj, Neon High za tešku logiku (T6), bezbednost (T8), dubinski Code Review i simulaciju intervjua.

### Definition of Done (važi za svaki tiket od T4 nadalje)
1. Implementiran kod prati sva pravila iz Sekcija 4 i 5.
2. Napisani su **unit testovi servisa** (JUnit 5 + Mockito) i bar **osnovni integracioni test** (Testcontainers + MockMvc), uključujući slučajeve grešaka. *(Test konkurentnosti je obavezan deo T6.)*
3. `./mvnw.cmd verify` (i GitHub Actions CI od kraja T4) prolazi zeleno bez grešaka.
4. Kod je pregledan kroz `git diff` i commit-ovan na engleskom jeziku (*Conventional Commits*).

---

## 4. Zakucana pravila arhitekture, JPA, API-ja i operative

1. **Paketi (Package-by-Feature):** Osnovni paket `com.finledger`. Moduli: `user`, `account`, `category`, `transaction`, `budget`, `security`, `exception`.
2. **Granica slojeva:** `Controller -> Service -> Repository`. JPA `@Entity` klase nikada ne izlaze iz Service sloja; ulaz i izlaz su Java 21 `record` DTO-ovi sa Bean Validation anotacijama. *(Zašto: sprečava curenje interne šeme, over-posting i slučajno aktiviranje lazy-loading upita pri JSON serijalizaciji.)*
3. **Bez Lombok-a na entitetima:** Čista Java radi potpunog razumevanja Hibernate-a i izbegavanja zamki sa `@Data` (`equals`/`hashCode` + lazy proxy).
4. **JPA & Hibernate higijena:**
   - `spring.jpa.hibernate.ddl-auto: validate` — isključivo Flyway menja šemu. **Jednom primenjena migracija (`V1`) se NIKAD ne menja**; sve naknadne izmene idu kroz `V2`, `V3`...
   - `spring.jpa.open-in-view: false` *(Zašto: ne drži DB konekciju otvorenom tokom HTTP odgovora i odmah otkriva skrivene lazy-loading greške.)*
   - Sve `@ManyToOne` veze moraju eksplicitno imati `FetchType.LAZY`.
   - Prazan `protected` konstruktor na svakom `@Entity`; domenske metode umesto slepih setera.
   - `@GeneratedValue(strategy = GenerationType.IDENTITY)` za PostgreSQL `BIGSERIAL`.
   - `@Enumerated(EnumType.STRING)` (nikad `ORDINAL`).
   - `Instant` za PostgreSQL `TIMESTAMPTZ` (popunjavanje kroz `@PrePersist`).
5. **Transakcione granice:** `@Transactional` stoji isključivo na Service sloju; metode koje samo čitaju koriste `@Transactional(readOnly = true)`.
6. **API konvencije:**
   - Prefiks putanja: `/api/v1/...`.
   - Paginacija: obavezno ograničenje maksimalne veličine stranice (npr. `max = 100`) radi zaštite od memory DoS-a.
7. **Obrada grešaka (RFC 7807 `ProblemDetail`):**
   - Centralizovani `@RestControllerAdvice` vraća standardizovan `ProblemDetail`:
     - `400 Bad Request` — validacione greške (detaljno po poljima),
     - `404 Not Found` — nepostojeći resurs,
     - `409 Conflict` — duplikat, `OptimisticLockException`, idempotency konflikt sa drugačijim podacima,
     - `422 Unprocessable Entity` — povreda poslovnog pravila (nedovoljno sredstava, različite valute, operacija nad `FROZEN`/`CLOSED` računom, zatvaranje računa sa stanjem > 0),
     - `500 Internal Server Error` — bezbedan fallback bez otkrivanja stack trace-a.
   - `401 Unauthorized` i `403 Forbidden` obrađuje Spring Security sloj.
8. **Konfiguracija, tajne i logovanje:**
   - Profili `dev` / `test`; lozinka baze i JWT secret dolaze isključivo iz environment varijabli (nikada hardkodovani u repozitorijumu za produkciju).
   - SLF4J logovanje ključnih poslovnih događaja i grešaka — strogo bez lozinki, tokena i osetljivih podataka; u T12 se uvode `X-Request-Id` / MDC praćenje i strukturirani JSON logovi (za Docker/prod profil, dok lokalni `dev` ostaje čitljiv u konzoli).
   - Spring Boot Actuator (`/actuator/health` i lokalno/zaštićeno `/actuator/metrics`) uvodi se pred Docker pakovanje (T12).
9. **Git konvencija:** Od Tiketa T4 (`account`) nadalje sve commit poruke pišu se na **engleskom jeziku** po *Conventional Commits* standardu (npr. `feat(account): add account creation and closing`). Staru istoriju ne menjamo.

---

## 5. Domenska pravila za novac, konkurentnost i vlasništvo (FinTech invarijante)

1. **Novac i preciznost:** Isključivo `NUMERIC(19, 4)` u bazi i `BigDecimal` u Javi (nikad `double`/`float`). Poređenje iznosa isključivo preko `compareTo` (nikad `equals`). Ulazna validacija: `@DecimalMin("0.01")` i `@Digits`.
2. **Valute:** Transfer je dozvoljen **isključivo između računa iste valute** (u suprotnom `422`). Budžeti kroz migraciju `V2` dobijaju kolonu `currency VARCHAR(3)` kako izveštaji nikada ne bi sabirali iznose različitih valuta.
3. **Životni ciklus računa (bez fizičkog brisanja):** Računi se **ne brišu (`DELETE`)** jer to narušava finansijsku istoriju i strane ključeve. Umesto toga postoji operacija zatvaranja (`status = CLOSED`), dozvoljena samo kada je `balance == 0`. `FROZEN` i `CLOSED` računi odbijaju sve novčane operacije (`422`).
4. **Nepromenljivost transakcija:** Transakcije su *append-only* — nema `PUT` ni `DELETE` operacija nad transakcijama.
5. **Vlasništvo nad resursima:** Sve servisne metode za račune, transakcije i budžete od T4 primaju `ownerId` kao poseban parametar (nikada u Request DTO-u). U T4 ga kontroler privremeno uzima od fiksiranog demo korisnika; od T8a dolazi isključivo iz `SecurityContext`-a.
6. **Kategorije:** Globalni šifarnik (`name UNIQUE`). U T9 izmena i brisanje (`POST`/`PUT`/`DELETE`) ograničavaju se isključivo na `ADMIN` rolu, dok `USER` ima samo čitanje (`GET`).
7. **Strategija zaključavanja (T6):**
   - **Pesimističko zaključavanje (`PESSIMISTIC_WRITE` / `SELECT ... FOR UPDATE`)** uvek po **rastućem `account.id`** koristi se za novčane izmene (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER`) unutar `@Transactional` metode — deterministički redosled sprečava *deadlock* i *double-spending*.
   - **Optimističko zaključavanje (`@Version`)** štiti nenovčane izmene nad računom (npr. istovremeno zamrzavanje/zatvaranje → `OptimisticLockException` → `409 Conflict`).
8. **Idempotentnost (T6):** `idempotency_key` se vezuje za korisnika koji je pokrenuo zahtev. Ponovljen zahtev sa istim ključem i istim podacima vraća originalnu transakciju; isti ključ sa drugačijim podacima vraća `409 Conflict`.

---

## 6. Šema baze podataka

### Primenjena migracija: `V1__init_schema.sql` (v1 — NE MENJATI)
```sql
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(30)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE accounts (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT         NOT NULL REFERENCES users (id),
    account_number VARCHAR(34)    NOT NULL UNIQUE,
    currency       VARCHAR(3)     NOT NULL,
    balance        NUMERIC(19, 4) NOT NULL DEFAULT 0.0000 CHECK (balance >= 0),
    status         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(20)  NOT NULL CHECK (type IN ('INCOME', 'EXPENSE'))
);

CREATE TABLE budgets (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id),
    category_id   BIGINT         NOT NULL REFERENCES categories (id),
    monthly_limit NUMERIC(19, 4) NOT NULL CHECK (monthly_limit > 0),
    month_year    VARCHAR(7)     NOT NULL CHECK (month_year ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    UNIQUE (user_id, category_id, month_year)
);

CREATE TABLE transactions (
    id              BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(100)   NOT NULL UNIQUE,
    from_account_id BIGINT REFERENCES accounts (id),
    to_account_id   BIGINT REFERENCES accounts (id),
    category_id     BIGINT REFERENCES categories (id),
    amount          NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    type            VARCHAR(20)    NOT NULL CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    status          VARCHAR(20)    NOT NULL DEFAULT 'COMPLETED',
    description     VARCHAR(255),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_from_account_created_at ON transactions (from_account_id, created_at);
CREATE INDEX idx_transactions_to_account_created_at ON transactions (to_account_id, created_at);
```

### Planirane evolutivne migracije
- **`V2` (pred T5/T6):**
  - `CHECK` ograničenja na `transactions` po tipu: `DEPOSIT` (`from_account_id IS NULL AND to_account_id IS NOT NULL`), `WITHDRAWAL` (`from_account_id IS NOT NULL AND to_account_id IS NULL`), `TRANSFER` (`from_account_id IS NOT NULL AND to_account_id IS NOT NULL AND from_account_id <> to_account_id AND category_id IS NULL`).
  - Dodavanje kolone `currency VARCHAR(3) NOT NULL` na `budgets` (i prilagođavanje `UNIQUE` ograničenja).
  - Vezivanje `idempotency_key` za korisnika (kroz `user_id` ili kompozitni `UNIQUE`).
- **`V3` (u T8b):** Tabela `refresh_tokens` za čuvanje hash-a tokena, rotaciju i opoziv na logout.

---

## 7. Ažurirani plan izrade i status (14 tiketa)

### Sprint 1 — Setup i baza (ZAVRŠEN)
- [x] **T1:** Lokalno okruženje (JDK 21 Temurin, Git, WSL 2, Docker Desktop).
- [x] **T2:** Spring Boot 4.2.0 (Maven), `docker-compose.yml` (PostgreSQL 16), `application.yml`, GitHub repo.
- [x] **T3:** Flyway `V1__init_schema.sql` + svih 5 JPA entiteta i repozitorijuma (`user`, `category`, `account`, `transaction`, `budget`), verifikovano sa `ddl-auto: validate`.

### Sprint 2 — Core entiteti, osnovni Auth i transakcije (U TOKU)
- [x] **T4:**
  - [x] `com.finledger.category` CRUD + DTO `record`-i + Bean Validation + `GlobalExceptionHandler` (RFC 7807 `ProblemDetail`).
  - [x] `com.finledger.account` modul (`ownerId` parametar u servisu, `CLOSED` umesto fizičkog `DELETE`) + **JUnit 5 + Mockito + Testcontainers** (testovi za `category` i `account`) + **GitHub Actions CI** (`./mvnw verify`).
- [ ] **T8a (U TOKU):** Osnovni Spring Security + JWT Access token (`register`, `login`, BCrypt, čitanje `ownerId` iz `SecurityContext`-a) + unit i integracioni testovi.
- [ ] **T5:** `V2` migracija + uplate i isplate (`DEPOSIT` / `WITHDRAWAL`) + paginacija (max page size) i filtriranje transakcija + testovi.
  - Kombinovati opcione filtere po datumu, tipu, kategoriji i rasponu iznosa preko JPA `Specification` (`TransactionSpecifications`, `JpaSpecificationExecutor`, `Pageable`). Uslov vlasništva uvek primeniti nezavisno od filtera.
  - Testirati kombinacije filtera, granične vrednosti, paginaciju i izolaciju podataka dva korisnika sa filterima i bez njih.
- [ ] **T6:** Atomični `TRANSFER` + `PESSIMISTIC_WRITE` (rastući `account.id`) + idempotentnost + **test konkurentnosti** *(pišeš sam, Neon High)*.

### Sprint 3 — Izveštaji, napredni Security i API dokumentacija
- [ ] **T7:** Budžeti i analitički izveštaji (mesečna potrošnja po kategoriji i valuti) + ručni JPQL/SQL + provera N+1 i `EXPLAIN ANALYZE` + testovi.
- [ ] **T8b:** Refresh tokeni (`V3` migracija `refresh_tokens`, hash, rotacija i opoziv na logout) + testovi.
- [ ] **T9:** Role-based pristup (`USER` vs `ADMIN` — admin CRUD nad kategorijama, zamrzavanje računa) + CORS + security testovi.
- [ ] **T10:** OpenAPI / Swagger UI dokumentacija sa primerima i Bearer Auth podrškom.

### Sprint 4 — Finalizacija, Docker, Demo i Intervju
- [ ] **T11:** Dopuna unit i integracionih testova (pokrivenost rubnih slučajeva).
- [ ] **T12:** Multi-stage `Dockerfile` + Spring Boot Actuator (`/actuator/health`, `/actuator/metrics`) + finalna provera CI pipeline-a.
  - **Docker Compose:** Proširiti postojeću konfiguraciju tako da `docker compose up --build` pokrene PostgreSQL i aplikaciju. Sačekati spremnost baze pre pokretanja aplikacije i proveriti `/actuator/health`. Zadržati mogućnost zasebnog pokretanja baze za rad iz IDE-a.
  - **Praćenje zahteva:** Za svaki zahtev generisati identifikator, dodati ga u SLF4J MDC kao `requestId` i vratiti u zaglavlju odgovora `X-Request-Id`. Ukloniti ga iz MDC-a u `finally` bloku. Strukturirane JSON logove uključiti za Docker/prod profil (da lokalni `dev` logovi u IntelliJ konzoli ostanu čitljivi) i proveriti da se isti ID vidi u odgovoru i logovima, uključujući slučaj greške.
  - **Metrike:** Preko `/actuator/metrics` proveriti broj i trajanje HTTP zahteva. Pristup metrikama ograničiti na lokalno ili zaštićeno okruženje.
- [ ] **T13 *(opcioni bonus)*:** Minimalistički demo web dashboard (3 ekrana, 1–2 dana tek nakon kompletiranog backenda).
  - Ako se radi demo, razmotriti React + TypeScript (Vite) za prijavu, račune sa transferima i pregled budžeta. Konačan izbor frontend tehnologije ostaje otvoren.
- [ ] **T14:** Profesionalni `README.md` (dijagram arhitekture, pokretanje jednom komandom, tehničke odluke) + simulacija tehničkog intervjua *(Neon High)*.
  - **Kratki zapisi arhitektonskih odluka (ADR):** Pisati ih tokom implementacije u `docs/adr/`, a u T14 povezati iz README-a. Za svaku odluku navesti problem, razmatrane alternative, razlog izbora i posledice.
    1. Slojeviti monolit organizovan po funkcionalnostima i razlozi za odlaganje mikroservisa.
    2. `BigDecimal`, `NUMERIC(19, 4)` i valuta budžeta.
    3. `PESSIMISTIC_WRITE` po rastućem ID-ju računa pri transferu i zasebna uloga `@Version` kod nenovčanih izmena.
  - **Opciono:** Ako vreme dozvoli, postaviti demo u cloud i dodati link ka Swagger UI-ju u README. Koristiti isključivo demonstracione podatke i zadržati ograničen pristup metrikama.