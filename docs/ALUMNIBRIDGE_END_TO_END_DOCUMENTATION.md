# 🎓 AlumniBridge — Complete End-to-End Product & Technical Documentation

**Platform Version:** 1.0 (Production Release)  
**Live Production URL:** [https://alumni-bridge-production.up.railway.app](https://alumni-bridge-production.up.railway.app)  
**Repository:** [https://github.com/nagaratnakarmandadi/Alumni-Bridge](https://github.com/nagaratnakarmandadi/Alumni-Bridge)  
**Documentation Updated:** December 2026  

---

## Table of Contents
1. [Product Overview & Value Proposition](#1-product-overview--value-proposition)
2. [System Architecture & Request Lifecycle](#2-system-architecture--request-lifecycle)
3. [Technology Stack](#3-technology-stack)
4. [Project Directory Structure](#4-project-directory-structure)
5. [User Roles & Access Control (RBAC)](#5-user-roles--access-control-rbac)
6. [Complete Feature Modules & Business Rules](#6-complete-feature-modules--business-rules)
   - [6.1 Authentication, Registration & Session Security](#61-authentication-registration--session-security)
   - [6.2 Account Recovery & Email Verification (Brevo HTTPS API)](#62-account-recovery--email-verification-brevo-https-api)
   - [6.3 User Profiles & Avatar Storage](#63-user-profiles--avatar-storage)
   - [6.4 Alumni & Student Directory Discovery](#64-alumni--student-directory-discovery)
   - [6.5 Career Job Board, Resume Inspection & Applicant Tracking](#65-career-job-board-resume-inspection--applicant-tracking)
   - [6.6 Campus & Community Events](#66-campus--community-events)
   - [6.7 Direct Messaging & Real-Time Polling Chat](#67-direct-messaging--real-time-polling-chat)
   - [6.8 Administrative Governance & Moderation](#68-administrative-governance--moderation)
   - [6.9 SEO, Search Console Verification & Frontend Fragments](#69-seo-search-console-verification--frontend-fragments)
7. [Database Architecture & Schema Dictionary](#7-database-architecture--schema-dictionary)
8. [Complete Route & API Reference](#8-complete-route--api-reference)
9. [Local Development, Docker & Railway Deployment](#9-local-development-docker--railway-deployment)
10. [Automated Testing & QA Verification](#10-automated-testing--qa-verification)
11. [Operational Runbook & Known Maintenance Notes](#11-operational-runbook--known-maintenance-notes)

---

## 1. Product Overview & Value Proposition

**AlumniBridge** is a full-stack collegiate networking, mentorship, and career portal built with Java 21 and Spring Boot 3.5.13. It unifies current students, graduated alumni, and institutional administrators in a single web platform.

### Core Capabilities
- **Centralized Member Directory**: Search and filter verified students and alumni by keyword, role (`STUDENT` / `ALUMNI`), company, technical skills, graduation year, and mentorship availability.
- **Career Opportunities & Recruitment**: Verified alumni and administrators publish job/internship openings; students submit applications with magic-byte validated resumes (`PDF`, `DOC`, `DOCX`) and track status updates (`APPLIED` -> `IN_REVIEW` -> `SHORTLISTED` -> `ACCEPTED` / `REJECTED`).
- **Campus & Virtual Events**: Organizers create in-person, virtual, or hybrid events with RSVP tracking and attendee rosters.
- **Peer-to-Peer Messaging**: Any authenticated student or alumnus can message peers (including student-to-student, student-to-alumni, and alumni-to-alumni) via an inbox and asynchronous polling chat thread.
- **Railway-Compatible Transactional Email**: Uses the **Brevo HTTPS v3 API** over port `443` for verification and password reset emails, avoiding Railway Free Plan outbound SMTP blocks (`25`, `465`, `587`).
- **Administrative Governance**: Platform analytics, real-time account blocking, cascading user deletion, job/event moderation, and platform-wide application oversight.
- **Search Engine Discovery**: Configured with `robots.txt`, `sitemap.xml`, OpenGraph/Twitter meta tags, and Google Search Console ownership verification.

---

## 2. System Architecture & Request Lifecycle

```mermaid
flowchart TB
    User["Student / Alumni / Admin Browser"] -->|HTTPS :443| Edge["Railway Edge Reverse Proxy"]
    Crawler["Googlebot / Search Crawlers"] -->|HTTPS :443| Edge
    Edge -->|HTTP :8127 Forwarded Headers| Sec["Spring Security Filter Chain\n(CSRF CookieCsrfTokenRepository + Session Fixation)"]

    Sec --> Interceptor["AuthInterceptor + WebMvcConfig\n(Public Routes, SEO Allowlist, Session & Live DB Block Check)"]

    Interceptor --> Controllers["Spring MVC Controllers\n(Auth, Dashboard, Profile, Alumni, Job, Event, Message, Admin)"]
    Controllers --> RateLimit["RateLimiterService\n(Login, Register, Messaging Sliding Windows)"]
    Controllers --> Services["Business Services Layer"]

    Services --> JPA["Spring Data JPA / Hibernate"]
    JPA --> MySQL[("MySQL 8.0\nPersistent mysql-volume")]

    Services --> Storage["LocalStorageServiceImpl\n(/uploads/ avatars & /uploads/resumes/ CVs)"]
    Services --> BrevoClient["BrevoEmailClient (Spring RestClient)\nHTTPS POST api.brevo.com/v3/smtp/email"]
    Controllers --> Thymeleaf["Thymeleaf 3 + Bootstrap 5.3 Views\n(Shared Navbar, Admin Navbar, Inlined Footer Fragment)"]
```

### Request Flow Summary
1. **Transport & Proxy**: Railway terminates TLS on edge and forwards requests with `X-Forwarded-*` headers (`server.forward-headers-strategy=native`).
2. **Security Layer (`SecurityConfig`)**: Enforces CSRF token validation via `CookieCsrfTokenRepository.withHttpOnlyFalse()`, `SAMEORIGIN` frame options, and session fixation migration (`migrateSession()`).
3. **Interceptor (`AuthInterceptor` & `WebMvcConfig`)**:
   - Whitelists public routes (`/`, `/login`, `/register`, `/forgot-password`, `/reset-password`, `/verify-email`, `/logout`, `/error`, `/actuator/**`, `/css/**`, `/js/**`, `/images/**`, `/robots.txt`, `/sitemap.xml`, `/google*.html`) and public single-segment profile image uploads.
   - Blocks unauthenticated access to `/uploads/resumes/**` and protected pages, redirecting to `/login?redirect=...&reason=auth_required`.
   - Re-verifies `userService.getUserById(user.getId())` on every authenticated request so blocked or deleted users are immediately evicted from active sessions.
4. **Exception Handling (`GlobalExceptionHandler`)**: Intercepts `MaxUploadSizeExceededException` and `MultipartException`, returning a user-friendly flash error redirecting back to the caller or `/edit-profile`.

---

## 3. Technology Stack

| Layer | Technology | Version / Details |
| :--- | :--- | :--- |
| **Language** | Java | Java 21 LTS |
| **Framework** | Spring Boot | 3.5.13 (`spring-boot-starter-web`, `data-jpa`, `security`, `validation`, `thymeleaf`, `actuator`) |
| **Database** | MySQL | MySQL 8.0 (`mysql-connector-j`, Hibernate `ddl-auto=update`) |
| **Testing DB** | H2 Database | In-memory SQL engine for automated test profile |
| **Frontend** | Thymeleaf 3 + Bootstrap 5.3 | Server-side templates + Vanilla JS (`fetch` API polling, DOM sanitization) |
| **Email API** | Brevo Transactional Email API | HTTPS `POST https://api.brevo.com/v3/smtp/email` via Spring `RestClient` |
| **Containerization** | Docker & Docker Compose | Multi-stage build (`maven:3.9.9-eclipse-temurin-21` -> `eclipse-temurin:21-jre`) |
| **Cloud Hosting** | Railway | Managed container deployment + persistent MySQL volume |

---

## 4. Project Directory Structure

```text
AlumniBridge-project/
├── README.md                                        # Root project README & live demo overview
├── docs/                                            # End-to-end documentation, audits & design specs
│   ├── ALUMNIBRIDGE_END_TO_END_DOCUMENTATION.md     # This master reference manual
│   ├── ALUMNIBRIDGE_COMPLETE_PRODUCT_AUDIT.md       # Role-by-role audit & feature verification matrix
│   ├── ALUMNIBRIDGE_WORKFLOW_DIAGRAMS.md            # Mermaid sequence & architecture diagrams
│   └── ui-redesign-proposal/                        # Optional design system & UI exploration archive
└── Alumni-Bridge/                                   # Maven Spring Boot application root
    ├── Dockerfile                                   # Multi-stage Docker image definition (port 8127)
    ├── compose.yaml                                 # Local Docker Compose service definition
    ├── .env.example                                 # Safe environment variable template
    ├── pom.xml                                      # Maven dependencies & build plugins
    ├── docs/migrations/                             # SQL reference migration scripts
    │   ├── 01_spring_session_jdbc.sql
    │   └── 02_account_recovery_and_verification.sql
    └── src/
        ├── main/
        │   ├── java/com/yaswanth/Alumni_Bridge/
        │   │   ├── AlumniBridgeApplication.java     # Spring Boot entrypoint
        │   │   ├── config/                          # AuthInterceptor, SecurityConfig, WebMvcConfig, GlobalExceptionHandler
        │   │   ├── controller/                      # 8 MVC/REST controllers (Admin, Alumni, Auth, Dashboard, Event, Job, Message, Profile)
        │   │   ├── dto/                             # ConversationSummary, MessageResponseDto
        │   │   ├── entity/                          # 9 JPA entities (User, Profile, Job, Application, Event, EventRegistration, Message, PasswordResetToken, EmailVerificationToken)
        │   │   ├── repository/                      # 9 Spring Data JPA repositories
        │   │   └── service/                         # Business logic + email/ (BrevoEmailClient) + ratelimit/ + storage/
        │   └── resources/
        │       ├── application.properties           # Environment-driven configuration
        │       ├── static/                          # robots.txt, sitemap.xml, google67a108525c7cf5b8.html, images/default-avatar.svg
        │       └── templates/                       # 26 Thymeleaf page templates + 3 fragments (navbar, admin-navbar, footer)
        └── test/java/com/yaswanth/Alumni_Bridge/    # 17 unit & integration test classes (116 tests)
```

---

## 5. User Roles & Access Control (RBAC)

```text
+---------------------------------------------------------------------------------------+
|                                    GUEST VISITOR                                      |
|  - Public Landing Page (/), SEO endpoints (/robots.txt, /sitemap.xml, /google*.html)  |
|  - Register as Student or Alumni (/register), Sign In (/login)                        |
|  - Self-Service Password Reset (/forgot-password, /reset-password) & /verify-email    |
+---------------------------------------------------------------------------------------+
                                           |
                                           v Authenticated Session
+---------------------------------------------------------------------------------------+
|                              ALL AUTHENTICATED USERS                                  |
|  - Personal Dashboard (/dashboard) with live platform counts                          |
|  - Profile Viewing & Editing (/profile, /edit-profile, /save-profile + Avatar Upload) |
|  - Directory Search (/alumni) & Public Profile View (/view-user/{id})                 |
|  - Direct Peer-to-Peer Messaging (/messages, /chat/{id}, /api/messages/**)            |
|  - Job Board (/jobs, /jobs/{id}), Job Applications (/apply/{jobId}, /my-applications) |
|  - Community Events (/events), RSVP (/register-event/{id}), My Events (/my-events)    |
+------------------------------------------+--------------------------------------------+
                                           |
              +----------------------------+----------------------------+
              |                                                         |
              v Role: STUDENT                                           v Role: ALUMNI
+-----------------------------------------+   +-----------------------------------------+
|              STUDENT ROLE               |   |               ALUMNI ROLE               |
|  - Apply to alumni/admin job openings   |   |  - Publish Jobs (/post-job, /save-job)  |
|  - Upload & download own resumes        |   |  - Review Job Applicants & Resumes      |
|  - Track application status progression |   |  - Update Candidate Statuses            |
|  - Message alumni mentors & fellow      |   |  - Host Events (/create-event)          |
|    students directly                    |   |  - View Event Attendees Roster          |
|                                         |   |  - Toggle "Open for Mentorship" flag    |
+-----------------------------------------+   +-----------------------------------------+
                                                                        |
                                                                        v Role: ADMIN
+---------------------------------------------------------------------------------------+
|                                   ADMINISTRATOR ROLE                                  |
|  - Executive Analytics Dashboard (/admin/dashboard)                                   |
|  - User Management (/admin/users): Toggle Block/Unblock, Cascading Safe Delete        |
|  - Job Moderation (/admin/jobs) & Event Moderation (/admin/events)                    |
|  - Platform-Wide Application Oversight (/admin/applications)                          |
|  - Full access to all job/event creation & resume download endpoints                  |
+---------------------------------------------------------------------------------------+
```

---

## 6. Complete Feature Modules & Business Rules

### 6.1 Authentication, Registration & Session Security
- **Role Safety on Registration (`AuthController.java`)**: Self-registration (`POST /register`) accepts only `STUDENT` or `ALUMNI`. Any attempt to submit `ADMIN` or invalid roles automatically defaults to `STUDENT`.
- **Password Security**: Uses `BCryptPasswordEncoder`. Legacy plaintext passwords detected at login are transparently migrated to BCrypt hashes in `UserService`.
- **Rate Limiting (`RateLimiterService`)**:
  - **Login**: Max 5 failed attempts per 15-minute window (`ratelimit.login.*`).
  - **Registration**: Max 10 attempts per 1-hour window (`ratelimit.register.*`).
  - **Messaging**: Max 30 messages per 60-second window (`ratelimit.message.*`).
- **Session Cookie Hardening**: `HttpOnly=true`, `SameSite=Lax`, configurable `SESSION_COOKIE_SECURE` (`true` in HTTPS production), 30-minute timeout.
- **Open-Redirect Defense**: Login and registration validate `redirect` targets to ensure only internal relative paths starting with `/` (and not `//`) are honored.

### 6.2 Account Recovery & Email Verification (Brevo HTTPS API)
- **Why Brevo HTTPS API?**: Railway Free/Trial environments block outbound SMTP ports (`25`, `465`, `587`). `BrevoEmailClient` sends JSON payloads over standard HTTPS (`443`) to `https://api.brevo.com/v3/smtp/email` authenticated via the `api-key` header.
- **Anti-Enumeration**: `POST /forgot-password` always redirects with `?forgot_sent=true` whether the email exists or not.
- **Token Safety (`AccountRecoveryService`)**:
  - Password reset tokens expire in **15 minutes**; email verification tokens expire in **24 hours**.
  - Tokens are single-use (`used = true` after consumption).
  - If Brevo delivery fails (HTTP 401/403/429/4xx/5xx or network timeout), `EmailDeliveryException` aborts persistence of the unsent token and preserves any previously valid token.
  - Sensitive tokens, API keys, and reset links are never logged when `BREVO_API_KEY` is configured in production; in local dev mode (blank API key), verification/reset links print to console for testing.

### 6.3 User Profiles & Avatar Storage
- **Profile Fields**: Degree, Branch/Department, Graduation Year, Current Company, Experience, Skills, Bio, Phone, LinkedIn URL, GitHub URL, and `openForMentorship` toggle.
- **Avatar Uploads**: Validated by extension whitelist (`.jpg`, `.jpeg`, `.png`, `.webp`) and size limit (<= 10MB). Renamed with a UUID via `LocalStorageServiceImpl` and stored in `uploads/`. Mapped through `/uploads/*` single-segment resource handler in `WebMvcConfig`.

### 6.4 Alumni & Student Directory Discovery
- **Multi-Field JPQL Search (`UserRepository.searchDirectory`)**: Filters simultaneously across `keyword` (name, company, skills, branch, degree, graduation year), `role`, `company`, `skill`, `gradYear`, and `mentorship`.
- **Privacy & Integrity**: Excludes `ADMIN` accounts, blocked accounts (`blocked = true`), and the logged-in user from search results.

### 6.5 Career Job Board, Resume Inspection & Applicant Tracking
- **Job Creation**: Restricted to `ALUMNI` and `ADMIN` roles.
- **Applying for Jobs (`JobController` & `ApplicationService`)**:
  - **Self-Apply Guard**: Job authors cannot apply to their own job posting.
  - **Duplicate Guard**: Enforced by service check and database unique constraint `uk_user_job (user_id, job_id)`.
  - **Magic-Byte Resume Validation**: Inspects binary file signatures before saving to `uploads/resumes/`:
    - **PDF**: `%PDF-` header (`0x25 0x50 0x44 0x46 0x2D`)
    - **DOC**: OLE2 CFB signature (`D0 CF 11 E0 A1 B1 1A E1`)
    - **DOCX**: ZIP `PK\x03\x04` signature verified to contain `[Content_Types].xml` and `word/document.xml`
- **IDOR & Path Traversal Protection**:
  - Candidate resumes are stored outside the public `/uploads/*` static resource handler in `uploads/resumes/`.
  - Downloads via `/uploads/resumes/{fileName}` or `/applications/{id}/resume` check that the requester is the applicant, the job poster, or an `ADMIN`, and reject filenames containing `..`, `/`, or `\`.
- **Application Lifecycle**: `APPLIED` -> `IN_REVIEW` -> `SHORTLISTED` -> `ACCEPTED` / `REJECTED`.

### 6.6 Campus & Community Events
- **Creation**: Restricted to `ALUMNI` and `ADMIN` roles (`GET /create-event`, `POST /save-event`). Supports `In-Person`, `Virtual`, and `Hybrid` modes with optional meeting URLs.
- **RSVP**: Authenticated users register via `POST /register-event/{id}`. Duplicate registrations are blocked via `(user_id, event_id)` uniqueness.
- **Attendee Rosters**: Organizers and admins inspect registered attendees at `/events/{id}/attendees` and can start direct chats from the roster.

### 6.7 Direct Messaging & Real-Time Polling Chat
- **Open Peer-to-Peer Access**: Any authenticated user—including **student-to-student**, **student-to-alumni**, and **alumni-to-alumni**—can initiate chat via `/alumni`, `/view-user/{id}`, `/events/{id}/attendees`, or `/messages`.
- **Self-Chat Guard**: Users cannot open a chat or send messages to themselves.
- **Asynchronous Chat Mechanics (`MessageController` & `chat.html`)**:
  - `GET /api/messages/{otherUserId}` is polled asynchronously (`fetch`) to refresh thread messages and mark incoming messages `seen = true`.
  - `POST /api/messages/send` posts messages without full page reload, protected by CSRF headers (`_csrf`) and `RateLimiterService`.

### 6.8 Administrative Governance & Moderation
- **Executive Analytics (`/admin/dashboard`)**: Displays platform counts for Users, Alumni, Jobs, Events, and Applications.
- **Account Moderation (`/admin/users`)**:
  - `POST /admin/toggle-block/{id}` blocks/unblocks users (self-blocking prevented).
  - `POST /admin/delete-user/{id}` executes transactional cascading deletion across messages, event registrations, job applications, posted jobs (and their applications), and created events (self-deletion prevented).
- **Content & Application Moderation**: `/admin/jobs`, `/admin/events`, and `/admin/applications` allow auditing and deletion of inappropriate postings.

### 6.9 SEO, Search Console Verification & Frontend Fragments
- **Crawler Files (`src/main/resources/static/`)**:
  - `robots.txt`: Allows indexing of `/`, `/login`, `/register`, `/about`, `/forgot-password` while disallowing private routes (`/admin/`, `/dashboard`, `/chat/`, `/messages`, `/api/`) and referencing `sitemap.xml`.
  - `sitemap.xml`: Lists canonical public URLs with crawl priority and frequency.
  - `google67a108525c7cf5b8.html`: Google Search Console verification file permitted through `AuthInterceptor` and `WebMvcConfig` without login redirect.
- **SEO & Social Meta Tags**: `index.html`, `login.html`, and `register.html` include descriptive `<meta name="description">`, `robots` directives, canonical URL, OpenGraph (`og:*`), and Twitter Card tags.
- **Shared Footer Fragment (`fragments/footer.html`)**: Component `<style>` rules and inline `#0f172a` dark slate background styles are embedded directly inside the `<footer th:fragment="footer">` block so Thymeleaf fragment replacement preserves high-contrast styling across all 21 templates.

---

## 7. Database Architecture & Schema Dictionary

```mermaid
erDiagram
    USERS ||--o| PROFILE : "has 1:1"
    USERS ||--o{ JOB : "posts 1:N"
    USERS ||--o{ APPLICATION : "submits 1:N"
    JOB ||--o{ APPLICATION : "receives 1:N"
    USERS ||--o{ EVENT : "organizes 1:N"
    USERS ||--o{ EVENT_REGISTRATION : "registers 1:N"
    EVENT ||--o{ EVENT_REGISTRATION : "has 1:N"
    USERS ||--o{ MESSAGE : "sends/receives 1:N"
    USERS ||--o{ PASSWORD_RESET_TOKEN : "owns 1:N"
    USERS ||--o{ EMAIL_VERIFICATION_TOKEN : "owns 1:N"
```

| Table | Primary Key | Key Columns & Constraints | Purpose |
| :--- | :--- | :--- | :--- |
| `users` | `id` | `email` (UNIQUE), `password`, `role` (`STUDENT`/`ALUMNI`/`ADMIN`), `profile_image`, `blocked`, `email_verified` | Core user identity & security state |
| `profile` | `id` | `user_id` (FK, UNIQUE), `skills`, `company`, `experience`, `bio`, `degree`, `branch`, `graduation_year`, `phone`, `linkedin_url`, `github_url`, `open_for_mentorship` | Academic & professional profile metadata |
| `job` | `id` | `title`, `company`, `description`, `location`, `salary`, `job_type`, `experience_required`, `deadline`, `status`, `posted_by` (FK) | Career & internship postings |
| `application` | `id` | `job_id` (FK), `user_id` (FK), `status`, `applied_date`, `resume`, `resume_url`, `cover_note`, `UNIQUE(user_id, job_id)` | Job applications & candidate pipeline |
| `event` | `id` | `title`, `description`, `location`, `date`, `time`, `event_mode`, `meeting_link`, `created_by_id` (FK) | Campus & virtual events |
| `event_registration` | `id` | `event_id` (FK), `user_id` (FK), `registration_date`, `UNIQUE(user_id, event_id)` | Event RSVP records |
| `message` | `id` | `sender_id` (FK), `receiver_id` (FK), `content`, `timestamp`, `seen` | Direct 1-to-1 chat messages & read status |
| `password_reset_token` | `id` | `token` (UNIQUE), `user_id` (FK), `expiry_date`, `used` | Single-use 15-min password reset tokens |
| `email_verification_token` | `id` | `token` (UNIQUE), `user_id` (FK), `expiry_date`, `used` | Single-use 24-hr email verification tokens |

---

## 8. Complete Route & API Reference

### Public, Auth & SEO Routes
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/` | Public landing page | Public |
| `GET` / `POST` | `/register` | User registration (`STUDENT` / `ALUMNI`) | Public |
| `GET` / `POST` | `/login` | Authentication & session login | Public |
| `GET` / `POST` | `/forgot-password` | Password reset email trigger | Public |
| `GET` / `POST` | `/reset-password` | Token verification & password update | Public |
| `GET` | `/verify-email` | Account verification link handler | Public |
| `GET` / `POST` | `/logout` | Session invalidation | Public / Auth |
| `GET` | `/robots.txt`, `/sitemap.xml`, `/google*.html` | Search crawler & Google Search Console verification | Public |
| `GET` | `/actuator/health` | Container health & readiness probe | Public |

### Member, Directory & Messaging Routes
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/dashboard` | Role-aware dashboard counters | Authenticated |
| `GET` | `/profile`, `/edit-profile` | View and edit own profile | Authenticated |
| `POST` | `/save-profile` | Save profile updates & avatar upload | Authenticated |
| `GET` | `/alumni` | Search & filter directory | Authenticated |
| `GET` | `/view-user/{id}` | View another member's profile | Authenticated |
| `GET` | `/messages` | Conversation inbox grouped by partner | Authenticated |
| `GET` | `/chat/{id}` | Direct chat thread view | Authenticated |
| `POST` | `/send-message` | Form-based message send fallback | Authenticated |
| `GET` | `/api/messages/{otherUserId}` | JSON polling endpoint & seen marker | Authenticated |
| `POST` | `/api/messages/send` | JSON/Fetch message send API | Authenticated |

### Jobs, Resumes & Events Routes
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/jobs`, `/jobs/{id}` | Browse active jobs & view details | Authenticated |
| `GET` / `POST` | `/post-job`, `/save-job` | Create a new job posting | `ALUMNI`, `ADMIN` |
| `POST` | `/apply/{jobId}` | Submit application + resume file | Authenticated |
| `GET` | `/my-applications` | View personal application history | Authenticated |
| `GET` | `/jobs/{id}/applications` | Review applicants for a posted job | Job Owner, `ADMIN` |
| `POST` | `/jobs/application/{id}/status` | Update candidate status | Job Owner, `ADMIN` |
| `GET` | `/uploads/resumes/{fileName}`, `/applications/{id}/resume` | Authorized resume download | Applicant, Poster, `ADMIN` |
| `GET` | `/events`, `/my-events` | Browse events & personal RSVPs | Authenticated |
| `GET` / `POST` | `/create-event`, `/save-event` | Create campus/virtual event | `ALUMNI`, `ADMIN` |
| `POST` | `/register-event/{id}` | RSVP to an event | Authenticated |
| `GET` | `/events/{id}/attendees` | View event attendee list | Organizer, `ADMIN` |

### Admin Routes
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/admin/dashboard` | Platform analytics console | `ADMIN` |
| `GET` | `/admin/users` | User directory & status controls | `ADMIN` |
| `POST` | `/admin/toggle-block/{id}` | Block or unblock user account | `ADMIN` |
| `POST` | `/admin/delete-user/{id}` | Cascading delete user & related data | `ADMIN` |
| `GET` | `/admin/jobs` | Job moderation queue | `ADMIN` |
| `POST` | `/admin/delete-job/{id}` | Delete job & child applications | `ADMIN` |
| `GET` | `/admin/events` | Event moderation queue | `ADMIN` |
| `POST` | `/admin/delete-event/{id}` | Delete event & child RSVPs | `ADMIN` |
| `GET` | `/admin/applications` | Platform-wide application oversight | `ADMIN` |

---

## 9. Local Development, Docker & Railway Deployment

### Option A: Local Development (Maven)
1. Ensure **Java 21** and **MySQL 8.0** are running locally (`alumni_db` database created).
2. Configure environment variables or rely on defaults in `application.properties` (`localhost:3306/alumni_db`, port `8127`).
3. Run the application from `Alumni-Bridge/`:
   ```bash
   .\mvnw.cmd spring-boot:run
   ```
   *(If `BREVO_API_KEY` is blank locally, verification/reset links are safely logged to the console for dev testing.)*

### Option B: Docker Compose
1. Copy `Alumni-Bridge/.env.example` to `Alumni-Bridge/.env` and fill in database and Brevo values.
2. Start the container from `Alumni-Bridge/`:
   ```bash
   docker compose up --build
   ```

### Option C: Railway Production Deployment
Railway connects directly to GitHub (`master` branch, root directory `/Alumni-Bridge`) and builds `Alumni-Bridge/Dockerfile` automatically on push.

| Variable | Value / Format | Purpose |
| :--- | :--- | :--- |
| `PORT` | Injected by Railway (fallback `8127`) | HTTP port |
| `MYSQL_JDBC_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}` | Managed MySQL connection |
| `MYSQLUSER` | `${{MySQL.MYSQLUSER}}` | Database user |
| `MYSQLPASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | Database password |
| `SESSION_COOKIE_SECURE` | `true` | Enforces HTTPS-only session cookies |
| `BREVO_API_KEY` | `xkeysib-...` | Brevo HTTPS v3 API authentication |
| `BREVO_SENDER_EMAIL` | Verified sender email | Sender address for transactional emails |
| `BREVO_SENDER_NAME` | `AlumniBridge Team` | Display sender name |

---

## 10. Automated Testing & QA Verification

Executed from `Alumni-Bridge/` via `.\mvnw.cmd test`: **116 tests across 17 test classes (100% passing, 0 failures, 0 skipped)**.

| Test Suite | Coverage Area |
| :--- | :--- |
| `AuthInterceptorTest` | Public routes, SEO allowlist (`/robots.txt`, `/sitemap.xml`, `/google*.html`), non-image upload protection, live DB block eviction |
| `CsrfSecurityTest` | Synchronizer Token Pattern CSRF enforcement on mutations |
| `JvmMemoryConstraintTest` | Container heap/memory configuration validation |
| `WebMvcConfigTest` | Static resource & single-segment upload handler isolation |
| `AuthWorkflowTest` | Registration, role escalation guard, login, rate limits, password recovery flows |
| `AdminControllerTest` | Admin RBAC, self-block/delete prevention, moderation views |
| `JobControllerTest` | Job posting, magic-byte resume inspection, IDOR resume guard, self-apply guard |
| `MessageControllerTest` | Direct chat polling, message sending, unread indicators, self-chat prevention |
| `AccountRecoveryServiceTest` | Token TTL, single-use invalidation, preserving existing tokens on email API failure |
| `ApplicationServiceTest` | Application persistence & duplicate prevention |
| `EventServiceTest` | Event creation, RSVP registration & duplicate prevention |
| `JobServiceTest` | Job persistence & retrieval |
| `UserServiceTest` | BCrypt hashing, plaintext migration, directory search, cascading delete |
| `BrevoEmailClientTest` | Mocked RestClient responses (`201`, `400`, `401`, `403`, `429`, `500`, network failures) |
| `EmailServiceImplTest` | Production Brevo delegation vs. blank-key dev mode console logging |
| `RateLimiterServiceTest` | Sliding-window rate limits for login, registration, and messaging |
| `StorageServiceTest` | UUID filename generation, path traversal rejection, file persistence |

---

## 11. Operational Runbook & Known Maintenance Notes

1. **Granting Admin Access**: No hardcoded admin credentials exist in Git. Register a normal user via `/register`, then run in Railway MySQL:
   ```sql
   UPDATE users SET role = 'ADMIN', email_verified = 1 WHERE email = 'your-email@example.com';
   ```
2. **Zero-Downtime Deployments**: Pushing to `master` builds the new Docker container in the background while the live container continues serving traffic until `/actuator/health` reports healthy.
3. **File Upload Persistence**: Database records persist permanently in Railway's `mysql-volume`. To persist user-uploaded profile photos and resumes across container rebuilds, mount a Railway Volume at `/app/uploads`.
4. **Google Search Indexing**: Ownership is verified via `google67a108525c7cf5b8.html` and `sitemap.xml` is registered in Google Search Console.
