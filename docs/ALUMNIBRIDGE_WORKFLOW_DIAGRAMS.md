# AlumniBridge — End-to-End Workflow & Architecture Diagrams

This document contains comprehensive visual diagrams representing the architecture, request lifecycles, and cross-role business workflows of the **AlumniBridge** platform, verified directly against the production source code.

---

## 1. High-Level System Architecture

```mermaid
flowchart TD
    Client["Browser Client / Device (Desktop & Mobile)"] -->|HTTPS / Port 443| RailwayLB["Railway Edge Ingress & TLS Termination"]
    RailwayLB -->|HTTP / PORT:8127| Tomcat["Spring Boot Embedded Tomcat Container"]

    subgraph SecurityFilterChain["Security & Interception Layer"]
        Tomcat --> SpringSecurity["Spring Security Filter Chain (CSRF Cookie Repo, Session Fixation)"]
        SpringSecurity --> AuthInterceptor["AuthInterceptor (preHandle Session & RBAC Guard)"]
        AuthInterceptor --> RateLimiter["RateLimiterService (In-Memory IP & User Throttling)"]
    end

    subgraph ControllerLayer["Spring Web MVC Controllers"]
        RateLimiter --> AuthCtrl["AuthController (/login, /register, /reset-password)"]
        RateLimiter --> DashCtrl["DashboardController (/dashboard)"]
        RateLimiter --> AlumniCtrl["AlumniController (/alumni, /view-user/{id})"]
        RateLimiter --> JobCtrl["JobController (/jobs, /apply, /post-job, /resumes)"]
        RateLimiter --> EventCtrl["EventController (/events, /create-event, /register-event)"]
        RateLimiter --> MsgCtrl["MessageController (/messages, /chat, /api/messages)"]
        RateLimiter --> ProfileCtrl["ProfileController (/profile, /edit-profile)"]
        RateLimiter --> AdminCtrl["AdminController (/admin/**)"]
    end

    subgraph ServiceLayer["Business Logic & Domain Services"]
        AuthCtrl --> UserService["UserService"]
        AuthCtrl --> AccountRecoveryService["AccountRecoveryService"]
        JobCtrl --> JobService["JobService"]
        JobCtrl --> AppService["ApplicationService"]
        EventCtrl --> EventService["EventService"]
        MsgCtrl --> MessageService["MessageService"]
        ProfileCtrl --> ProfileService["ProfileService"]
        JobCtrl --> StorageService["StorageService (LocalStorageServiceImpl)"]
        ProfileCtrl --> StorageService
        AccountRecoveryService --> EmailService["EmailService (EmailServiceImpl)"]
    end

    subgraph ExternalAndStorage["External APIs & Persistent Storage"]
        EmailService --> BrevoClient["BrevoEmailClient (RestClient)"]
        BrevoClient -->|HTTPS POST: 443| BrevoAPI["Brevo Transactional API (api.brevo.com)"]
        StorageService --> LocalDisk["Persistent Disk Storage (/uploads/ & /uploads/resumes/)"]
    end

    subgraph DataLayer["Persistence & Database Layer"]
        UserService --> MySQL[(MySQL 8 Database on Railway Private Network)]
        JobService --> MySQL
        AppService --> MySQL
        EventService --> MySQL
        MessageService --> MySQL
        ProfileService --> MySQL
        AccountRecoveryService --> MySQL
    end
```

---

## 2. Request Security & Interception Lifecycle

```mermaid
flowchart TD
    Req["Incoming HTTP Request"] --> IsPublic{"Is Request Public Static or Auth Endpoint?"}
    
    IsPublic -- "Yes (/, /login, /register, /css/**, /js/**, /images/**, public avatar)" --> ProceedPublic["Proceed to Controller Execution"]
    IsPublic -- "No (Protected Resource)" --> CheckSession{"Is loggedUser present in HttpSession?"}

    CheckSession -- "No" --> CaptureTarget["Capture URI + Query Params & URL-encode"]
    CaptureTarget --> RedirectLogin["Redirect 302: /login?redirect={target}&reason=auth_required"]

    CheckSession -- "Yes" --> DBRevalidate["Query DB: userService.getUserById(user.getId())"]
    DBRevalidate --> IsBlocked{"Is user null or blocked == true?"}

    IsBlocked -- "Yes" --> Invalidate["session.invalidate()"]
    Invalidate --> RedirectBlocked["Redirect 302: /login?error=blocked"]

    IsBlocked -- "No" --> RefreshSession["Refresh session: loggedUser = dbUser"]
    RefreshSession --> CheckAdminPath{"Does path start with /admin?"}

    CheckAdminPath -- "Yes & role != 'ADMIN'" --> RedirectDash["Redirect 302: /dashboard"]
    CheckAdminPath -- "Yes & role == 'ADMIN'" --> ProceedAuth["Proceed to Controller Execution"]
    CheckAdminPath -- "No" --> ProceedAuth
```

