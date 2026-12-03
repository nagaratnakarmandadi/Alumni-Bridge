# AlumniBridge — Production Hosting & Infrastructure Readiness Guide

## 1. Required Production Environment Variables

| Variable Name | Required? | Default / Example Value | Description |
|---|---|---|---|
| `PORT` | Optional | `8127` | The HTTP port the container binds to. Cloud platforms (Render, Railway) inject this dynamically. |
| `MYSQL_JDBC_URL` | **Required** | `jdbc:mysql://<host>:<port>/alumni_db?sslMode=VERIFY_IDENTITY` | JDBC connection URL to external MySQL 8 or TiDB Serverless. |
| `MYSQLUSER` | **Required** | `alumni_user` | Database username with SELECT, INSERT, UPDATE, DELETE, CREATE, INDEX permissions. |
| `MYSQLPASSWORD` | **Required** | `<secure_password>` | Database user password. |
| `SESSION_COOKIE_SECURE` | Recommended | `true` (set `false` for localhost HTTP) | Enforces the `Secure` attribute on `JSESSIONID` cookies so they transmit only over HTTPS. |
| `JAVA_OPTS` | Optional | `-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError` | JVM memory tuning flags. |
| `SPRING_MAIL_HOST` | Optional | `smtp.brevo.com` (or SendGrid/Gmail) | Production SMTP host if external email sending is enabled. If omitted, links log safely to the application log. |
| `SPRING_MAIL_PORT` | Optional | `587` | SMTP port. |
| `SPRING_MAIL_USERNAME` | Optional | `apikey` | SMTP username. |
| `SPRING_MAIL_PASSWORD` | Optional | `<smtp_key>` | SMTP password. |

---

## 2. Storage Persistence Requirements

### Critical Rule:
The application writes uploaded profile pictures to `/app/uploads` and resumes to `/app/uploads/resumes`.
In all cloud container deployments:
1. **Docker Compose / VPS:** Mount the host directory `./uploads:/app/uploads` as configured in `compose.yaml`.
2. **Railway:** Add a **Persistent Volume** of at least 0.5 GB mounted at `/app/uploads`.
3. **Render (Free Tier):** Render Free Web Services do not support persistent volumes. If deployed on Render Free, configure external object storage (e.g. Cloudflare R2 / S3) or use a paid disk ($0.25/GB/mo) to preserve uploaded resumes across container restarts.

---

## 3. Database Persistence & Migrations

- Target Database: MySQL 8.0+ or TiDB Serverless.
- DDL Mode: `spring.jpa.hibernate.ddl-auto=update` is configured to safely create missing tables (e.g., `password_reset_token`, `email_verification_token`) without touching or dropping existing records.
- For Spring Session JDBC (optional persistent session table):
  Execute `docs/migrations/01_spring_session_jdbc.sql` on the target database if persistent session storage in MySQL is desired.

---

## 4. JVM Resource Budgeting

For a 512 MB Container (Free Tier Cloud Budget):
- **Container Memory Ceiling:** 512 MB
- **JVM Max Heap (`-XX:MaxRAMPercentage=70.0`):** ~358 MB
- **Garbage Collector (`-XX:+UseSerialGC`):** Low footprint (~20 MB vs G1GC's ~100 MB)
- **Thread Stack (`-Xss512k`):** ~500 KB per thread (~25 MB across 50 Tomcat worker threads)
- **Metaspace & Native Memory:** ~100 MB
- **Buffer & OS Cache:** ~29 MB
- **Conclusion:** Fits safely within a 512 MB cgroup without triggering Linux `OOMKilled`.

---

## 5. CI/CD Pipeline (GitHub Actions + GHCR + Railway)

The workflow is defined in `.github/workflows/ci-cd.yml` and runs automatically on pushes/PRs to `master` (or `main`), as well as manually via `workflow_dispatch`.

### Pipeline Stages
1. **`ci` (`Build, Test & Verify Docker`):** Sets up JDK 21, runs `./mvnw -B clean verify` inside `Alumni-Bridge/`, uploads Surefire reports, and verifies the `Dockerfile` builds cleanly.
2. **`publish` (`Publish Image to GHCR`):** Runs on pushes to `master`/`main` after `ci` succeeds; builds and pushes the container image to `ghcr.io/<owner>/<repo>` (`latest` and `sha-<commit>`). Uses GitHub's built-in `GITHUB_TOKEN`.
3. **`deploy` (`Deploy to Railway`):** Runs after `publish`; installs `@railway/cli` and deploys `Alumni-Bridge/` via `railway up --detach`.

### Required GitHub Repository Secrets
Configure these in **GitHub Repository → Settings → Secrets and variables → Actions**:

| Secret Name | Required? | Where to get it |
|---|---|---|
| `RAILWAY_TOKEN` | **Required for deploy** | Railway Project → **Settings → Tokens** (Project Token). |
| `RAILWAY_SERVICE` | Optional (Recommended if multiple services exist) | The Railway service name or service ID (e.g., `alumni-bridge`). |

> **Note:** Disable Railway's built-in "Auto-deploy on push" in your Railway service settings (or enable **Wait for CI**) if you want deployments to happen strictly through the GitHub Actions pipeline after tests pass.
