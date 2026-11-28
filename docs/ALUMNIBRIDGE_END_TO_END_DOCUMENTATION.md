# 🎓 AlumniBridge — Comprehensive End-to-End Product & Technical Documentation

**Platform Version:** 1.0 (Production Release)  
**Live Production URL:** [https://alumni-bridge-production.up.railway.app](https://alumni-bridge-production.up.railway.app)  
**Repository:** [https://github.com/nagaratnakarmandadi/Alumni-Bridge](https://github.com/nagaratnakarmandadi/Alumni-Bridge)  
**Documentation Date:** November 2026  

---

## Table of Contents
1. [Product Overview & Value Proposition](#1-product-overview--value-proposition)
2. [Technology Stack & Architecture](#2-technology-stack--architecture)
3. [User Roles & Permissions (RBAC)](#3-user-roles--permissions-rbac)
4. [Complete Feature Modules](#4-complete-feature-modules)
   - [4.1 Authentication & Security](#41-authentication--security)
   - [4.2 User Profile Management](#42-user-profile-management)
   - [4.3 Alumni Directory & Discovery](#43-alumni-directory--discovery)
   - [4.4 Career Job Board & Applicant Tracking](#44-career-job-board--applicant-tracking)
   - [4.5 Campus & Community Events](#45-campus--community-events)
   - [4.6 Direct Messaging & Real-Time Chat](#46-direct-messaging--real-time-chat)
   - [4.7 Account Recovery & Verification](#47-account-recovery--verification)
   - [4.8 Administrative Governance & Moderation](#48-administrative-governance--moderation)
5. [Database Architecture & Schema Dictionary](#5-database-architecture--schema-dictionary)
6. [API & Route Reference Guide](#6-api--route-reference-guide)
7. [Production Deployment & Environment Setup](#7-production-deployment--environment-setup)
8. [Automated Testing & QA Verification](#8-automated-testing--qa-verification)
9. [Operational Guide (Admin Management & Troubleshooting)](#9-operational-guide)

---

## 1. Product Overview & Value Proposition

**AlumniBridge** is an enterprise-grade full-stack collegiate networking platform designed to bridge the gap between current university students, graduated alumni, and institutional administrators. 

### Core Problems Solved:
- **Disjointed Alumni Engagement**: Replaces fragmented social media groups and static spreadsheets with a centralized collegiate directory.
- **Student Mentorship Access**: Connects aspiring students with industry veterans open to offering career advice and mock interviews via real-time messaging and mentorship tags.
- **Targeted Campus Recruitment**: Allows verified alumni working at top companies to publish job and internship openings directly to their alma mater's talent pool.
- **Campus Community Events**: Coordinates academic webinars, career fairs, and reunion events with automated RSVP management.
- **Institutional Governance**: Gives university administrators complete visibility, user moderation, content controls, and placement application oversight.

---

## 2. Technology Stack & Architecture

### Backend & Core Framework
- **Runtime**: Java 21 LTS (Amazon Corretto / Oracle OpenJDK)
- **Framework**: Spring Boot 3.5.13
- **Security**: Spring Security 6.2 (Synchronizer Token CSRF, Session Fixation Migration, BCrypt hashing)
- **Interceptors**: Spring `HandlerInterceptor` (`AuthInterceptor`) for real-time account status checks
- **ORM & Data Access**: Spring Data JPA / Hibernate ORM
- **HTTP Client**: Spring 6 `RestClient` connecting over outbound HTTPS (port 443) to Brevo API
- **Embedded Web Server**: Apache Tomcat 10.1 (Configured for up to 30MB multipart requests)

### Frontend & UI
- **Template Engine**: Thymeleaf 3 (Server-side rendering with dynamic role-based DOM evaluation)
- **CSS Framework**: Bootstrap 5.3 (Responsive desktop grid & off-canvas mobile navigation)
- **Client Scripting**: Vanilla JavaScript (Async/Await Fetch API, real-time polling, CSRF header attachment)
- **Typography & Icons**: Segoe UI / System Font Stack, Unicode iconography

### Infrastructure & Persistence
- **Database Engine**: MySQL 8.0 (Managed service with HikariCP connection pooling)
- **File Storage**: Local persistent disk mount (`/uploads/` for avatars, `/uploads/resumes/` for candidate CVs)
- **Email Gateway**: Brevo HTTPS Transactional Email API v3 (REST endpoint: `POST https://api.brevo.com/v3/smtp/email`)
- **Hosting Platform**: Railway Container Cloud (Docker-based multi-stage containerization)

---

## 3. User Roles & Permissions (RBAC)

AlumniBridge enforces strict Role-Based Access Control through a combination of the application interceptor (`AuthInterceptor`) and controller-level authorization checks:

```
+---------------------------------------------------------------------------------------+
|                                    GUEST VISITOR                                      |
|  - View Landing Page (/)                                                              |
|  - Register as Student or Alumni (/register)                                          |
|  - Sign In (/login)                                                                   |
|  - Self-Service Password Reset Request (/forgot-password, /reset-password)            |
|  - Single-Use Email Verification (/verify-email)                                      |
+---------------------------------------------------------------------------------------+
                                           |
                                           v Authenticated
+---------------------------------------------------------------------------------------+
|                                    AUTHENTICATED USER                                 |
|  - Access Personal Dashboard (/dashboard)                                             |
|  - Edit Personal Profile & Upload Avatar (/profile, /edit-profile)                    |
|  - Search Global Directory (/alumni) & View Member Profiles (/view-user/{id})         |
|  - Participate in Direct Peer-to-Peer Chat (/messages, /chat/{id})                    |
|  - Browse Active Career Postings (/jobs, /jobs/{id})                                  |
|  - Browse Community Events (/events) & RSVP (/register-event/{id})                    |
|  - View Registered Events (/my-events)                                                |
+------------------------------------------+--------------------------------------------+
                                           |
              +----------------------------+----------------------------+
              |                                                         |
              v Role: STUDENT                                           v Role: ALUMNI
+-----------------------------------------+   +-----------------------------------------+
|              STUDENT ROLE               |   |               ALUMNI ROLE               |
|  - Submit Job Applications with Resumes |   |  - Publish Job Openings (/post-job)     |
|  - Track Application Statuses           |   |  - Review Candidate Applicants Portal   |
|    (/my-applications)                   |   |  - Securely Stream Candidate Resumes    |
|  - Filter Alumni by Mentorship Status   |   |  - Update Candidate Application Statuses|
|                                         |   |  - Create Campus Events (/create-event) |
|                                         |   |  - View Event Attendees Roster          |
|                                         |   |  - Toggle Mentorship Availability Flag  |
+-----------------------------------------+   +-----------------------------------------+
                                                                        |
                                                                        v Role: ADMIN
+---------------------------------------------------------------------------------------+
|                                   ADMINISTRATOR ROLE                                  |
|  - Complete Administrative Console (/admin/dashboard) with platform analytics         |
|  - User Management (/admin/users): Instant user blocking & unblocking                 |
|  - Safe Cascading User Deletion across all 8 relational tables                        |
|  - Job Content Moderation (/admin/jobs) & Event Moderation (/admin/events)            |
|  - Platform-wide Application Oversight Portal (/admin/applications)                   |
|  - Full access to all Student and Alumni posting and viewing capabilities             |
+---------------------------------------------------------------------------------------+
```

---

## 4. Complete Feature Modules

### 4.1 Authentication & Security
- **Self-Registration**: Public route at `/register`. Automatically defaults non-alumni submissions to `STUDENT` to prevent administrative privilege escalation.
- **BCrypt Password Hashing**: Passwords stored as one-way salted hashes (`$2a$10$...`). Automatic plaintext migration upgrades legacy passwords on initial login.
- **Brute-Force Rate Limiting**: `RateLimiterService` enforces a sliding window:
  - Login: Max 5 failed attempts per 15 minutes per IP + Email combination.
  - Registration: Max 10 attempts per hour per IP.
  - Messaging: Max 30 messages per minute per User + IP.
- **Session Fixation Defense**: Spring Security migrates session IDs upon login to prevent session hijacking.
- **Synchronizer Token Pattern CSRF**: Issues `XSRF-TOKEN` cookie via `CookieCsrfTokenRepository.withHttpOnlyFalse()`. Embedded in all forms and injected into AJAX fetch headers.
- **Real-Time Block Check**: `AuthInterceptor` re-queries MySQL on every request. If an admin blocks an account, the active user's session is instantly invalidated.

### 4.2 User Profile Management
- **Academic & Professional Fields**: Degree, Branch/Major, Graduation Year, Current Company, Years of Experience, Technical Skills, Bio, Phone Number, LinkedIn URL, GitHub URL.
- **Avatar Photo Upload**: Handled via `POST /save-profile`. Whitelist validates extensions (`.jpg`, `.jpeg`, `.png`, `.webp`) and enforces a 10MB limit. File is renamed to a random UUID to prevent collision and stored under `uploads/`.
- **Mentorship Availability Toggle**: Checkbox `openForMentorship` displays a prominent `🤝 Mentor` badge on directory cards.

### 4.3 Alumni Directory & Discovery
- **Global Search**: Handled via `GET /alumni`. Executes a dynamic JPQL query with `LEFT JOIN FETCH` on profile data.
- **Filtering Options**:
  - Keyword search across name, company, skills, branch, degree, and graduation year.
  - Role filter (`STUDENT`, `ALUMNI`, or All).
  - Dedicated Company, Technical Skill, and Graduation Year filters.
  - Mentorship filter (`openForMentorship == true`).
- **Privacy Controls**: Directory automatically excludes administrative accounts, blocked accounts, and the currently logged-in user.

### 4.4 Career Job Board & Applicant Tracking
- **Job Publishing**: Available to `ALUMNI` and `ADMIN` at `/post-job`. Captures Title, Company, Description, Location, Salary, Job Type (Full-time, Part-time, Internship), Experience Level, and Application Deadline.
- **Job Details View**: Accessible at `/jobs/{id}`. Displays requirements and application modal.
- **Application Submission**:
  - `POST /apply/{jobId}` with attached `resumeFile`.
  - **Self-Apply Guard**: Job posters cannot apply to their own job.
  - **Duplicate Guard**: Prevented at application level and database level (`UNIQUE KEY uk_user_job`).
  - **Magic-Byte Document Inspection**: Inspects raw binary header bytes:
    - PDF: Verifies `%PDF-` (`0x25, 0x50, 0x44, 0x46, 0x2D`).
    - DOC: Verifies OLE CFB header (`D0 CF 11 E0 A1 B1 1A E1`).
    - DOCX: Verifies ZIP `PK\x03\x04` containing `[Content_Types].xml` and `word/document.xml`.
  - Max size: 10MB. Stored under isolated directory `uploads/resumes/`.
- **Recruiter Applicant Review Portal**:
  - `/jobs/{id}/applications`. Guarded by IDOR ownership check (only the job creator or an admin can access).
  - Displays candidate details and applied dates.
- **Secure Resume Streaming**:
  - `/uploads/resumes/{fileName}` and `/applications/{id}/resume`.
  - Access is strictly restricted to the candidate, the job poster, or an admin. Blocks directory traversal attacks (`..`, `/`, `\`).
- **Candidate Status Pipeline**:
  - `POST /jobs/application/{id}/status`.
  - Recruiter updates status: `APPLIED` -> `IN_REVIEW` -> `SHORTLISTED` -> `ACCEPTED` -> `REJECTED`.
  - Student views updates under `/my-applications`.

### 4.5 Campus & Community Events
- **Event Creation**: Available to `ALUMNI` and `ADMIN` at `/create-event`. Captures Title, Description, Location, Date, Time, Mode (In-person/Virtual), and Meeting Link.
- **Event Directory**: `/events` lists all events with batch-preloaded RSVP status badges.
- **RSVP Management**:
  - `POST /register-event/{id}` records RSVP in `event_registration`.
  - Database unique key `(user_id, event_id)` prevents duplicate registrations.
- **Attendee Oversight**: `/events/{id}/attendees` gives event organizers and admins a real-time list of all registered attendees.
- **Personal RSVPs**: Users track registered events under `/my-events`.

### 4.6 Direct Messaging & Real-Time Chat
- **Inbox Overview**: `/messages` groups all direct messages by conversation partner, displaying the latest snippet, timestamp, and unread badge counters.
- **Thread View**: `/chat/{id}` loads full message history between two users.
- **Real-Time Polling**: Frontend JavaScript polls `GET /api/messages/{otherUserId}` every 3.5 seconds.
- **Non-Blocking Sending**: Form sends messages via `POST /api/messages/send` using the Fetch API, instantly appending message bubbles without page refresh.
- **Read Receipts**: Incoming messages are automatically marked `seen = true` upon viewing the thread.
- **Safety**: Self-chat is blocked; message content is sanitized using DOM `textContent` to prevent XSS.

### 4.7 Account Recovery & Verification
- **Anti-Enumeration Password Reset**: Submitting `/forgot-password` returns a neutral notification (`?forgot_sent=true`) regardless of whether the email exists in the database.
- **Token Security**: Tokens are generated using cryptographic UUIDs with a 15-minute TTL stored in `password_reset_token`.
- **Brevo HTTPS API Dispatch**: Sends professional HTML emails with direct reset links over port 443.
- **Resilient Token Management**: If the email API encounters rate limits or errors, existing user tokens are preserved and the unsent token is not committed.
- **Token Validation**: Clicking the link opens `/reset-password?token=...`. Verifies token exists, has not expired, and has not been used (`used = false`).
- **Password Update**: Successfully updating invalidates the token (`used = true`) and saves the new BCrypt hashed password.

### 4.8 Administrative Governance & Moderation
- **Analytics Console**: `/admin/dashboard` displays real-time counters: Total Users, Verified Alumni, Active Jobs, Scheduled Events, and Total Applications.
- **User Moderation**:
  - `/admin/users` lists all registered accounts.
  - `POST /admin/toggle-block/{id}` toggles account block status. Blocked users are evicted from their active session on their next request.
  - Self-action guard prevents administrators from blocking or deleting their own account.
- **Cascading User Deletion**:
  - `POST /admin/delete-user/{id}` executes within an `@Transactional` block.
  - Safely deletes messages, applications, event registrations, posted jobs, and created events before deleting the user record.
- **Content Moderation**:
  - Delete inappropriate jobs via `/admin/delete-job/{id}`.
  - Delete canceled events via `/admin/delete-event/{id}`.
- **Application Oversight**: `/admin/applications` allows auditing all job applications submitted across the platform.

---

## 5. Database Architecture & Schema Dictionary

```
+---------------------------------------------------------------------------------------+
|                                  DATABASE ENTITY MAP                                  |
+---------------------------------------------------------------------------------------+
|  users (Primary Identity & Security)                                                  |
|    ├── profile (1:1 Child, Cascading Orphan Removal)                                  |
|    ├── job (1:N Parent, posted_by)                                                    |
|    │     └── application (1:N Child, candidate submissions)                           |
|    ├── event (1:N Parent, created_by)                                                 |
|    │     └── event_registration (1:N Child, attendee RSVPs)                           |
|    ├── message (1:N Sender, 1:N Receiver)                                             |
|    ├── password_reset_token (1:N Child)                                               |
|    └── email_verification_token (1:N Child)                                           |
+---------------------------------------------------------------------------------------+
```

### Table Dictionaries

#### 1. `users`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique user identifier |
| `name` | `VARCHAR(255)` | `NOT NULL` | User full name |
| `email` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Login email address |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt password hash |
| `role` | `VARCHAR(50)` | `NOT NULL` | Role: `STUDENT`, `ALUMNI`, `ADMIN` |
| `profile_image` | `VARCHAR(255)` | `NULLABLE` | UUID image filename in `/uploads/` |
| `blocked` | `TINYINT(1)` | `NOT NULL`, `DEFAULT 0` | Account deactivation flag |
| `email_verified`| `TINYINT(1)` | `NOT NULL`, `DEFAULT 1` | Email verification status |

#### 2. `profile`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique profile identifier |
| `user_id` | `BIGINT` | `FK -> users.id`, `UNIQUE` | Linked user account |
| `skills` | `VARCHAR(255)` | `NULLABLE` | Comma-separated technical skills |
| `company` | `VARCHAR(255)` | `NULLABLE` | Current employer or company |
| `experience` | `VARCHAR(255)` | `NULLABLE` | Years of experience |
| `bio` | `TEXT` | `NULLABLE` | Detailed biography |
| `degree` | `VARCHAR(255)` | `NULLABLE` | Academic degree (e.g. B.Tech, M.S.) |
| `branch` | `VARCHAR(255)` | `NULLABLE` | Department (e.g. Computer Science) |
| `graduation_year`| `VARCHAR(50)` | `NULLABLE` | Graduation year (e.g. 2024) |
| `phone` | `VARCHAR(50)` | `NULLABLE` | Contact phone number |
| `linkedin_url` | `VARCHAR(255)` | `NULLABLE` | LinkedIn profile URL |
| `github_url` | `VARCHAR(255)` | `NULLABLE` | GitHub profile URL |
| `open_for_mentorship` | `TINYINT(1)`| `DEFAULT 0` | Mentorship availability flag |

#### 3. `job`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique job identifier |
| `title` | `VARCHAR(255)` | `NOT NULL` | Job title |
| `company` | `VARCHAR(255)` | `NOT NULL` | Hiring company name |
| `description` | `TEXT` | `NULLABLE` | Detailed job requirements |
| `location` | `VARCHAR(255)` | `NULLABLE` | Office location or Remote |
| `salary` | `VARCHAR(100)` | `NULLABLE` | Compensation details |
| `job_type` | `VARCHAR(50)` | `NULLABLE` | Full-time, Part-time, Internship |
| `experience_required` | `VARCHAR(100)` | `NULLABLE` | Required experience level |
| `deadline` | `VARCHAR(50)` | `NULLABLE` | Application deadline date |
| `status` | `VARCHAR(50)` | `NOT NULL`, `DEFAULT 'ACTIVE'` | Job status |
| `posted_by` | `BIGINT` | `FK -> users.id` | Alumnus or admin who posted job |

#### 4. `application`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique application identifier |
| `job_id` | `BIGINT` | `FK -> job.id` | Target job |
| `user_id` | `BIGINT` | `FK -> users.id` | Applying student/user |
| `status` | `VARCHAR(50)` | `DEFAULT 'APPLIED'` | Status: `APPLIED`, `IN_REVIEW`, `SHORTLISTED`, `ACCEPTED`, `REJECTED` |
| `applied_date` | `VARCHAR(50)` | `NULLABLE` | Submission timestamp |
| `resume` | `VARCHAR(255)` | `NULLABLE` | Stored resume filename |
| `resume_url` | `VARCHAR(255)` | `NULLABLE` | Alternate resume reference |
| `cover_note` | `TEXT` | `NULLABLE` | Optional candidate note |
| *Composite Key*| `(user_id, job_id)` | `UNIQUE` | Prevents duplicate applications |

#### 5. `event`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique event identifier |
| `title` | `VARCHAR(255)` | `NOT NULL` | Event title |
| `description` | `TEXT` | `NULLABLE` | Event agenda and details |
| `location` | `VARCHAR(255)` | `NULLABLE` | Physical venue or campus room |
| `date` | `DATE` | `NULLABLE` | Scheduled date |
| `time` | `VARCHAR(50)` | `NULLABLE` | Scheduled time |
| `event_mode` | `VARCHAR(50)` | `NULLABLE` | In-Person, Virtual, Hybrid |
| `meeting_link`| `VARCHAR(255)` | `NULLABLE` | Virtual conferencing URL |
| `created_by_id`| `BIGINT` | `FK -> users.id` | Event organizer |

#### 6. `event_registration`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique RSVP identifier |
| `event_id` | `BIGINT` | `FK -> event.id` | Target event |
| `user_id` | `BIGINT` | `FK -> users.id` | Registered attendee |
| `registration_date` | `VARCHAR(50)` | `NULLABLE` | RSVP date |
| *Composite Key*| `(user_id, event_id)` | `UNIQUE` | Prevents duplicate registrations |

#### 7. `message`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique message identifier |
| `sender_id` | `BIGINT` | `FK -> users.id` | Message sender |
| `receiver_id` | `BIGINT` | `FK -> users.id` | Message recipient |
| `content` | `TEXT` | `NOT NULL` | Chat message body |
| `timestamp` | `DATETIME` | `NULLABLE` | Dispatch timestamp |
| `seen` | `TINYINT(1)` | `DEFAULT 0` | Read receipt status |

#### 8. `password_reset_token`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Token identifier |
| `token` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Cryptographic reset token |
| `user_id` | `BIGINT` | `FK -> users.id` | Target user account |
| `expiry_date` | `DATETIME` | `NOT NULL` | Expiration timestamp (15 min TTL)|
| `used` | `TINYINT(1)` | `DEFAULT 0` | Single-use flag |

#### 9. `email_verification_token`
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Token identifier |
| `token` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Single-use verification token |
| `user_id` | `BIGINT` | `FK -> users.id` | Registered user |
| `expiry_date` | `DATETIME` | `NOT NULL` | Expiration timestamp (24 hr TTL) |
| `used` | `TINYINT(1)` | `DEFAULT 0` | Single-use flag |

---

## 6. API & Route Reference Guide

### Public / Authentication Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/` | Public landing page | Public |
| `GET` | `/login` | Render login form | Public |
| `POST` | `/login` | Authenticate user credentials & establish session | Public |
| `GET` | `/register` | Render registration form | Public |
| `POST` | `/register` | Register new student or alumnus account | Public |
| `GET` | `/forgot-password` | Render password reset request form | Public |
| `POST` | `/forgot-password` | Submit reset request (triggers Brevo email) | Public |
| `GET` | `/reset-password` | Validate reset token & render password update form | Public |
| `POST` | `/reset-password` | Submit new password & invalidate token | Public |
| `GET` | `/verify-email` | Verify registration email token | Public |
| `GET`/`POST` | `/logout` | Invalidate active session & redirect to login | Authenticated |

### Dashboard & Profile Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/dashboard` | View metrics & role-based quick actions | Authenticated |
| `GET` | `/profile` | View personal profile | Authenticated |
| `GET` | `/edit-profile` | Render profile edit form | Authenticated |
| `POST` | `/save-profile` | Save profile data & upload avatar | Authenticated |

### Directory & Networking Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/alumni` | Search & filter alumni/students directory | Authenticated |
| `GET` | `/view-user/{id}` | Inspect another user's public profile | Authenticated |

### Jobs & Applications Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/jobs` | View active job board | Authenticated |
| `GET` | `/jobs/{id}` | View job details & requirements | Authenticated |
| `GET` | `/post-job` | Render job creation form | `ALUMNI`, `ADMIN` |
| `POST` | `/save-job` | Publish new job posting | `ALUMNI`, `ADMIN` |
| `POST` | `/apply/{jobId}` | Submit application with verified resume | Authenticated |
| `GET` | `/jobs/{id}/applications` | Review candidates for a job | Job Owner, `ADMIN` |
| `POST` | `/jobs/application/{id}/status` | Update candidate status | Job Owner, `ADMIN` |
| `GET` | `/uploads/resumes/{fileName}` | Download resume file | Applicant, Poster, `ADMIN` |
| `GET` | `/applications/{id}/resume` | Download resume by application ID | Applicant, Poster, `ADMIN` |
| `GET` | `/my-applications` | Track user's submitted job applications | Authenticated |

### Events Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/events` | View community events | Authenticated |
| `GET` | `/create-event` | Render event creation form | `ALUMNI`, `ADMIN` |
| `POST` | `/save-event` | Publish new campus event | `ALUMNI`, `ADMIN` |
| `POST` | `/register-event/{id}` | RSVP for event | Authenticated |
| `GET` | `/events/{id}/attendees` | View event attendee list | Organizer, `ADMIN` |
| `GET` | `/my-events` | View user's registered events | Authenticated |

### Messaging Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/messages` | Conversation inbox grouped by peer | Authenticated |
| `GET` | `/chat/{id}` | Direct chat view with message thread | Authenticated |
| `POST` | `/send-message` | Form-based message send fallback | Authenticated |
| `GET` | `/api/messages/{id}` | Polling API endpoint (returns JSON thread) | Authenticated |
| `POST` | `/api/messages/send` | AJAX message dispatch endpoint | Authenticated |

### Administrative Endpoints
| Method | Path | Description | Access |
| :--- | :--- | :--- | :--- |
| `GET` | `/admin/dashboard` | Administrative executive analytics | `ADMIN` only |
| `GET` | `/admin/users` | User management list | `ADMIN` only |
| `POST` | `/admin/toggle-block/{id}` | Block/unblock user account | `ADMIN` only |
| `POST` | `/admin/delete-user/{id}` | Safe cascading user deletion | `ADMIN` only |
| `GET` | `/admin/jobs` | Job moderation list | `ADMIN` only |
| `POST` | `/admin/delete-job/{id}` | Delete job posting & applications | `ADMIN` only |
| `GET` | `/admin/events` | Event moderation list | `ADMIN` only |
| `POST` | `/admin/delete-event/{id}` | Delete event & registrations | `ADMIN` only |
| `GET` | `/admin/applications` | Platform-wide application oversight | `ADMIN` only |

---

## 7. Production Deployment & Environment Setup

AlumniBridge is pre-configured for instant zero-downtime containerized deployment on Railway, Render, or Docker.

### Railway Environment Variables Checklist
Configure these variables in your Railway Project Settings:

| Environment Variable | Recommended Value / Template | Purpose |
| :--- | :--- | :--- |
| `PORT` | *(Provided dynamically by Railway, default: 8127)* | HTTP listening port |
| `MYSQL_JDBC_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?allowPublicKeyRetrieval=true&useSSL=false` | MySQL connection string |
| `MYSQLUSER` | `${{MySQL.MYSQLUSER}}` | MySQL username |
| `MYSQLPASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | MySQL password |
| `SESSION_COOKIE_SECURE` | `true` | Enforces `Secure` flag on HTTPS cookies |
| `BREVO_API_KEY` | *(Your Brevo API Key `xkeysib-...`)* | Transactional email auth over port 443 |
| `BREVO_SENDER_EMAIL` | `noreply@yourdomain.com` | Verified Brevo sender address |
| `BREVO_SENDER_NAME` | `AlumniBridge` | Display name in outgoing emails |
| `JAVA_OPTS` | `-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError` | JVM container memory tuning |

---

## 8. Automated Testing & QA Verification

The codebase includes an exhaustive automated test suite verified via Maven Surefire:
- **Total Tests**: `116`
- **Pass Rate**: `100% (116 Passed, 0 Failed, 0 Skipped)`
- **Build Execution Time**: `~22 seconds`

### Test Suites Included:
1. `AuthInterceptorTest` (8 tests): RBAC route protection, static resource whitelisting, unauthenticated redirect target preservation, and real-time block checks.
2. `CsrfSecurityTest` (3 tests): Synchronizer Token Pattern validation, rejecting mutations missing tokens and accepting valid tokens.
3. `UserServiceTest` (8 tests): User registration, BCrypt password verification, duplicate email prevention, legacy plaintext migration, and safe cascading deletion.
4. `AccountRecoveryServiceTest` (8 tests): Token generation, expiration TTL, single-use invalidation, and token preservation on delivery failures.
5. `JobControllerTest` (10 tests): Job posting, magic-byte resume verification, self-apply guards, duplicate submission blocks, recruiter portals, and IDOR resume downloads.
6. `ApplicationServiceTest` (4 tests): Application persistence and resume filename queries.
7. `EventControllerTest` & `EventServiceTest` (6 tests): Event creation, attendee rosters, and duplicate RSVP prevention.
8. `MessageControllerTest` & `MessageServiceTest` (8 tests): Direct chat sending, unread counters, read receipts, and self-chat prevention.
9. `RateLimiterServiceTest` (3 tests): Sliding window login, registration, and messaging rate limits.
10. `BrevoEmailClientTest` (9 tests): Mocked REST service verifying HTTP 201 Created, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 429 Rate Limit, and 500 Server Errors.
11. `EmailServiceImplTest` (7 tests): Verifies local developer console fallback vs. secure production logging (zero secret leaks).

---

## 9. Operational Guide

### 9.1 How to Grant Administrator Privileges
Because AlumniBridge does not ship with insecure default passwords checked into Git, assign the administrator role through the Railway MySQL console:

1. Register an account through the web UI at `/register`.
2. Open your Railway Dashboard -> click your **MySQL** service -> open the **Query** or **Data** tab.
3. Execute:
   ```sql
   UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
   ```
4. Sign in at `/login`. The system will automatically direct you to `/admin/dashboard`.

### 9.2 How Zero-Downtime Deployments Work
When you push changes to GitHub (`git push origin master`):
1. The currently running container remains online and continues serving users.
2. Railway builds the new Docker image in the background.
3. Railway tests container health via `/actuator/health`.
4. Once verified healthy, Railway smoothly switches incoming traffic to the new container and terminates the old one.
5. If a build fails or tests fail, Railway aborts deployment and keeps the previous working container online.

### 9.3 Database & Storage Persistence
- **Database**: The MySQL service runs with an attached volume (`mysql-volume`). Restarts, code updates, or app redeployments **never erase database records**.
- **Uploaded Avatars & Resumes**: On Railway, attach a persistent Railway Volume mounted at `/app/uploads` to ensure user-uploaded avatar images and resumes persist permanently across redeployments.