---

## 3. Workflow 1: Student / Alumni Registration & Email Verification

```mermaid
sequenceDiagram
    autonumber
    actor User as User (Student / Alumni)
    participant AuthCtrl as AuthController
    participant RateLimiter as RateLimiterService
    participant UserSvc as UserService
    participant UserRepo as UserRepository
    participant RecoverySvc as AccountRecoveryService
    participant Brevo as BrevoEmailClient
    participant BrevoAPI as Brevo HTTPS API

    User->>AuthCtrl: GET /register
    AuthCtrl-->>User: Render register.html form

    User->>AuthCtrl: POST /register (name, email, password, role)
    AuthCtrl->>RateLimiter: isRegisterRateLimited(clientIp)
    alt Rate limit exceeded (> 10 per hour)
        RateLimiter-->>AuthCtrl: true
        AuthCtrl-->>User: Re-render register.html with rate limit error
    else Rate limit OK
        RateLimiter-->>AuthCtrl: false
        AuthCtrl->>UserSvc: registerUser(user)
        UserSvc->>UserRepo: existsByEmail(email)
        alt Email already registered
            UserRepo-->>UserSvc: true
            UserSvc-->>AuthCtrl: throws IllegalArgumentException("Email already exists")
            AuthCtrl-->>User: Re-render register.html with duplicate email error
        else Email is unique
            UserRepo-->>UserSvc: false
            UserSvc->>UserSvc: passwordEncoder.encode(rawPassword)
            UserSvc->>UserRepo: save(user) with emailVerified=true
            UserRepo-->>UserSvc: savedUser
            UserSvc-->>AuthCtrl: savedUser

            opt Asynchronous Verification Dispatch
                AuthCtrl->>RecoverySvc: initiateEmailVerification(savedUser, baseUrl)
                RecoverySvc->>Brevo: sendVerificationEmail(savedUser, tokenUrl)
                Brevo->>BrevoAPI: POST https://api.brevo.com/v3/smtp/email
                BrevoAPI-->>Brevo: 201 Created (messageId)
            end

            AuthCtrl-->>User: 302 Redirect: /login?registered=true
        end
    end

    opt Email Verification Click
        User->>AuthCtrl: GET /verify-email?token={token}
        AuthCtrl->>RecoverySvc: verifyEmail(token)
        RecoverySvc->>UserRepo: save(user) with emailVerified=true
        AuthCtrl-->>User: 302 Redirect: /login?verified=true
    end
```

---

## 4. Workflow 2: Login & Brute-Force Protection

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant AuthCtrl as AuthController
    participant RateLimiter as RateLimiterService
    participant UserSvc as UserService
    participant UserRepo as UserRepository
    participant Session as HttpSession

    User->>AuthCtrl: POST /login (email, password)
    AuthCtrl->>RateLimiter: isLoginRateLimited(clientIp, email)
    alt > 5 failed attempts in 15 mins
        RateLimiter-->>AuthCtrl: true
        AuthCtrl-->>User: 302 Redirect: /login?error=rate_limited
    else Within rate limit
        RateLimiter-->>AuthCtrl: false
        AuthCtrl->>UserSvc: findByEmail(email)
        UserSvc->>UserRepo: findByEmail(email)
        UserRepo-->>UserSvc: existingUser

        alt Account is blocked
            AuthCtrl-->>User: Render login.html with "Account deactivated"
        else Account active
            AuthCtrl->>UserSvc: loginUser(email, password)
            UserSvc->>UserSvc: passwordEncoder.matches(password, user.getPassword())
            alt Password Match
                UserSvc-->>AuthCtrl: authenticatedUser
                AuthCtrl->>RateLimiter: recordSuccessfulLogin(clientIp, email)
                AuthCtrl->>Session: setAttribute("loggedUser", authenticatedUser)
                alt Has safe redirect URL
                    AuthCtrl-->>User: 302 Redirect: {redirectUrl}
                else Role is ADMIN
                    AuthCtrl-->>User: 302 Redirect: /admin/dashboard
                else Role is STUDENT or ALUMNI
                    AuthCtrl-->>User: 302 Redirect: /dashboard
                end
            else Invalid Password
                UserSvc-->>AuthCtrl: null
                AuthCtrl-->>User: Render login.html with "Invalid credentials"
            end
        end
    end
