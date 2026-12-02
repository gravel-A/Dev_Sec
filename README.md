# Democyber DevSecOps Final Project

A Spring Boot 3.5 (Java 17) REST API secured and monitored with **Gitleaks**, **SonarCloud**, **Docker**, **Trivy**, **GitHub Actions**, **Prometheus**, and **Grafana**.

## Project Structure

- `pom.xml` — Maven configuration (Spring Web, Actuator, Micrometer Prometheus, JaCoCo coverage)
- `src/main/java/com/example/democyber/` — Application & `TaskController` (`/`, `/api/tasks`)
- `src/test/java/com/example/democyber/` — JUnit 5 + MockMvc tests
- `Dockerfile` — Multi-stage build running as a non-root user (`appuser`)
- `.github/workflows/ci.yml` — Two-stage DevSecOps pipeline (`verify` -> `publish`)
- `monitoring/` — `docker-compose.yml`, `prometheus.yml`, and `alert_rules.yml`

## Quick Setup (GitHub + SonarCloud + Docker Hub)

1. **Create a GitHub repository** (empty, no README).
2. **Create a SonarCloud project** at `https://sonarcloud.io` linked to your GitHub repo, and generate a token (`My Account -> Security`).
3. **Create a Docker Hub Access Token** in Docker Hub (`Account Settings -> Personal access tokens`).
4. **Add GitHub Repository Secrets** (`Settings -> Secrets and variables -> Actions`):
   - `DOCKERHUB_USERNAME`
   - `DOCKERHUB_TOKEN`
   - `SONAR_ORGANIZATION`
   - `SONAR_PROJECT_KEY`
   - `SONAR_TOKEN`
5. **Push to GitHub** from `final-project/`:
   ```powershell
   git init
   git add .
   git commit -m "feat: initial DevSecOps project setup"
   git branch -M main
   git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
   git push -u origin main
   ```

## Local Commands

- **Run unit tests & coverage:** `mvn verify`
- **Build Docker image:** `docker build -t democyber:latest .`
- **Start app + Prometheus + Grafana:**
  ```powershell
  cd monitoring
  docker compose up -d
  ```
- **Endpoints when the stack is started with Compose** (the app listens on 8080 inside the container; Compose publishes it on 8081 so it does not collide with another local process):
  - App: `http://localhost:8081`
  - Tasks: `http://localhost:8081/api/tasks`
  - Prometheus metrics: `http://localhost:8081/actuator/prometheus`
  - Prometheus UI: `http://localhost:9090` (Status → Targets should show `spring-app` as UP)
  - Grafana UI: `http://localhost:3001` (`admin` / `admin`). Prometheus is already added, and the **Democyber** dashboard is loaded. Hit the app a few times, then the request-rate panel starts to move.
