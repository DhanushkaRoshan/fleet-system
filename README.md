# Fleet Management System

> Originally built in 2021. Uploaded to GitHub in 2026.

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

The schema and demo data are loaded on first start — twelve vehicles, twelve staff,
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

Integration tests (`*IT`) start a real MySQL 8.4 with Testcontainers and are skipped when Docker is not available.

**Requires Java 17.** If your default JDK is newer:
`JAVA_HOME=$(/usr/libexec/java_home -v 17) mvn verify`

---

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

`hibernate.ddl-auto` is `validate`. Add a migration under
`src/main/resources/db/migration`; never edit one that has already been applied.

