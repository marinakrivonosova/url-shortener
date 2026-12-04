# URL shortener

## Task

Implement a simple URL shortener service:

- `POST /short-url` accepts a long URL and returns a short one.
- Opening a short URL redirects (HTTP 302) to the original long URL.
- Every short URL must be unique, including under many concurrent requests.
- A minimal web page lets a user paste a URL and get the short link.

## Implementation notes

- Short ids are generated from an atomic counter stored in MongoDB (`counters` collection).
  Each id is reserved with `findAndModify` + `$inc`, and the mapping is written with `insert`
  (never `save`/upsert). If an id is already taken, the insert fails and the next id is used.
- Only `http` and `https` URLs are accepted, with a maximum length of 2048 characters.
- The frontend renders all server messages with `textContent`, so responses are never injected as HTML.
- Only the public app port (8087) is exposed. MongoDB has no host port. Actuator endpoints are blocked at nginx.

## Requirements

- Docker and Docker Compose (v2)
- Java 17 and Gradle wrapper (only needed to run tests locally; the Docker build compiles the jar itself)

## Configuration and credentials

Secrets are not stored in the repository. Create a local `.env` file from the template:

```shell
cp .env.example .env
```

Then replace every `change-me` value in `.env` with your own passwords:

| Variable | Used for |
|----------|----------|
| `APP_BASE_URL` | Base URL that short links are built from (default `http://localhost:8087/`) |
| `MONGO_ROOT_USERNAME` / `MONGO_ROOT_PASSWORD` | MongoDB root user. Read only when the MongoDB data volume is first created. |
| `MONGO_EXPRESS_USERNAME` / `MONGO_EXPRESS_PASSWORD` | Basic-auth login for Mongo Express (debug profile only) |
| `GRAFANA_ADMIN_PASSWORD` | Grafana `admin` password. Applied only when the Grafana volume is first created. |

Compose refuses to start if a required password is missing from `.env`.

Generate strong values, for example:

```shell
openssl rand -base64 24
```

`.env` is git-ignored and must not be committed.

## Running the stack

```shell
docker compose up -d --build
```

To also start the debug tools (Mongo Express):

```shell
docker compose --profile debug up -d --build
```

Stop everything with `docker compose down`. Add `-v` to also delete the data volumes (this resets MongoDB and Grafana, including their credentials).

## Local URLs

| Service | URL | Login |
|---------|-----|-------|
| Web app | http://localhost:8087/ | none |
| Mongo Express (debug profile) | http://127.0.0.1:8081/ | `MONGO_EXPRESS_USERNAME` / `MONGO_EXPRESS_PASSWORD` |
| Grafana | http://127.0.0.1:3000/ | `admin` / `GRAFANA_ADMIN_PASSWORD` |
| Prometheus | http://127.0.0.1:9090/ | none |

Mongo Express, Grafana and Prometheus are bound to `127.0.0.1`, so they are reachable only from the host machine.

If Grafana rejects the password from `.env`, the Grafana volume was probably created earlier with a different password. Either reset the password inside the container or remove the volume with `docker compose down -v` (this deletes Grafana data).

## API

Create a short URL:

```shell
curl -i -X POST http://localhost:8087/short-url \
  -H 'Content-Type: application/json' \
  -d '{"url": "https://example.com/some/long/path"}'
```

Response `201 Created`:

```json
{"shortUrl": "http://localhost:8087/2"}
```

Resolve a short URL (redirects to the original):

```shell
curl -i http://localhost:8087/2
```

Response `302 Found` with `Location: https://example.com/some/long/path`. An unknown id returns `404`.

Invalid input (blank, not http/https, or too long) returns `400` with a JSON body `{"message": "..."}`.

## Load test

`scripts/load-test.sh` sends many `POST /short-url` requests in parallel to check the service under load and prints a count of each HTTP status code.

```shell
scripts/load-test.sh [url] [total] [concurrency]
```

| Argument | Default |
|----------|---------|
| `url` | `http://localhost:8087/short-url` |
| `total` | `10000` |
| `concurrency` | `50` |

Example output (the counts and time depend on your machine):

```text
   9998 201
      2 000
Sent 10000 requests with concurrency 50 in 42.17 s
```

Requirements: `bash`, `curl`, `xargs`, `seq`, and `awk` (all standard on Linux and WSL).

**Warning:** every successful request creates a new record in MongoDB. The default run adds 10,000 short URLs. Run it against a local stack only, or reset the data with `docker compose down -v` afterwards.

## Logs

Container logs are collected by Promtail and stored in Loki. Grafana has a Loki datasource, so logs can be viewed in Grafana's Explore view (or Logs Drilldown) with the labels `container` and `service`.

## Tests

Integration tests use Testcontainers, so Docker must be running:

```shell
./gradlew test
```

The test suite covers URL validation, the controller, the repository, and the service. It includes a 50-thread test that checks concurrent requests never receive the same short id.

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs on pushes to `main` and on pull requests:

1. `test` runs the Gradle test suite.
2. `build` builds the Spring Boot jar.
3. `docker` builds the Docker image.

## Project layout

```
src/main/kotlin/...   Spring Boot application (controller, service, sequence, error handling)
src/test/kotlin/...   Unit and integration tests
frontend/             Static page served by nginx
nginx/app/            nginx config: serves the page and static assets, proxies all other paths to the app, blocks /actuator
prometheus-grafana/   Prometheus scrape config, Grafana provisioning, Loki and Promtail configs
scripts/              Load test script (see "Load test")
docker-compose.yaml   Full stack definition (profile `debug` adds Mongo Express)
Dockerfile            Multi-stage build; runs as a non-root user
```
