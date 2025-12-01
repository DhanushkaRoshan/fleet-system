# Fleet Management System

A rewrite of a 2016 servlet/JSP application as a **Java 17 / Spring Boot 3.5** web app, with
MySQL running in Docker and a server-rendered Thymeleaf + Tailwind interface.

Vehicles, drivers, trip scheduling, fuel and maintenance costs, accessories and vendors, GPS
tracking, PDF reporting, and a small JSON API for a driver mobile client.

---

## Quick start

```bash
cp .env.example .env

# 1. Database only, app from source (the usual development loop)
docker compose up -d mysql
./mvnw spring-boot:run          # or: mvn spring-boot:run

# 2. Or run everything in containers
docker compose --profile full up -d --build
```

Then open <http://localhost:8080>.

Flyway creates the schema and loads demo data on first start — twelve vehicles, twelve staff,
a year of maintenance history, trip schedules and GPS tracks. Seed dates are relative to the
current date, so the dashboard always has a meaningful 12-month window.

### Sign in

| Employee number | Password       | Role                |
| --------------- | -------------- | ------------------- |
| `EMP001`        | `admin12345`   | Super administrator |
| `EMP002`        | `manager12345` | Fleet manager       |
| `EMP004`…`EMP012` | `driver12345` | Driver              |

Demo credentials — change them before this is exposed to anything real.

Adminer (database browser) runs at <http://localhost:8081> — server `mysql`, user `fleet`,
password `fleet`.

---

## Commands

| Task                       | Command                                  |
| -------------------------- | ---------------------------------------- |
| Run the app                | `mvn spring-boot:run`                    |
| Unit tests (fast)          | `mvn test`                               |
| Unit + integration tests   | `mvn verify`                             |
| One test class             | `mvn test -Dtest=ScheduleServiceTest`    |
| One test method            | `mvn test -Dtest=VehicleTest#depreciatesOverTime` |
| Build the jar              | `mvn clean package`                      |
| Build the image            | `docker build -t fleet-management:2.0.0 .` |
| Rebuild the stylesheet     | `./tools/build-css.sh` (`--watch` to keep watching) |
| Reset the database         | `docker compose down -v && docker compose up -d mysql` |

Integration tests (`*IT`) start a real MySQL 8.4 with Testcontainers and are skipped
automatically when Docker is not available, so `mvn test` passes without it.

**Requires Java 17.** If your default JDK is newer:
`JAVA_HOME=$(/usr/libexec/java_home -v 17) mvn verify`

---

## How it is put together

```
web/          Thymeleaf controllers, one per area, plus @ControllerAdvice for errors
api/          JSON endpoints for the driver mobile client (/api/v1/**)
service/      Business rules and transactions — the only layer that writes
repository/   Spring Data JPA interfaces; JPQL for anything non-trivial
domain/       JPA entities and enums
dto/          Form-backing objects and read-only view models
report/       PDF generation (OpenPDF)
config/       Security, JPA auditing, MVC formatters
```

**Requests flow** controller → service → repository. Controllers bind and validate a form
object, delegate, and choose a view; they never touch a repository directly. Services own
`@Transactional` boundaries and throw `BusinessRuleException` (recoverable, shown against a
field) or `NotFoundException` (renders a 404).

**Views.** `layout.html` is a Thymeleaf fragment taking the page title and body:

```html
<html th:replace="~{layout :: page(~{::title}, ~{::section})}">
```

Shared pieces live in `fragments/ui.html` (flash messages, pager, empty states, search box)
and `fragments/icons.html` (a hand-drawn inline SVG icon set — no icon font, no CDN).

**Styling** is Tailwind v4 compiled by the standalone CLI (`tools/build-css.sh`) into
`static/css/app.css`, which is committed. Neither the Docker build nor `mvn package` needs
Node. Re-run the script after changing `src/main/tailwind/app.css` or adding classes to a
template. Design tokens and component classes (`.card`, `.btn-primary`, `.table`, `.badge-*`)
are defined there; light and dark themes both ship, with the choice kept in `localStorage`.

**Charts** are plain CSS bars sized from percentages computed in `DashboardView`, and the GPS
pages plot positions as inline SVG (`static/js/track-map.js`). No charting or mapping library
is loaded, so every page works offline.

### Conventions worth knowing

- **Soft deletes.** Nothing is removed. Records carry `status` (`ACTIVE` / `INACTIVE` /
  `DELETED`) and queries filter on it. Natural keys — registration and employee numbers —
  stay unique across deleted rows too, because they identify real things and are not recycled.
- **Auditing** is automatic. `Auditable` plus Spring Data fills `created_at` / `created_by` /
  `updated_at` / `updated_by`; `ActivityLogService` records a readable trail visible at
  *Settings → Activity log*.
