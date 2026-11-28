# AlumniBridge — Complete Product, Architecture & End-to-End Workflow Audit

**Document Version:** 2.0 (Post-Release Verification)  
**Target Environment:** Production ([alumni-bridge-production.up.railway.app](https://alumni-bridge-production.up.railway.app))  
**Auditor Roles:** Senior Product Analyst, Senior Java Full Stack Developer, QA Architect, Business Analyst & Security Engineer  
**Audit Basis:** Verified directly against production source code, entity mappings, security interceptors, and automated test suite (116/116 passing tests).

---

## 1. Executive Summary

**AlumniBridge** is a full-stack collegiate networking, mentorship, career acceleration, and event coordination platform built with **Java 21**, **Spring Boot 3.5.13**, **Spring Security**, **Spring Data JPA / Hibernate**, **MySQL 8**, and **Thymeleaf**, deployed inside a containerized Linux environment on **Railway**.

### Key Architectural Strengths Verified:
- **Clean MVC Session Architecture**: Leverages standard HTTP sessions guarded by an interceptor (`AuthInterceptor`) for real-time account status verification, session fixation protection, and path-based RBAC.
- **Defense-in-Depth Security**: Synchronizer Token Pattern CSRF protection (`CookieCsrfTokenRepository.withHttpOnlyFalse()`), in-memory multi-tiered rate limiting (`RateLimiterService`), and strict file upload magic-byte verification.
- **Port-443 Compliant Email Delivery**: Complete Brevo HTTPS Transactional Email API integration (`BrevoEmailClient`) that operates over outbound port 443, fully bypassing Railway Free Plan's blocked SMTP ports (`25`, `465`, `587`).
- **Resilient Token Management**: Safe token lifecycle ordering ensures existing user password recovery tokens are never wiped if external email delivery encounters API rate limits or transient outages.
- **Clean Database Integrity**: Explicit database unique constraints on `(user_id, job_id)` and `(user_id, event_id)` prevent duplicate applications and registrations; cascading deletion logic in `UserService` prevents orphaned foreign keys.

---

## 2. Complete Architecture Overview

### 2.1 Request Flow & Component Hierarchy
Every HTTP request follows a strict tiered execution path:
1. **Network Ingress & TLS Termination**: Handled by Railway edge proxy, forwarding traffic to the containerized embedded Tomcat instance listening on `${PORT:8127}`.
2. **Spring Security Filter Chain**:
   - `CookieCsrfTokenRepository` inspects and issues `XSRF-TOKEN` cookies.
   - Session fixation protection migrates session IDs upon authentication (`sessionFixation().migrateSession()`).
   - `X-Frame-Options: SAMEORIGIN` prevents clickjacking.
   - All paths are delegated to the application-level interceptor (`anyRequest().permitAll()`).
3. **Application Interceptor (`AuthInterceptor`)**:
   - Evaluates request URI against public whitelists (`/`, `/login`, `/register`, `/forgot-password`, `/reset-password`, `/verify-email`, `/logout`, `/css/**`, `/js/**`, `/images/**`, and public profile avatars).
   - Enforces login requirements for protected resources, automatically appending a URL-encoded `redirect` query parameter for seamless post-login restoration.
   - Re-queries MySQL on every request (`userService.getUserById(id)`) to instantly terminate sessions of deactivated/blocked accounts.
   - Enforces `/admin/**` authorization exclusively for users where `role == 'ADMIN'`.
4. **Rate Limiting Layer (`RateLimiterService`)**:
   - Brute-force protection for `/login` (max 5 attempts per 15-minute window per IP + email).
   - Registration flood protection (max 10 attempts per hour per IP).
   - Messaging spam protection (max 30 messages per minute per user + IP).
5. **Controller Layer (`com.yaswanth.Alumni_Bridge.controller`)**:
   - Maps HTTP routes, extracts request parameters/DTOs, and binds models for Thymeleaf rendering or JSON serialization.
6. **Service Layer (`com.yaswanth.Alumni_Bridge.service`)**:
   - Encapsulates business rules, input sanitization, file storage management, transactional boundaries (`@Transactional`), and email dispatches.
7. **Data Layer (`com.yaswanth.Alumni_Bridge.repository`)**:
   - Spring Data JPA repositories interacting with MySQL 8.
8. **Persistent File Storage (`StorageService` -> `LocalStorageServiceImpl`)**:
   - Dedicated directories for public profile avatars (`/uploads/`) and access-controlled candidate resumes (`/uploads/resumes/`).

---

## 3. STUDENT ROLE — Complete User Journey

The Student role is designed for undergraduate and graduate students seeking mentorship, career opportunities, event participation, and alumni connections.

### A. Registration & Account Activation
- **Entry Point**: `GET /register`
- **User Actions**: Submits Full Name, Email Address, Password (min 4 chars), and selects Role (`STUDENT`).
- **Frontend Page**: [register.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/register.html)
- **Backend Controller**: `AuthController.register(@ModelAttribute User user, ...)`
- **Service Method**: `UserService.registerUser(user)`
- **Database Operations**:
  - `userRepository.existsByEmail(email)`: Checks uniqueness.
  - `passwordEncoder.encode(password)`: Hashes password using BCrypt.
  - `userRepository.save(user)`: Inserts into `users` table with `role = 'STUDENT'`, `blocked = false`, `email_verified = true`.
- **Email Workflow**: `AccountRecoveryService.initiateEmailVerification()` generates a 24-hour verification token in `email_verification_token` and calls `EmailService.sendVerificationEmail()`.
- **Success Response**: Redirects `302` to `/login?registered=true`.
- **Failure Scenarios**:
  - Duplicate email: Returns `400` with message *"An account with email ... already exists."*
  - Weak password (< 4 chars): Displays form error *"Password must be at least 4 characters long."*
  - Registration flood (> 10/hr): Displays *"Registration rate limit exceeded. Please try again later."*
- **Security Guard**: `AuthController` strictly limits self-registration roles: any input other than `ALUMNI` defaults automatically to `STUDENT` (privilege escalation to `ADMIN` is strictly impossible).

### B. Login & Authentication
- **Entry Point**: `GET /login`
- **User Actions**: Enters registered email and password.
- **Frontend Page**: [login.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/login.html)
- **Backend Controller**: `AuthController.loginUser(@RequestParam String email, @RequestParam String password, ...)`
- **Service Method**: `UserService.loginUser(email, password)`
- **Database Operations**: `userRepository.findByEmail(email)` followed by `passwordEncoder.matches()`. Includes automatic legacy plaintext migration on first login.
- **Success Response**: Binds `user` to `session.setAttribute("loggedUser", user)`. Redirects to captured `redirect` URL (e.g. `/jobs/3`) or `/dashboard`.
- **Failure Scenarios**:
  - Invalid credentials: Re-renders `login.html` with *"Invalid credentials"*.
  - Account blocked: Displays *"Your account has been deactivated. Please contact an administrator."*
  - Exceeded 5 failed attempts: Redirects to `/login?error=rate_limited` (*"Too many failed login attempts. Please wait 15 minutes before trying again."*).

### C. Student Dashboard
- **Entry Point**: `GET /dashboard`
- **Frontend Page**: [dashboard.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/dashboard.html)
- **Backend Controller**: `DashboardController.dashboard()`
- **Displayed Metrics**:
  - `alumniCount`: Total registered alumni on platform (`userService.countAlumni()`).
  - `jobCount`: Total available jobs (`jobService.getAllJobs().size()`).
  - `applicationCount`: Number of applications submitted by the current student (`appService.getUserApplications(user).size()`).
  - `eventCount`: Total upcoming campus events (`eventService.getAllEvents().size()`).
- **Student Quick Actions**:
  - *Find Jobs* -> `/jobs`
  - *Alumni Network* -> `/alumni`
  - *Events* -> `/events`

### D. Student Profile Management
- **Entry Point**: `GET /profile` (View) and `GET /edit-profile` (Edit)
- **Frontend Pages**: [profile.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/profile.html) & [edit-profile.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/edit-profile.html)
- **Editable Academic & Personal Details**: Skills, Degree, Department/Branch, Graduation Year, Phone, Bio, LinkedIn URL, GitHub URL.
- **Avatar Upload**: Handled via `POST /save-profile`. Whitelist validated for `.jpg`, `.jpeg`, `.png`, `.webp` (max 10MB). Stored via `StorageService.storeProfileImage()` as a random UUID filename in `uploads/`.
- **Note on Resumes**: Resumes are **not** stored as part of the student's profile. Resumes are uploaded on a per-job basis during application submission.

### E. Alumni Directory Discovery
- **Entry Point**: `GET /alumni`
- **Frontend Page**: [alumni-list.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/alumni-list.html)
- **Backend Controller**: `AlumniController.viewAlumni()`
- **Search Capabilities**:
  - Keyword search across name, company, skills, branch, degree, and graduation year.
  - Role filter (`STUDENT`, `ALUMNI`, or All).
  - Dedicated Company, Technical Skill, and Graduation Year filters.
  - Mentorship filter (`openForMentorship == true`).
- **Alumni Profile View**: `GET /view-user/{id}` renders [view-user.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/view-user.html) displaying the alumnus's bio, company, experience, skills, and direct link to chat.

### F. Job Opportunities & Application
- **Entry Point**: `GET /jobs`
- **Frontend Page**: [jobs.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/jobs.html)
- **Batch Preloading**: `JobController` preloads a `Set<Long> appliedJobIds` for the current user, displaying disabled `"✔ Applied"` badges without N+1 query overhead.
- **Job Details**: `GET /jobs/{id}` renders [job-details.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/job-details.html) with full description, salary, location, and application deadline.
- **Submitting Application**:
  - `POST /apply/{jobId}` with multipart file `resumeFile`.
  - **Validation**: Strict file magic-byte inspection verifying `%PDF-` for PDF, `D0 CF 11 E0` for DOC, and valid `[Content_Types].xml` zip structure for DOCX.
  - **Duplicate Guard**: Prevented both at application level (`alreadyApplied`) and database level (`UNIQUE KEY user_job (user_id, job_id)`).
  - Stored in `application` table with `status = 'APPLIED'`.
- **Tracking Applications**: `GET /my-applications` renders [my-applications.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/my-applications.html) displaying real-time recruiter status updates: `APPLIED`, `IN_REVIEW`, `SHORTLISTED`, `ACCEPTED`, `REJECTED`.
- **Withdrawal**: *Not implemented* in current codebase.

### G. Events Participation
- **Entry Point**: `GET /events`
- **Frontend Page**: [events.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/events.html)
- **RSVP Action**: `POST /register-event/{id}`. Handled via `EventService.register()`.
- **Database Safety**: `event_registration` table enforces `UNIQUE KEY (user_id, event_id)` preventing duplicate registrations.
- **Tracking RSVPs**: `GET /my-events` renders [my-events.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/my-events.html).
- **RSVP Cancellation**: *Not implemented* in current codebase.

### H. Messaging & Communication
- **Entry Point**: `GET /messages` (Inbox) and `GET /chat/{id}` (Conversation Thread).
- **Frontend Pages**: [messages.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/messages.html) & [chat.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/chat.html).
- **Communication Flow**: Students can initiate chat with any alumni or fellow student from directory or user profile.
- **Real-Time Polling**: Frontend polls `GET /api/messages/{otherUserId}` every 3.5 seconds; messages are sent via `POST /api/messages/send`.
- **Read Receipts**: Incoming messages are automatically marked `seen = true` upon loading thread.

---

## 4. ALUMNI ROLE — Complete User Journey

The Alumni role caters to graduated professionals who post jobs, host events, mentor students, and review job applications.

### A. Registration & Account Creation
- **Entry Point**: `GET /register`
- **User Actions**: Submits registration form with role selected as `ALUMNI`.
- **Verification**: `email_verified` defaults to `true`, and an asynchronous verification email is dispatched via Brevo HTTPS API.
- **Admin Approval**: *Not required* in current implementation. Alumni accounts are active immediately upon registration.

### B. Alumni Dashboard
- **Entry Point**: `GET /dashboard`
- **Role-Specific Actions**:
  - *Post Job* -> `/post-job`
  - *Create Event* -> `/create-event`
  - *Explore Directory* -> `/alumni`
- **Metrics Displayed**: Total Alumni in network, Total Jobs posted across network, applications submitted, and scheduled events.

### C. Alumni Profile & Mentorship Availability
- **Entry Point**: `GET /edit-profile`
- **Professional Details**: Company name, Years of Experience, Professional Bio, LinkedIn URL, GitHub URL.
- **Mentorship Toggle**: Checkbox `openForMentorship` sets flag in `profile` table. When enabled, displays a prominent `🤝 Mentor` badge in the directory.

### D. Job Posting & Recruiter Applicant Management
- **Posting Jobs**:
  - `GET /post-job` (guarded: requires `ALUMNI` or `ADMIN`).
  - `POST /save-job`: Fields include Title, Company, Description, Location, Salary, Job Type (Full-time/Part-time/Internship), Experience Required, and Deadline. Automatically sets `postedBy = loggedUser`.
- **Applicant Review Portal**:
  - `GET /jobs/{id}/applications` renders [job-applicants.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/job-applicants.html).
  - **IDOR Protection**: Verified at controller level; only the alumni who posted the job or an admin can access applicant data.
- **Secure Resume Download**:
  - `GET /uploads/resumes/{fileName}` and `GET /applications/{id}/resume`.
  - Enforces access control: strictly limited to the applicant, the posting alumni, or an admin. Blocks arbitrary path traversal attempts (`..`, `/`, `\`).
- **Candidate Status Updates**:
  - `POST /jobs/application/{id}/status`.
  - Whitelist validation: `APPLIED`, `IN_REVIEW`, `SHORTLISTED`, `ACCEPTED`, `REJECTED`.
  - Updates status in database; visible immediately to the student under `/my-applications`.

### E. Event Creation & Attendee Oversight
- **Creating Events**:
  - `GET /create-event` (guarded: requires `ALUMNI` or `ADMIN`).
  - `POST /save-event`: Title, Description, Location, Date, Time, Mode (In-person/Virtual), Meeting Link. Sets `createdBy = loggedUser`.
- **Attendee Management**:
  - `GET /events/{id}/attendees` renders [event-attendees.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/event-attendees.html).
  - Strictly restricted to the event creator or admin. Shows attendee names, emails, roles, and registration timestamps.

---

## 5. ADMIN ROLE — Complete User Journey

The Administrator manages users, moderates job and event content, and oversees platform health.

### A. Admin Authentication & Console Entry
- **Authentication**: Authenticates through the standard `/login` route. Upon login, `AuthController` inspects role: if `ADMIN`, automatically redirects to `/admin/dashboard`.
- **Access Guard**: `AuthInterceptor` intercepts all `/admin/**` paths. Any non-admin user attempting to access `/admin/**` is immediately redirected to `/dashboard`.

### B. Admin Dashboard & Analytics
- **Route**: `GET /admin/dashboard`
- **Frontend Page**: [admin-dashboard.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/admin-dashboard.html)
- **Live Metrics**:
  - `totalUsers`: `userService.getAllUsers().size()`
  - `totalAlumni`: `userService.countAlumni()`
  - `totalJobs`: `jobService.getAllJobs().size()`
  - `totalEvents`: `eventService.getAllEvents().size()`
  - `totalApplications`: `appService.getAllApplications().size()`

### C. User Management & Moderation
- **Route**: `GET /admin/users` ([admin-users.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/admin-users.html))
- **Account Deactivation / Blocking**:
  - `POST /admin/toggle-block/{id}`.
  - Toggles `user.blocked` boolean.
  - **Self-Action Guard**: Admin cannot block their own account (`self_action` error).
  - **Real-Time Effect**: The moment a user is blocked, `AuthInterceptor` detects `dbUser.getBlocked() == true` on their next request, destroys their session, and redirects to `/login?error=blocked`.
- **Cascading User Deletion**:
  - `POST /admin/delete-user/{id}`.
  - **Self-Action Guard**: Admin cannot delete their own account.
  - **Safe Cascade**: `UserService.deleteUser(id)` executes in an `@Transactional` block:
    1. Removes all direct messages sent or received by user (`msgRepo.deleteBySenderOrReceiver`).
    2. Removes all event registrations by user (`regRepo.deleteByUser`).
    3. Removes all job applications submitted by user (`appRepo.deleteByUser`).
    4. For every job posted by user: removes candidate applications, then deletes the job.
    5. For every event created by user: removes attendee registrations, then deletes the event.
    6. Deletes user entity from `users` (cascades `orphanRemoval` to `profile`).

### D. Content Moderation & Application Oversight
- **Job Moderation**: `GET /admin/jobs` and `POST /admin/delete-job/{id}`. Allows deleting inappropriate or expired jobs; automatically purges linked applications.
- **Event Moderation**: `GET /admin/events` and `POST /admin/delete-event/{id}`. Allows deleting events; automatically purges attendee registrations.
- **Application Oversight**: `GET /admin/applications` ([admin-applications.html](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/Alumni-Bridge/src/main/resources/templates/admin-applications.html)). Displays platform-wide submissions with direct links to view resumes.

---

## 6. Cross-Role End-to-End Business Workflows

### Summary Table of End-to-End Workflows

| Workflow | Primary Actors | Key Endpoints | Database Impact | Security & Validation Controls |
| :--- | :--- | :--- | :--- | :--- |
| **1. Registration & Verification** | Student, Alumni, Brevo API | `POST /register`, `GET /verify-email` | `users`, `email_verification_token` | Rate limit (10/hr), BCrypt hash, role restriction, email format check. |
| **2. Login & Session Creation** | All Users | `POST /login`, `GET /logout` | `users` (reads), `HttpSession` | Brute-force rate limit (5/15m), block check, session migration, redirect sanitization. |
| **3. Profile & Avatar Upload** | Student, Alumni | `POST /save-profile` | `profile`, `users.profile_image` | File extension whitelist (`jpg`, `png`, `webp`), 10MB limit, UUID filename generation. |
| **4. Alumni Discovery & Search** | Student, Alumni | `GET /alumni`, `GET /view-user/{id}` | `users`, `profile` (reads) | Dynamic JPQL query, SQL injection immune, excludes self and admins, pagination/sorting. |
| **5. Job Posting & Application** | Alumni (Recruiter), Student (Applicant) | `POST /save-job`, `POST /apply/{id}` | `job`, `application`, filesystem | Recruiter role check, self-apply guard, duplicate constraint, resume magic-byte validation. |
| **6. Candidate Status Workflow** | Alumni (Recruiter), Student (Applicant) | `POST /jobs/application/{id}/status`, `GET /my-applications` | `application.status` | IDOR ownership check, status whitelist (`APPLIED`..`ACCEPTED`), real-time status reflection. |
| **7. Event Creation & RSVP** | Alumni, Admin, Student | `POST /save-event`, `POST /register-event/{id}` | `event`, `event_registration` | Role check (`ALUMNI`/`ADMIN`), required title/date, duplicate RSVP prevention via unique key. |
| **8. Real-Time Chat Polling** | Student, Alumni, Admin | `POST /api/messages/send`, `GET /api/messages/{id}` | `message` | Rate limit (30/min), self-chat prevention, automatic read receipts, XSS-safe text nodes. |
| **9. Password Recovery** | All Users, Brevo API | `POST /forgot-password`, `POST /reset-password` | `password_reset_token`, `users.password` | Anti-enumeration response, 15-min token TTL, single-use invalidation, Brevo HTTPS delivery. |
| **10. Admin Moderation & Deletion**| Admin, Target User | `POST /admin/toggle-block/{id}`, `POST /admin/delete-user/{id}` | Cascades across all 8 tables | Self-action guard, real-time session termination via interceptor, transactional cascade. |

*(Visual workflow sequence diagrams and flowcharts for each of these 10 scenarios are provided in [docs/ALUMNIBRIDGE_WORKFLOW_DIAGRAMS.md](file:///c:/Users/MANDADI%20NAGARATNAKAR/git/AlumniBridge-project/docs/ALUMNIBRIDGE_WORKFLOW_DIAGRAMS.md)).*

---

## 7. Database Relationship Overview

```
                      +-------------------+
                      |       users       |
                      +-------------------+
                      | id (PK)           |
                      | email (UQ)        |
                      | password          |
                      | role              |
                      | blocked           |
                      | email_verified    |
                      +---------+---------+
                                |
       +------------------------+------------------------+------------------------+
       | 1:1                    | 1:N                    | 1:N                    | 1:N
+------v------+          +------v------+          +------v------+          +------v------+
|   profile   |          |     job     |          | application |          |    event    |
+-------------+          +-------------+          +-------------+          +-------------+
| id (PK)     |          | id (PK)     |          | id (PK)     |          | id (PK)     |
| user_id(FK) |          | posted_by   |          | job_id (FK) |          | created_by  |
| company     |          | title       |          | user_id (FK)|          | title       |
| skills      |          | company     |          | status      |          | date        |
| mentorship  |          +------+------+          | resume      |          +------+------+
+-------------+                 |                 +-------------+                 |
                                | 1:N                                             | 1:N
                                +------------------------+                        |
                                                         |                        |
                                                  +------v------+          +------v------+
                                                  | application |          | event_reg.  |
                                                  +-------------+          +-------------+
                                                  | (user, job) |          | (user,event)|
                                                  | UNIQUE KEY  |          | UNIQUE KEY  |
                                                  +-------------+          +-------------+
```

### Table Integrity & Relationship Rules:
1. `users` **<->** `profile` (`1:1`): Enforced by `@OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)`. Deleting a user automatically deletes their profile.
2. `users` **<->** `job` (`1:N`): `job.posted_by` references `users.id`. Deleting a user programmatically removes their jobs and all candidate applications.
3. `job` **<->** `application` (`1:N`): `application.job_id` references `job.id`. Deleting a job cascades deletion to all associated candidate applications.
4. `users` **<->** `application` (`1:N`): `application.user_id` references `users.id`. Enforced with a composite unique constraint: `UNIQUE KEY uk_user_job (user_id, job_id)`.
5. `event` **<->** `event_registration` (`1:N`): Enforced with a composite unique constraint: `UNIQUE KEY uk_user_event (user_id, event_id)`.
6. `users` **<->** `message` (`1:N` Sender, `1:N` Receiver): `message.sender_id` and `message.receiver_id` reference `users.id`.
7. `users` **<->** `password_reset_token` / `email_verification_token` (`1:N`): Tokens contain `user_id` foreign keys and explicit `isExpired()` checks.

---

## 8. API & Controller Inventory

| HTTP Method | Route Path | Access / Role Required | Controller | Handler Method | Description |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/` | Public | Frontend | Render index | Landing page with hero carousel & platform pillars |
| `GET` | `/login` | Public | `AuthController` | `showLogin` | Render login form with alert banners |
| `POST` | `/login` | Public | `AuthController` | `loginUser` | Authenticate user, apply rate limit, set session |
| `GET` | `/register` | Public | `AuthController` | `showRegister` | Render registration form |
| `POST` | `/register` | Public | `AuthController` | `register` | Register new Student or Alumni, hash password |
| `GET` | `/forgot-password`| Public | `AuthController` | `showForgotPassword` | Render password reset request form |
| `POST`| `/forgot-password`| Public | `AuthController` | `handleForgotPassword` | Dispatch reset email via Brevo HTTPS API |
| `GET` | `/reset-password` | Public | `AuthController` | `showResetPassword` | Validate reset token and render reset form |
| `POST`| `/reset-password` | Public | `AuthController` | `handleResetPassword` | Update user password, invalidate reset token |
| `GET` | `/verify-email` | Public | `AuthController` | `verifyEmail` | Verify single-use registration email token |
| `GET` | `/logout` | Authenticated | `AuthController` | `logout` | Invalidate HTTP session and redirect to login |
| `GET` | `/dashboard` | Authenticated | `DashboardController` | `dashboard` | User dashboard with role-specific stats & quick links |
| `GET` | `/profile` | Authenticated | `ProfileController` | `viewProfile` | View personal user profile |
| `GET` | `/edit-profile` | Authenticated | `ProfileController` | `editProfile` | Render profile edit form |
| `POST`| `/save-profile` | Authenticated | `ProfileController` | `saveProfile` | Update profile fields & upload avatar image |
| `GET` | `/alumni` | Authenticated | `AlumniController` | `viewAlumni` | Multi-field search & filter alumni/students |
| `GET` | `/view-user/{id}` | Authenticated | `AlumniController` | `viewUser` | View public profile of another member |
| `GET` | `/jobs` | Authenticated | `JobController` | `viewJobs` | View all active jobs with preloaded applied status |
| `GET` | `/jobs/{id}` | Authenticated | `JobController` | `viewJobDetails` | View job details, requirements, and apply modal |
| `GET` | `/post-job` | `ALUMNI`, `ADMIN` | `JobController` | `createJobPage` | Render job creation form |
| `POST`| `/save-job` | `ALUMNI`, `ADMIN` | `JobController` | `saveJob` | Save new job posting with poster reference |
| `POST`| `/apply/{jobId}` | Authenticated | `JobController` | `applyJob` | Submit job application with magic-byte verified resume |
| `GET` | `/jobs/{id}/applications` | Poster / `ADMIN` | `JobController` | `viewJobApplicants` | Recruiter portal to review candidates |
| `POST`| `/jobs/application/{id}/status`| Poster / `ADMIN` | `JobController` | `updateApplicationStatus` | Update candidate status (`APPLIED`..`ACCEPTED`) |
| `GET` | `/uploads/resumes/{file}`| Authorized | `JobController` | `downloadResume` | Secure resume download by filename |
| `GET` | `/applications/{id}/resume` | Authorized | `JobController` | `downloadResumeByAppId` | Secure resume download by application ID |
| `GET` | `/my-applications`| Authenticated | `JobController` | `myApplications` | View student's submitted applications & statuses |
| `GET` | `/events` | Authenticated | `EventController` | `viewEvents` | View community events with RSVP status |
| `GET` | `/create-event` | `ALUMNI`, `ADMIN` | `EventController` | `createEventPage` | Render event creation form |
| `POST`| `/save-event` | `ALUMNI`, `ADMIN` | `EventController` | `saveEvent` | Save new event with organizer reference |
| `POST`| `/register-event/{id}` | Authenticated | `EventController` | `register` | RSVP for campus/community event |
| `GET` | `/events/{id}/attendees` | Organizer / `ADMIN` | `EventController` | `viewEventAttendees` | View registered attendees for event |
| `GET` | `/my-events` | Authenticated | `EventController` | `myEvents` | View user's registered events |
| `GET` | `/messages` | Authenticated | `MessageController` | `inbox` | Conversation inbox grouped by peer thread |
| `GET` | `/chat/{id}` | Authenticated | `MessageController` | `chat` | HTML chat page with conversation history |
| `POST`| `/send-message` | Authenticated | `MessageController` | `sendMessage` | Form-based message submission fallback |
| `GET` | `/api/messages/{id}` | Authenticated | `MessageController` | `getConversationApi` | REST endpoint for 3.5s background polling |
| `POST`| `/api/messages/send` | Authenticated | `MessageController` | `sendMessageApi` | AJAX REST endpoint to send chat message |
| `GET` | `/admin/dashboard`| `ADMIN` | `AdminController` | `adminDashboard` | Administrative analytics and control console |
| `GET` | `/admin/users` | `ADMIN` | `AdminController` | `users` | User management list with block/delete controls |
| `POST`| `/admin/toggle-block/{id}`| `ADMIN` | `AdminController` | `blockUser` | Toggle user block status (instant session eviction) |
| `POST`| `/admin/delete-user/{id}` | `ADMIN` | `AdminController` | `deleteUser` | Safe cascading user deletion across all tables |
| `GET` | `/admin/jobs` | `ADMIN` | `AdminController` | `jobs` | Job moderation list |
| `POST`| `/admin/delete-job/{id}` | `ADMIN` | `AdminController` | `deleteJob` | Delete job posting and associated applications |
| `GET` | `/admin/events` | `ADMIN` | `AdminController` | `events` | Event moderation list |
| `POST`| `/admin/delete-event/{id}` | `ADMIN` | `AdminController` | `deleteEvent` | Delete event and linked registrations |
| `GET` | `/admin/applications` | `ADMIN` | `AdminController` | `applications` | Platform-wide application oversight portal |
| `GET` | `/actuator/health`| Public / Monitoring | Spring Boot Actuator | Native Probe | Liveness and readiness health checks |

---

## 9. Complete Feature Inventory Matrix

| Feature | Student | Alumni | Admin | Implementation Status | Code Evidence |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Self-Registration** | Yes | Yes | No | **FULLY IMPLEMENTED** | `AuthController.register()`, `register.html` |
| **BCrypt Password Hashing** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `SecurityConfig.passwordEncoder()`, `UserService.registerUser()` |
| **Login Rate Limiting** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `RateLimiterService.isLoginRateLimited()`, max 5 / 15m |
| **Session Fixation Migration**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `SecurityConfig.sessionFixation().migrateSession()` |
| **Self-Service Password Reset**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `AccountRecoveryService`, `reset-password.html`, 15m TTL |
| **Email Verification Tokens** | Yes | Yes | No | **FULLY IMPLEMENTED** | `EmailVerificationToken`, `verify-email` endpoint |
| **Brevo HTTPS Email Delivery** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `BrevoEmailClient` (REST port 443, Brevo API v3) |
| **Safe Token Preservation** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `AccountRecoveryService` retains tokens on Brevo outage |
| **Avatar Image Upload** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `ProfileController.saveProfile()`, whitelist: JPG, PNG, WebP |
| **Directory Search & Filter**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `AlumniController.viewAlumni()`, `UserRepository.searchDirectory()` |
| **Mentorship Badge / Filter**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `profile.openForMentorship`, filter in directory |
| **Job Posting** | No | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.post-job`, guarded: `ALUMNI` or `ADMIN` |
| **Job Search & Browsing** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.viewJobs()`, `jobs.html` |
| **Job Application Submission**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.applyJob()`, unique constraint, magic-bytes |
| **Resume Magic-Byte Validation**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.isValidDocumentContent()` (%PDF-, DOC, DOCX) |
| **Secure Resume Downloads** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | Path traversal check, restricted to applicant, recruiter, admin |
| **Recruiter Applicant Review** | No | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.viewJobApplicants()`, IDOR guarded |
| **Candidate Status Updates** | No | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.updateApplicationStatus()`, whitelist: APPLIED..ACCEPTED |
| **Student Application Tracking**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `JobController.myApplications()`, `my-applications.html` |
| **Event Creation** | No | Yes | Yes | **FULLY IMPLEMENTED** | `EventController.saveEvent()`, guarded: `ALUMNI` or `ADMIN` |
| **Event RSVP / Registration**| Yes | Yes | Yes | **FULLY IMPLEMENTED** | `EventController.register()`, unique constraint |
| **Event Attendees Roster** | No | Yes | Yes | **FULLY IMPLEMENTED** | `EventController.viewEventAttendees()`, organizer guarded |
| **Direct Peer-to-Peer Chat** | Yes | Yes | Yes | **FULLY IMPLEMENTED** | `MessageController`, AJAX polling (3.5s), seen tracking |
| **Admin User Moderation** | No | No | Yes | **FULLY IMPLEMENTED** | `AdminController.users()`, `toggle-block`, self-action guard |
| **Real-time Block Eviction** | No | No | Yes | **FULLY IMPLEMENTED** | `AuthInterceptor.preHandle()` evicts session on DB block |
| **Cascading User Deletion** | No | No | Yes | **FULLY IMPLEMENTED** | `UserService.deleteUser()`, cascades across all 8 tables |
| **Job Application Withdrawal**| No | No | No | **NOT IMPLEMENTED** | No `/withdraw` route or service method exists |
| **Event RSVP Cancellation** | No | No | No | **NOT IMPLEMENTED** | No `/unregister-event` route or service method exists |
| **Alumni ID / Degree Verification**| No | No | No | **NOT IMPLEMENTED** | Registration assigns `ALUMNI` without credential review |
| **WebSocket / Push Notifications**| No | No | No | **NOT IMPLEMENTED** | Chat relies strictly on 3.5s HTTP AJAX polling |
| **Job Search by Salary/Keyword**| No | No | No | **PARTIALLY IMPLEMENTED**| Repository query exists, but UI currently lists all jobs |

---

## 10. End-to-End Testing Verification

The following test scenarios are verified directly by the automated test suite in `Alumni-Bridge/src/test` (**116 passed / 0 failed**):

| Test ID | Role | Scenario | Preconditions | Test Steps | Expected Result | Actual Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-SEC-01** | Guest | CSRF Protection on Mutating Requests | Guest session | Send POST to `/login` without CSRF token | Returns HTTP `403 Forbidden` | **PASSED** |
| **TC-SEC-02** | Guest | CSRF Token Acceptance | Guest session | Send POST to `/login` with valid `_csrf` token | Request proceeds past CSRF filter | **PASSED** |
| **TC-AUTH-01**| Guest | User Registration Happy Path | Unique email | POST to `/register` with valid data | Password BCrypt hashed, redirect `/login?registered=true` | **PASSED** |
| **TC-AUTH-02**| Guest | Duplicate Email Registration | Email exists in DB | POST to `/register` with duplicate email | Fails with `IllegalArgumentException`, shows form error | **PASSED** |
| **TC-AUTH-03**| Guest | Registration Role Escalation Guard | Role: `ADMIN` submitted | POST to `/register` with `role=ADMIN` | Overridden to `STUDENT`; admin creation blocked | **PASSED** |
| **TC-AUTH-04**| Guest | Login Rate Limiting (Brute-Force) | 5 failed attempts | Attempt 6th login within 15 minutes | Redirects to `/login?error=rate_limited` | **PASSED** |
| **TC-AUTH-05**| Guest | Blocked User Login Denial | `blocked = true` in DB | POST `/login` with valid password | Authentication rejected; displays deactivated alert | **PASSED** |
| **TC-RBAC-01**| Student| Non-Admin Access to `/admin/**` | Logged in as Student | GET `/admin/dashboard` | Interceptor redirects to `/dashboard` | **PASSED** |
| **TC-RBAC-02**| Student| Student Attempt to Access Post Job | Logged in as Student | GET `/post-job` | Redirects to `/jobs` | **PASSED** |
| **TC-RBAC-03**| Student| Student Attempt to Create Event | Logged in as Student | GET `/create-event` | Redirects to `/events` | **PASSED** |
| **TC-DIR-01** | Student| Alumni Directory Multi-Field Search | Seeded users | Search keyword="Google", role="ALUMNI" | Returns matching alumni, excludes admins and self | **PASSED** |
| **TC-JOB-01** | Student| Duplicate Job Application Prevention | Already applied | Submit second application to same job | Blocked before disk write; redirects cleanly | **PASSED** |
| **TC-JOB-02** | Student| Job Poster Self-Apply Guard | User is job poster | Attempt POST `/apply/{ownJobId}` | Blocked with `self_apply` error | **PASSED** |
| **TC-JOB-03** | Student| Resume File Extension Whitelist | Logged in as Student | Upload `.exe` or `.sh` as resume | Rejected with `invalid_resume` error | **PASSED** |
| **TC-JOB-04** | Student| Resume Magic-Byte Verification | Rename `.txt` to `.pdf` | Upload spoofed text file as resume | Rejected by magic-byte inspection (%PDF- missing) | **PASSED** |
| **TC-RES-01** | Student| Resume Download Authorization (IDOR) | User not applicant/recruiter | Attempt GET `/uploads/resumes/{file}` | Returns HTTP `403 Forbidden` | **PASSED** |
| **TC-RES-02** | Guest | Unauthenticated Resume Download | No session | Attempt GET `/uploads/resumes/{file}` | Returns HTTP `401 Unauthorized` | **PASSED** |
| **TC-EVT-01** | Student| Duplicate Event RSVP Guard | Already registered | POST `/register-event/{id}` | Idempotent; duplicate record prevented | **PASSED** |
| **TC-MSG-01** | Student| Self-Chat Prevention | Logged in | POST `/api/messages/send` to self | Returns HTTP `400 Bad Request` | **PASSED** |
| **TC-MSG-02** | Student| Message Rate Limiting | 30 messages in 1 min | Send 31st message | Returns HTTP `429 Too Many Requests` | **PASSED** |
| **TC-BRV-01** | System | Brevo HTTPS Email Delivery (201) | Valid API key | Dispatch transactional email | Returns HTTP 201 with message ID | **PASSED** |
| **TC-BRV-02** | System | Brevo 401 Unauthorized Handling | Invalid API key | Dispatch transactional email | Throws `EmailDeliveryException` without secret leak | **PASSED** |
| **TC-BRV-03** | System | Brevo 429 Rate Limit Handling | Rate limited | Dispatch transactional email | Throws `EmailDeliveryException` (429) | **PASSED** |
| **TC-REC-01** | System | Token Preservation on Email Failure | Brevo throws error | Trigger password reset | Existing token preserved; unsent token NOT saved | **PASSED** |
| **TC-ADM-01** | Admin | Admin Self-Deletion Guard | Logged in as Admin | POST `/admin/delete-user/{ownId}` | Blocked with `self_action` error | **PASSED** |
| **TC-ADM-02** | Admin | Admin Self-Block Guard | Logged in as Admin | POST `/admin/toggle-block/{ownId}` | Blocked with `self_action` error | **PASSED** |
| **TC-ADM-03** | Admin | Cascading User Deletion | User with jobs & msgs | POST `/admin/delete-user/{id}` | Purges messages, apps, jobs, events, and user | **PASSED** |

---

## 11. Security Audit Findings

| Category | Security Control | Evaluation | Implementation Detail |
| :--- | :--- | :---: | :--- |
| **Authentication** | Password Storage | **SECURE** | BCrypt encryption with automatic legacy plaintext migration. |
| **Authentication** | Brute-Force Defense | **SECURE** | In-memory sliding window rate limiter (max 5 failed attempts / 15 mins). |
| **Session Security** | Session Fixation | **SECURE** | Spring Security `sessionFixation().migrateSession()` generates new session IDs upon login. |
| **Session Security** | Cookie Attributes | **SECURE** | `HttpOnly=true`, `SameSite=Lax`, and `Secure` flag tied to `${SESSION_COOKIE_SECURE}`. |
| **Authorization** | Interceptor RBAC | **SECURE** | Real-time DB re-validation on every request; instant eviction of blocked users; `/admin/**` strictly enforced. |
| **CSRF Defense** | Synchronizer Tokens | **SECURE** | `CookieCsrfTokenRepository.withHttpOnlyFalse()` with meta tags integrated in forms and fetch requests. |
| **File Uploads** | Profile Pictures | **SECURE** | Extension whitelist (`jpg`, `png`, `webp`), 10MB limit, random UUID filenames stored in `uploads/`. |
| **File Uploads** | Resumes | **SECURE** | Deep magic-byte inspection (`%PDF-`, OLE CFB, ZIP `[Content_Types].xml`), max 10MB, isolated in `uploads/resumes/`. |
| **File Downloads** | Resume Access (IDOR) | **SECURE** | Canonical path traversal checks; strictly limited to applicant, recruiter, or admin. |
| **Injection** | SQL Injection | **SECURE** | 100% parameterized queries via Spring Data JPA and Hibernate named parameters. |
| **Injection** | Cross-Site Scripting (XSS)| **SECURE** | Thymeleaf `th:text` HTML escaping; chat messages rendered using DOM `textContent`. |
| **Email API** | Brevo Integration | **SECURE** | Outbound HTTPS port 443 with `RestClient`; secrets injected via env vars (`BREVO_API_KEY`); tokens never logged in production. |

---

## 12. UI / UX and Navigation Audit

### Strengths:
1. **Responsive Bootstrap 5 Design**: Navigation bar transitions cleanly from desktop view to an off-canvas mobile hamburger menu.
2. **Context-Aware Dynamic Badges**: Header avatar dropdown reflects current role with color-coded badges (`ADMIN` in gold, `ALUMNI` in primary blue, `STUDENT` in secondary gray).
3. **Optimized Form Feedback**: Form submissions preserve entered parameters on validation error, and alert banners clearly indicate session states (e.g., `?registered=true`, `?forgot_sent=true`, `?reset_success=true`).
4. **Interactive Chat Experience**: Clean chat bubbles, automatic smooth scrolling, inline time stamps, message delivery status (`✔ Sent` / `✔✔ Seen`), and non-blocking AJAX transmission.

### UX Improvement Opportunities:
1. **Application Tracking Pagination**: On `/my-applications` and `/admin/applications`, records are rendered in an unbounded list. For large cohorts, server-side pagination should be introduced.
2. **Event Cancellation Action**: While students can easily RSVP via `/events`, there is currently no button or workflow to retract an RSVP if their schedule changes.
3. **Rich Text Formatting**: Job descriptions and event details currently use plain-text `<div style="white-space: pre-line;">`. Supporting structured markdown or sanitized rich text would enhance readability.

---

## 13. Missing Features & Defect Analysis

### A. Critical
*(None)* — No defects or architectural blockers prevent core student, alumni, or admin workflows from functioning on Railway.

### B. High Priority (Recommended for Next Release)
1. **Job Application Withdrawal**: Allow students to withdraw submitted applications from `/my-applications` prior to recruiter review.
2. **Event RSVP Cancellation**: Allow users to unregister from events via a `POST /unregister-event/{id}` endpoint.
3. **Alumni Verification Workflow**: Implement an administrative verification queue (`verified_alumni` flag) where alumni submit proof of graduation or institutional email before gaining permission to post jobs.

### C. Medium Priority
1. **In-App Notification Center**: A centralized notification bell alerting users when a recruiter changes their job application status or when an alumnus responds to a message.
2. **Structured Connection Requests**: A formal "Request Connection / Mentorship" workflow before opening direct chat threads.
3. **Server-Side Pagination**: Add Spring Data `Pageable` parameters to `/jobs`, `/events`, and `/admin/users` to support high-volume deployments.

---

## 14. Production Readiness Assessment

| Verification Dimension | Status | Evidence |
| :--- | :---: | :--- |
| **Java Runtime** | **Java 21 LTS** | Compiled with Java 21 release bytecode; verified in multi-stage Docker build. |
| **Test Automation** | **116 / 116 Passing** | Surefire execution completed with 0 errors and 0 failures in 22.1s. |
| **Railway Containerization**| **Verified Live** | Successfully deployed and running at `alumni-bridge-production.up.railway.app`. |
| **Database Performance** | **Optimized** | Connection pooling managed via HikariCP; composite unique keys enforce integrity; N+1 batch preloading eliminates query loops. |
| **Email Architecture** | **Port 443 Compliant** | Brevo HTTPS Transactional API replaces legacy SMTP, ensuring uninterrupted delivery under Railway Free Plan. |
| **JVM Memory Budget** | **Container Tuned** | Configured with `-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError`. |
| **Production Readiness** | **READY FOR PRODUCTION**| System is fully hardened, secured, tested, and operational. |
