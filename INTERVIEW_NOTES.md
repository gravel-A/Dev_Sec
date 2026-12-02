# DevSecOps Final Project — Interview & Oral Exam Notes

## 1. What This Project Is
A **Spring Boot 3.5 (Java 17)** REST API (`democyber`) with a full **DevSecOps CI/CD pipeline** and **observability stack**:
- **Application:** `TaskController` (`/`, `/api/tasks`, `/api/tasks/{id}`) + Spring Boot Actuator (`/actuator/health`, `/actuator/prometheus`) + JUnit 5/MockMvc tests + JaCoCo coverage.
- **Container:** Multi-stage `Dockerfile` using `eclipse-temurin:17-jre-alpine` running as a **non-root user** (`appuser`).
- **CI/CD Pipeline (`.github/workflows/ci.yml`):** Two-stage GitHub Actions workflow (`verify` -> `publish`) with **Gitleaks**, **Maven + JaCoCo**, **SonarCloud**, **Docker health check**, **Trivy**, and **Docker Hub**.
- **Monitoring (`monitoring/`):** Docker Compose stack running the app, **Prometheus** (scraping `/actuator/prometheus` every 15s + `ApplicationDown` alert rule), and **Grafana**.

---

## 2. How We Implemented It (Step-by-Step)
1. **App & Tests:** Structured the Maven project (`pom.xml`, `src/main/`, `src/test/`), added `spring-boot-starter-actuator` + `micrometer-registry-prometheus`, and restricted exposed actuator endpoints to `health,info,prometheus` (least privilege).
2. **Hardened Dockerfile:** Used a multi-stage build (Maven build stage -> minimal JRE runtime stage) and created a non-root user (`appuser`) so the container never runs as `root`.
3. **CI/CD (`verify` job, `contents: read`):**
   - `actions/checkout@v4` with `fetch-depth: 0` (needed for Gitleaks git-history scan & SonarCloud).
   - **Gitleaks** (`gitleaks-action@v3`) scans code & git history for secrets and uploads `results.sarif`.
   - **Maven** (`mvn -B verify`) compiles, runs 6 unit tests, and generates JaCoCo coverage.
   - **SonarCloud** (`mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.qualitygate.wait=true`) enforces the Quality Gate.
   - **Docker build + health check** starts the container and polls `/actuator/health` until `UP`.
   - **Trivy** scans the image for `CRITICAL,HIGH` CVEs (`exit-code: '1'`, `ignore-unfixed: true`) and uploads `trivy-report.json`.
   - **Artifact handoff** (`docker save` + `upload-artifact`) passes the *exact* scanned image to `publish`.
4. **CI/CD (`publish` job):** Runs `needs: verify` and **only** on `push` to `main`. Loads the artifact and pushes to Docker Hub.
5. **Monitoring:** `monitoring/docker-compose.yml` connects `app`, `prometheus`, and `grafana` on a shared bridge network (`monitoring`) with a healthcheck on `app` and persistent `grafana_data` volume.

---

## 3. Oral Exam & Interview Q&A (All 6 Revision Topics)

### SonarQube / SonarCloud (SAST)
- **Why use static analysis if all tests pass?** Functional tests only check expected behavior; they don't catch SQL injection, null dereferences, or code smells.
- **Quality Profile vs. Quality Gate:** *Profile* = the rules used to detect issues. *Gate* = the pass/fail decision threshold (e.g., Security Rating A, Coverage >= 80%).
- **Can 100% coverage coexist with vulnerabilities?** Yes — tests can execute every line of vulnerable code without asserting security.
- **How to block merges on failure?** Enable GitHub Branch Protection requiring the CI status check to pass before merging to `main`.

### Gitleaks (Secret Detection)
- **Why scan Git history if current files are clean?** Deleting a secret in a new commit leaves it visible in older commits.
- **What to do if a secret leaks?** **Revoke/rotate** the credential immediately, then replace it and store it securely (e.g., GitHub Secrets). Deleting it from code is not enough.
- **Local pre-commit vs. CI:** Pre-commit hooks catch leaks early on your laptop, but can be bypassed (`--no-verify`). CI enforces it centrally.

### Trivy (Container Security)
- **Why scan an image after building?** Even clean Java code sits on top of OS packages and third-party libraries that may have known CVEs.
- **`--severity HIGH,CRITICAL` vs. `--exit-code 1`:** `--severity` filters what is reported; `--exit-code 1` fails the CI step when matching findings exist.
- **Why rebuild after updating a dependency?** An already-built Docker image still contains the old vulnerable packages until rebuilt and rescanned.

### Docker Compose
- **Why `prometheus:9090` instead of `localhost:9090`?** Inside a container, `localhost` refers to that container itself. Compose's default network resolves services by **service name**.
- **Named volume vs. bind mount:** Named volumes (`grafana_data:/var/lib/grafana`) are Docker-managed persistent storage; bind mounts (`./prometheus.yml:/etc/prometheus/prometheus.yml:ro`) map a host file/folder into the container (`:ro` = read-only).
- **`stop` vs. `down` vs. `down -v`:** `stop` pauses containers; `down` removes containers + networks (keeps named volumes); `down -v` also deletes named volumes.

### GitHub Actions (CI/CD)
- **Why `needs: verify` + artifacts?** `needs:` only controls job order; each job gets a fresh runner, so `docker save` + `upload-artifact` transfers the **exact** scanned image to `publish` ("build once, scan, publish the same image").
- **Least privilege (`permissions: contents: read`):** Limits what `GITHUB_TOKEN` can do if a step is compromised.

### Prometheus & Grafana (Monitoring)
- **Pull model:** Prometheus initiates HTTP `GET /actuator/prometheus` scrapes every `scrape_interval` (`15s`); the app does not push metrics.
- **Counter vs. Gauge:** *Counter* = cumulative total that only goes up (e.g., `http_requests_total`). *Gauge* = current value that can rise or fall (e.g., JVM memory, active users).
- **`up = 1`:** Means the last scrape succeeded — it does *not* prove the app is bug-free or secure.
- **Alert states (`for: 1m`):** `Inactive` (false) -> `Pending` (true, < 1m) -> `Firing` (>= 1m, sent to Alertmanager). If it lasts 20s, it stays `Pending` and never fires.