```

---

## 5. Workflow 3: Student Discovers Alumni & Initiates Direct Chat

```mermaid
sequenceDiagram
    autonumber
    actor Student as Student
    participant AlumniCtrl as AlumniController
    participant UserSvc as UserService
    participant UserRepo as UserRepository
    participant MsgCtrl as MessageController
    participant MsgSvc as MessageService
    participant MsgRepo as MessageRepository

    Student->>AlumniCtrl: GET /alumni?keyword=Google&role=ALUMNI&mentorship=true
    AlumniCtrl->>UserSvc: searchUsers("Google", "ALUMNI", ..., currentUserId)
    UserSvc->>UserRepo: searchDirectory(...)
    Note over UserRepo: Runs SQL LEFT JOIN FETCH on profile,<br/>excluding ADMINs, blocked users, and self.
    UserRepo-->>UserSvc: List<User>
    UserSvc-->>AlumniCtrl: List<User>
    AlumniCtrl-->>Student: Render alumni-list.html with search results & filter chips

    Student->>AlumniCtrl: GET /view-user/15
    AlumniCtrl->>UserSvc: getUserById(15)
    UserSvc-->>AlumniCtrl: Alumnus User object
    AlumniCtrl-->>Student: Render view-user.html (bio, company, experience, skills, linkedin)

    Student->>MsgCtrl: GET /chat/15
    MsgCtrl->>MsgSvc: markAsSeen(currentStudent, alumnus)
    MsgCtrl->>MsgSvc: getConversation(currentStudent, alumnus)
    MsgSvc->>MsgRepo: findBySenderAndReceiver...OrderByTimestampAsc
    MsgRepo-->>MsgSvc: List<Message>
    MsgSvc-->>MsgCtrl: List<Message>
    MsgCtrl-->>Student: Render chat.html with message thread

    Student->>MsgCtrl: POST /api/messages/send (receiverId=15, content="Hello!")
    MsgCtrl->>MsgSvc: sendMessage(currentStudent, alumnus, "Hello!")
    MsgSvc->>MsgRepo: save(new Message)
    MsgRepo-->>MsgSvc: savedMessage
    MsgSvc-->>MsgCtrl: savedMessage
    MsgCtrl-->>Student: 200 OK JSON {id, content, timestamp, mine: true}