- **`open-in-view` is off.** Lazy associations must be fetched inside the service transaction
  — with a `join fetch`, or by initialising a page's collections in a second query (see
  `ScheduleRepository.fetchAssignments`). Miss this and a template dies half-rendered, which
  still returns HTTP 200, so check page *content*, not just the status code.
- **The app runs in UTC**, pinned in `FleetApplication`. The MySQL driver otherwise shifts
  `LocalDateTime` by the JVM offset, so a trip booked for 06:00 would be stored as 11:00 and
  disagree with rows the Flyway seed inserts as plain SQL.
- **Money** is `BigDecimal`/`DECIMAL`, dates are `LocalDate`/`LocalDateTime`, and true
  timestamps are `Instant`. `Maintenance.recalculateTotal()` keeps `total_price` consistent on
  every write so report queries can sum the column directly.

### Security

Two filter chains in `SecurityConfig`:

- `/api/**` — stateless HTTP Basic, CSRF off (nothing authenticates from a cookie).
- everything else — form login, sessions, CSRF on.

Passwords are BCrypt. Roles are `SUPER_ADMIN`, `ADMIN`, `MANAGER`, `DRIVER`; `/employees/**`
needs manager or above and `/settings/**` needs admin or above. Password resets email a
single-use link whose SHA-256 hash alone is stored, and the "forgot password" response is
identical whether or not the account exists.

### Mobile API

HTTP Basic against the same accounts.

| Method | Path                     | Purpose                          |
| ------ | ------------------------ | -------------------------------- |
| GET    | `/api/v1/ping`           | Liveness (no credentials needed) |
| GET    | `/api/v1/me`             | The signed-in employee           |
| GET    | `/api/v1/schedules/mine` | That driver's upcoming trips     |
| POST   | `/api/v1/gps`            | Report a position                |
| POST   | `/api/v1/password`       | Change own password              |

```bash
curl -u EMP004:driver12345 -H 'Content-Type: application/json' \
  -d '{"vehicleId":1,"latitude":6.9271,"longitude":79.8612,"speedKph":42.5}' \
  http://localhost:8080/api/v1/gps
```

---

## Configuration

Everything has a working default; override with environment variables.

| Variable                     | Default                 | Purpose                                   |
| ---------------------------- | ----------------------- | ----------------------------------------- |
| `SPRING_DATASOURCE_URL`      | `…//localhost:3306/fleet` | Database URL                            |
| `SPRING_DATASOURCE_USERNAME` | `fleet`                 | Database user                             |
| `SPRING_DATASOURCE_PASSWORD` | `fleet`                 | Database password                         |
| `MAIL_ENABLED`               | `false`                 | When false, emails are logged, not sent   |
| `MAIL_HOST` / `MAIL_PORT`    | `localhost` / `1025`    | SMTP server for password resets           |
| `GOOGLE_MAPS_API_KEY`        | *(empty)*               | Optional; the GPS pages work without it   |

`hibernate.ddl-auto` is `validate` — Flyway owns the schema. Add a migration under
`src/main/resources/db/migration`; never edit one that has already been applied.

---

## What changed from the 2016 version

The original is preserved at `../fleet-management/Source Code`.

| Then                                                | Now                                                        |
| --------------------------------------------------- | ---------------------------------------------------------- |
| Servlets + JSP scriptlets, Tomcat 8, Java 8          | Spring Boot 3.5, embedded Tomcat, Java 17                  |
| Hibernate 4, a new `SessionFactory` **per query**    | Spring Data JPA, one pooled `SessionFactory` (HikariCP)    |
| `hbm2ddl.auto=create` — schema dropped on every call | Flyway migrations, `ddl-auto=validate`                     |
| Unsalted MD5 passwords, session checks in every JSP  | BCrypt, Spring Security filter chains, role-based rules    |
| Prices and dates in `VARCHAR(45)`                    | `DECIMAL`, `DATE`, `DATETIME`                              |
| App-generated timestamp primary keys                 | `AUTO_INCREMENT` surrogate keys                            |
| Category encoded in a `COMMENT` column               | A real `type` column with an enum                          |
| `<tr>` markup concatenated in Java                   | Thymeleaf templates                                        |
| Errors swallowed by `System.out.println(e)`          | Typed exceptions, field-level validation, logging          |
| Hardcoded `C:/xampp` paths and an inline Maps key    | Environment configuration                                  |
| One JUnit test needing a live database               | 30 unit + 14 Testcontainers integration tests              |

Misspelled tables and columns were corrected along the way (`catogory`, `fule`, `maintaince`,
`shedule`, `DISCRIPTION`, `LONGETIUDE`, `EXPITE_DATE`, `CHASI_NUM`).