```

---

## 6. Workflow 4: Alumni Posts Job & Student Applies with Resume

```mermaid
sequenceDiagram
    autonumber
    actor Alumni as Alumnus / Recruiter
    actor Student as Student Applicant
    participant JobCtrl as JobController
    participant JobSvc as JobService
    participant Storage as StorageService
    participant AppSvc as ApplicationService
    participant AppRepo as ApplicationRepository

    Alumni->>JobCtrl: GET /post-job
    JobCtrl-->>Alumni: Render post-job.html (role check: ALUMNI or ADMIN)

    Alumni->>JobCtrl: POST /save-job (title, company, description, location, salary, deadline)
    JobCtrl->>JobSvc: saveJob(job)
    JobSvc-->>JobCtrl: savedJob
    JobCtrl-->>Alumni: 302 Redirect: /jobs

    Student->>JobCtrl: GET /jobs
    JobCtrl->>JobSvc: getAllJobs()
    JobCtrl->>AppSvc: getUserApplications(student)
    JobCtrl-->>Student: Render jobs.html with applied statuses preloaded

    Student->>JobCtrl: GET /jobs/{id}
    JobCtrl-->>Student: Render job-details.html (Apply modal enabled)

    Student->>JobCtrl: POST /apply/{id} (multipart: resumeFile)
    JobCtrl->>JobCtrl: Check self-apply: job.postedBy == student? (No)
    JobCtrl->>AppSvc: alreadyApplied(student, job)
    alt Already applied
        AppSvc-->>JobCtrl: true
        JobCtrl-->>Student: 302 Redirect: /my-applications
    else Not applied yet
        AppSvc-->>JobCtrl: false
        JobCtrl->>JobCtrl: Validate magic bytes (%PDF-, DOC, DOCX) & size <= 10MB
        JobCtrl->>Storage: storeResume(resumeFile, ext)
        Storage-->>JobCtrl: uuid-resume-filename.pdf
        JobCtrl->>AppSvc: apply(application)
        AppSvc->>AppRepo: save(application)
        AppRepo-->>AppSvc: savedApplication
        JobCtrl-->>Student: 302 Redirect: /my-applications
    end

    Alumni->>JobCtrl: GET /jobs/{id}/applications
    JobCtrl->>AppSvc: getApplicationsByJob(job)
    AppSvc-->>JobCtrl: List<Application>
    JobCtrl-->>Alumni: Render job-applicants.html

    Alumni->>JobCtrl: GET /uploads/resumes/{fileName}
    JobCtrl->>JobCtrl: Verify Authorization: Applicant, Recruiter, or Admin? (Authorized)
    JobCtrl->>Storage: resolveResumeFile(fileName)
    Storage-->>JobCtrl: Verified Canonical File
    JobCtrl-->>Alumni: 200 OK Resume File Stream (inline Content-Disposition)

    Alumni->>JobCtrl: POST /jobs/application/{id}/status (status=SHORTLISTED)
    JobCtrl->>AppSvc: updateStatus(id, "SHORTLISTED")
    JobCtrl-->>Alumni: 302 Redirect: /jobs/{id}/applications
```

---

## 7. Workflow 5: Real-Time Chat Polling Architecture

```mermaid
sequenceDiagram
    autonumber
    actor Alice as Alice (Sender)
    actor Bob as Bob (Receiver)
    participant BrowserA as Alice Browser
    participant BrowserB as Bob Browser
    participant MsgCtrl as MessageController
    participant MsgSvc as MessageService
    participant MsgRepo as MessageRepository

    BrowserB->>MsgCtrl: GET /api/messages/AliceId (Background Polling every 3.5s)
    MsgCtrl->>MsgSvc: getConversation(Bob, Alice)
    MsgSvc->>MsgRepo: findBySenderAndReceiver...
    MsgRepo-->>MsgSvc: [Message 1, Message 2]
    MsgCtrl-->>BrowserB: 200 OK JSON [Message 1, Message 2]

    Alice->>BrowserA: Types message & submits form
    BrowserA->>MsgCtrl: POST /api/messages/send (receiverId=Bob, content="Are you open to mentor?")
    MsgCtrl->>MsgSvc: sendMessage(Alice, Bob, content)
    MsgSvc->>MsgRepo: save(Message: seen=false)
    MsgRepo-->>MsgSvc: savedMessage (ID: 101)
    MsgCtrl-->>BrowserA: 200 OK JSON (Message 101, mine: true)
    BrowserA->>BrowserA: Append bubble-right to chatBox & scroll

    Note over BrowserB: 3.5 seconds timer fires
    BrowserB->>MsgCtrl: GET /api/messages/AliceId
    MsgCtrl->>MsgSvc: markAsSeen(Bob, Alice)
    MsgSvc->>MsgRepo: UPDATE messages SET seen=true WHERE receiver=Bob
    MsgCtrl->>MsgSvc: getConversation(Bob, Alice)
    MsgSvc-->>MsgCtrl: [Message 1, Message 2, Message 101]
    MsgCtrl-->>BrowserB: 200 OK JSON [Message 1, Message 2, Message 101]
    BrowserB->>BrowserB: renderedMessageIds.has(101) == false -> Append bubble-left
    BrowserB->>BrowserB: Scroll to bottom
```

---

## 8. Workflow 6: Self-Service Password Recovery

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant AuthCtrl as AuthController
    participant RecoverySvc as AccountRecoveryService
    participant UserRepo as UserRepository
    participant TokenRepo as PasswordResetTokenRepository
    participant EmailSvc as EmailService
    participant Brevo as BrevoEmailClient
    participant BrevoAPI as Brevo API

    User->>AuthCtrl: GET /forgot-password
    AuthCtrl-->>User: Render forgot-password.html

    User->>AuthCtrl: POST /forgot-password (email="student@example.com")
    AuthCtrl->>RecoverySvc: initiatePasswordReset("student@example.com", baseUrl)
    RecoverySvc->>UserRepo: findByEmail("student@example.com")

    alt User not found
        UserRepo-->>RecoverySvc: null
        Note over RecoverySvc: Silent return (Prevents account enumeration)
        AuthCtrl-->>User: 302 Redirect: /login?forgot_sent=true
    else User exists
        UserRepo-->>RecoverySvc: User
        RecoverySvc->>RecoverySvc: Generate UUID token string
        RecoverySvc->>EmailSvc: sendPasswordResetEmail(user, token, baseUrl)
        EmailSvc->>Brevo: sendPasswordResetEmail(user, resetUrl)
        Brevo->>BrevoAPI: POST https://api.brevo.com/v3/smtp/email
        alt Brevo API Delivery Succeeds (201)
            BrevoAPI-->>Brevo: 201 Created
            Brevo-->>EmailSvc: Success
            RecoverySvc->>TokenRepo: deleteByUser(user)
            RecoverySvc->>TokenRepo: save(new PasswordResetToken: expiry=now + 15m, used=false)
        else Brevo API Delivery Fails (401 / 429 / 500)
            BrevoAPI-->>Brevo: Error
            Brevo-->>RecoverySvc: throws EmailDeliveryException
            Note over RecoverySvc: Catch exception, log error.<br/>Existing tokens NOT deleted! Unsent token NOT saved!
        end
        AuthCtrl-->>User: 302 Redirect: /login?forgot_sent=true
    end

    User->>AuthCtrl: GET /reset-password?token={validToken}
    AuthCtrl->>RecoverySvc: validateResetToken(token)
    RecoverySvc->>TokenRepo: findByToken(token)
    alt Token expired, used, or invalid
        RecoverySvc-->>AuthCtrl: null
        AuthCtrl-->>User: 302 Redirect: /login?invalid_token=true
    else Token valid
        RecoverySvc-->>AuthCtrl: validTokenObject
        AuthCtrl-->>User: Render reset-password.html
    end

    User->>AuthCtrl: POST /reset-password (token, newPassword, confirmPassword)
    AuthCtrl->>RecoverySvc: resetPassword(token, newPassword)
    RecoverySvc->>UserSvc: passwordEncoder.encode(newPassword)
    RecoverySvc->>UserRepo: save(user with updated password)
    RecoverySvc->>TokenRepo: save(token: used=true)
    RecoverySvc-->>AuthCtrl: true
    AuthCtrl-->>User: 302 Redirect: /login?reset_success=true
```

---

## 9. Workflow 7: Admin Moderation & Cascading Deletion

```mermaid
flowchart TD
    Admin["Administrator (Role: ADMIN)"] --> AdminPanel["Admin Console (/admin/users)"]

    subgraph ToggleBlockAction["Action: Toggle User Block Status"]
        AdminPanel --> ClickBlock["POST /admin/toggle-block/{id}"]
        ClickBlock --> IsSelfBlock{"Is user ID == current admin ID?"}
        IsSelfBlock -- "Yes" --> DenySelfBlock["Redirect: /admin/users?error=self_action"]
        IsSelfBlock -- "No" --> ExecBlock["user.setBlocked(!blocked); userRepo.save(user)"]
        ExecBlock --> InterceptorEnforce["AuthInterceptor evicts blocked user session on next request"]
    end

    subgraph DeleteUserAction["Action: Safe Cascading Deletion"]
        AdminPanel --> ClickDelete["POST /admin/delete-user/{id}"]
        ClickDelete --> IsSelfDelete{"Is user ID == current admin ID?"}
        IsSelfDelete -- "Yes" --> DenySelfDelete["Redirect: /admin/users?error=self_action"]
        IsSelfDelete -- "No" --> StartCascade["UserService.deleteUser(id) in @Transactional"]
        StartCascade --> Step1["msgRepo.deleteBySenderOrReceiver(user, user)"]
        Step1 --> Step2["regRepo.deleteByUser(user)"]
        Step2 --> Step3["appRepo.deleteByUser(user)"]
        Step3 --> Step4["For each job posted by user: appRepo.deleteByJob(job) & jobRepo.delete(job)"]
        Step4 --> Step5["For each event created by user: regRepo.deleteByEvent(event) & eventRepo.delete(event)"]
        Step5 --> Step6["userRepo.delete(user) (Cascades orphanRemoval to Profile)"]
        Step6 --> FinishDelete["Redirect: /admin/users (Database remains clean and consistent)"]
    end
```

---

## 10. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o| PROFILE : "has profile (1:1)"
    USERS ||--o{ JOB : "posts jobs (1:N)"
    USERS ||--o{ APPLICATION : "submits applications (1:N)"
    USERS ||--o{ EVENT : "organizes events (1:N)"
    USERS ||--o{ EVENT_REGISTRATION : "registers for events (1:N)"
    USERS ||--o{ MESSAGE : "sends messages (1:N)"
    USERS ||--o{ MESSAGE : "receives messages (1:N)"
    USERS ||--o{ PASSWORD_RESET_TOKEN : "owns tokens (1:N)"
    USERS ||--o{ EMAIL_VERIFICATION_TOKEN : "owns tokens (1:N)"

    JOB ||--o{ APPLICATION : "receives applications (1:N)"
    EVENT ||--o{ EVENT_REGISTRATION : "has attendees (1:N)"

    USERS {
        bigint id PK
        varchar name "nullable: false"
        varchar email "unique, nullable: false"
        varchar password "BCrypt hash"
        varchar role "STUDENT, ALUMNI, ADMIN"
        varchar profile_image "Filename on disk"
        boolean blocked "default: false"
        boolean email_verified "default: true"
    }

    PROFILE {
        bigint id PK
        bigint user_id FK "unique"
        varchar skills
        varchar company
        varchar experience
        text bio
        varchar degree
        varchar branch
        varchar graduation_year
        varchar phone
        varchar linkedin_url
        varchar github_url
        boolean open_for_mentorship "default: false"
    }

    JOB {
        bigint id PK
        varchar title "nullable: false"
        varchar company "nullable: false"
        text description
        varchar location
        varchar salary
        varchar job_type
        varchar experience_required
        varchar deadline
        varchar status "default: ACTIVE"
        bigint posted_by FK
    }

    APPLICATION {
        bigint id PK
        bigint job_id FK "unique constraint (user_id, job_id)"
        bigint user_id FK "unique constraint (user_id, job_id)"
        varchar status "APPLIED, IN_REVIEW, SHORTLISTED, ACCEPTED, REJECTED"
        varchar applied_date
        varchar resume_url
        varchar resume "Stored filename"
        varchar cover_note
    }

    EVENT {
        bigint id PK
        varchar title "nullable: false"
        text description
        varchar location
        date date
        varchar time
        varchar event_mode
        varchar meeting_link
        bigint created_by_id FK
    }

    EVENT_REGISTRATION {
        bigint id PK
        bigint user_id FK "unique constraint (user_id, event_id)"
        bigint event_id FK "unique constraint (user_id, event_id)"
        varchar registration_date
    }

    MESSAGE {
        bigint id PK
        bigint sender_id FK
        bigint receiver_id FK
        text content "nullable: false"
        datetime timestamp
        boolean seen "default: false"
    }

    PASSWORD_RESET_TOKEN {
        bigint id PK
        varchar token "unique, nullable: false"
        bigint user_id FK
        datetime expiry_date
        boolean used "default: false"
    }

    EMAIL_VERIFICATION_TOKEN {
        bigint id PK
        varchar token "unique, nullable: false"
        bigint user_id FK
        datetime expiry_date
        boolean used "default: false"
    }
```
