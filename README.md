<div align="center">

# 🎓 AlumniBridge

### Connecting Students, Alumni & Opportunities

<p>
A modern <b>Spring Boot</b> web application designed to bridge the gap between students and alumni by enabling professional networking, career opportunities, event management, and seamless communication.
</p>

<p>
🌐 <b>Live Demo:</b> <a href="https://alumni-bridge-production.up.railway.app/">https://alumni-bridge-production.up.railway.app/</a>
</p>

<p>

![Java](https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.13-6DB33F?style=for-the-badge&logo=springboot)
![Spring Security](https://img.shields.io/badge/Spring_Security-BCrypt_%26_CSRF-6DB33F?style=for-the-badge&logo=springsecurity)
![Spring MVC](https://img.shields.io/badge/Spring_MVC-Framework-success?style=for-the-badge)
![Hibernate](https://img.shields.io/badge/Hibernate-JPA-59666C?style=for-the-badge&logo=hibernate)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-Template-005F0F?style=for-the-badge&logo=thymeleaf)
![MySQL](https://img.shields.io/badge/MySQL-Database-4479A1?style=for-the-badge&logo=mysql)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?style=for-the-badge&logo=bootstrap)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-CI%2FCD-2088FF?style=for-the-badge&logo=githubactions)
![Git](https://img.shields.io/badge/Git-Version_Control-F05032?style=for-the-badge&logo=git)
![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=for-the-badge&logo=github)

</p>

---

### 👨‍💻 Developed By

## **Nagaratnakar Mandadi**

### Java Full Stack Developer

📧 **Email:** nagaratnakarmandadi@gmail.com

🔗 **GitHub:** https://github.com/nagaratnakarmandadi

</div>

---

# 📖 Project Overview

AlumniBridge is a full-stack web application developed to strengthen the relationship between alumni, students, and educational institutions through a centralized digital platform.

The application enables alumni and students to connect professionally, explore career opportunities, participate in events, communicate securely, and maintain professional profiles.

The system follows the Spring Boot MVC architecture with a layered design consisting of Controllers, Services, Repositories, and Entity classes, making the application modular, maintainable, and scalable.

---

# ✨ Key Features

## 🔐 Authentication & Account Recovery

- Secure User Registration (Student & Alumni roles)
- Secure Login with BCrypt Password Hashing
- Email Verification & Password Reset via Brevo HTTPS Transactional Email API
- In-Memory Rate Limiting (Login, Registration & Messaging)
- Session Management & CSRF Protection
- Role-Based Access Control (Admin, Alumni, Student)

---

## 👨‍🎓 Alumni Directory

- View Alumni Profiles
- Multi-Field Search (Keywords, Role, Company, Skills, Batch Year, Mentorship)
- Professional Networking
- Profile Details
- Alumni Information Management

---

## 💼 Job Portal

- Browse Jobs & Detailed Job Listings
- Apply for Jobs with Resume Upload (PDF, DOC, DOCX)
- Secure Resume Download Authorization
- Post Jobs & Manage Job Listings
- Application Tracking & Applicant Review

---

## 📅 Event Management

- Create Events
- Register for Events
- View Upcoming Events
- Event Administration & Attendee Management
- Event Registration Management

---

## 💬 Messaging Module

- Real-Time Async Chat (Fetch API Polling & Unread Indicators)
- Send & Receive Messages
- Inbox & Conversation Management
- Alumni & Student Communication

---

## 👤 User Profile

- Personal Information
- Education Details
- Company Information
- Skills & Mentorship Availability
- Experience
- Profile Picture Upload (with Extension & Size Validation)
- Update Profile

---

## 👨‍💼 Admin Dashboard

- Dashboard Analytics & Health Monitoring (Spring Boot Actuator)
- User Management (Block/Unblock & Delete)
- Job Management
- Event Management
- Application Management
- Complete Administrative Control

---

# 🛠️ Technology Stack

| Category | Technologies |
|----------|--------------|
| Programming Language | Java 21 (Eclipse Temurin) |
| Backend Framework | Spring Boot 3.5.13 |
| MVC & REST | Spring MVC, Spring `RestClient` |
| Security | Spring Security (BCrypt, CSRF, Session Fixation Protection) |
| ORM Framework | Spring Data JPA (Hibernate) |
| Validation & Monitoring | Jakarta Bean Validation, Spring Boot Actuator |
| Template Engine | Thymeleaf |
| Frontend | HTML5, CSS3, Bootstrap 5.3, Vanilla JavaScript (Fetch API) |
| Database | MySQL 8 (Production/Local), H2 (Testing) |
| Transactional Email | Brevo HTTPS Email API |
| Testing | JUnit 5, Spring Boot Test, Spring Security Test, MockMvc |
| Build & DevOps | Maven (Wrapper), Docker & Docker Compose, GitHub Actions CI/CD, GHCR, Railway |
| Version Control | Git & GitHub |

---

# 🏗️ System Architecture

```
                  Client Browser
                         │
                         ▼
                  Thymeleaf Views
                         │
                         ▼
                   Controllers
                         │
                         ▼
                     Services
                         │
                         ▼
                  JPA Repositories
                         │
                         ▼
                     MySQL Database
```

---

# 📂 Project Structure

```
AlumniBridge-project
├── .github/workflows/ci-cd.yml
├── Alumni-Bridge/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/yaswanth/Alumni_Bridge/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   │       ├── email/
│   │   │   │       ├── ratelimit/
│   │   │   │       └── storage/
│   │   │   └── resources/
│   │   │       ├── static/
│   │   │       ├── templates/
│   │   │       └── application.properties
│   │   └── test/
│   ├── docs/
│   ├── screenshots/
│   ├── Dockerfile
│   ├── compose.yaml
│   └── pom.xml
└── README.md
```

---

# 📦 Project Modules

✅ Home Page

✅ About Page

✅ Features Page

✅ Login

✅ Registration

✅ User Dashboard

✅ Admin Dashboard

✅ Alumni Directory

✅ Job Portal

✅ Event Management

✅ User Profile

✅ Messaging

✅ Job Applications

---
# 🎯 Project Workflow

```text
                    User
                      │
                      ▼
          Login / Registration
                      │
        ┌─────────────┴─────────────┐
        ▼                           ▼
   Admin Dashboard            User Dashboard
        │                           │
        │                           │
        ▼                           ▼
 Manage Users                 View Alumni
 Manage Jobs                  Browse Jobs
 Manage Events                Apply Jobs
 Dashboard                    Register Events
                              Send Messages
                              Update Profile
```

---

# 📂 Package Structure

## 📌 Controller Layer

The controller layer handles all incoming HTTP requests and coordinates between the view and business logic.

| Controller | Responsibility |
|------------|----------------|
| AdminController | Admin dashboard and management |
| AlumniController | Alumni directory |
| AuthController | Login, Registration, Authentication |
| DashboardController | Dashboard operations |
| EventController | Event management |
| JobController | Job portal |
| MessageController | Messaging |
| ProfileController | User profile |

---

## ⚙️ Service Layer

The service layer contains the business logic and integrations of the application:

- `UserService` — User registration, login, and BCrypt password verification
- `AccountRecoveryService` — Email verification and password reset token workflows
- `BrevoEmailClient` / `EmailServiceImpl` — Transactional email delivery via Brevo HTTPS API
- `RateLimiterService` — In-memory sliding-window rate limiting
- `LocalStorageServiceImpl` — Profile picture and resume file storage
- `JobService` / `ApplicationService` — Job listings and candidate applications
- `EventService` — Event creation and registration management
- `ProfileService` — User profile management
- `MessageService` — Peer-to-peer messaging and unread tracking

---

## 🗄 Repository Layer

Spring Data JPA repositories responsible for database operations:

- `UserRepository`
- `ProfileRepository`
- `JobRepository`
- `EventRepository`
- `ApplicationRepository`
- `EventRegistrationRepository`
- `MessageRepository`
- `EmailVerificationTokenRepository`
- `PasswordResetTokenRepository`

---

## 📦 Entity Layer

The project uses JPA entities mapped with MySQL tables:

| Entity | Description |
|---------|-------------|
| `User` | User authentication and role details |
| `Profile` | User profile, skills, and mentorship info |
| `Job` | Job postings |
| `Application` | Job applications and resume references |
| `Event` | Event information |
| `EventRegistration` | Event registrations |
| `Message` | Messaging between users |
| `EmailVerificationToken` | Expiring tokens for account verification |
| `PasswordResetToken` | Expiring tokens for password recovery |

---

# 🗄 Database Design

The application uses **MySQL** as the relational database.

Main tables include:

- `users`
- `profiles`
- `jobs`
- `applications`
- `events`
- `event_registrations`
- `messages`
- `email_verification_token`
- `password_reset_token`

Spring Data JPA (Hibernate) is used for ORM and database interaction.

---

# ⚙ Installation Guide

## Prerequisites

- Java 21
- Maven (or included Maven Wrapper `mvnw` / `mvnw.cmd`)
- MySQL 8+ (or Docker & Docker Compose)
- Git

---

## Clone Repository

```bash
git clone https://github.com/nagaratnakarmandadi/Alumni-Bridge.git
cd Alumni-Bridge/Alumni-Bridge
```

---

## Configure Database

Create a MySQL database:

```sql
CREATE DATABASE alumni_db;
```

Configure environment variables (or update `src/main/resources/application.properties`):

```properties
spring.datasource.url=${MYSQL_JDBC_URL:jdbc:mysql://localhost:3306/alumni_db}
spring.datasource.username=${MYSQLUSER:root}
spring.datasource.password=${MYSQLPASSWORD:root}
```

*(Optional)* Configure `BREVO_API_KEY`, `BREVO_SENDER_EMAIL`, and `BREVO_SENDER_NAME` in `.env` to send live verification and password-reset emails via Brevo.

---

## Run Application

### Option 1: Maven Wrapper

```bash
./mvnw spring-boot:run
```

### Option 2: Docker Compose

```bash
docker compose up --build
```

Open in browser:

```text
http://localhost:8127
```

---

# 🖥 Application Modules

## 🏠 Home Page

- Modern Landing Page
- Navigation Bar
- About Section
- Features
- Footer

---

## 🔐 Authentication

- Login
- Registration
- Secure Access
- Session Handling

---

## 👨‍🎓 Alumni Directory

- Browse Alumni
- Search Alumni
- View Details

---

## 💼 Job Portal

- Browse Jobs
- Post Jobs
- Apply
- Track Applications

---

## 📅 Events

- Create Events
- View Events
- Register
- Manage

---

## 💬 Messaging

- Inbox
- Send Messages
- Communication

---

## 👤 Profile

- Update Profile
- Education
- Experience
- Skills
- Company Details

---

## 👨‍💼 Admin Dashboard

- Dashboard
- Manage Users
- Manage Jobs
- Manage Events
- Monitor Applications

---

# 📸 Application Screenshots

Create a folder named

```
screenshots
```

and place your images like this.

```text
screenshots/
│
├── poster.png
├── home.png
├── features.png
├── login.png
├── register.png
├── admin-dashboard.png
├── user-dashboard.png
├── alumni-directory.png
├── jobs.png
├── events.png
├── profile.png
```

Display them in the README using:

# 🎨 Project Preview

## 📌 Promotional Poster

![Poster](Alumni-Bridge/screenshots/AlumniCoverPoster.png)

---


## 🏠 Home Page

![Home](Alumni-Bridge/screenshots/indexpage.png)

---

## 🔐 Login

![Login](Alumni-Bridge/screenshots/signin.png)

---

## 📝 Registration

![Register](Alumni-Bridge/screenshots/signup.png)

---

## 👨‍💼 Admin Dashboard

![Admin Dashboard](Alumni-Bridge/screenshots/admindashboard.png)

---

## 👨‍🎓 User Dashboard

![User Dashboard](Alumni-Bridge/screenshots/userdashboard.png)

---

## 🎓 Alumni Directory

![Alumni Directory](Alumni-Bridge/screenshots/alumnidirectorypage.png)

---

## 💼 Jobs

![Jobs](Alumni-Bridge/screenshots/jobspage.png)

---

## 📅 Events

![Events](Alumni-Bridge/screenshots/eventspage.png)

---

## 👤 Profile

![Profile](Alumni-Bridge/screenshots/profilepage.png)


---

# 🔒 Security Features

- **BCrypt Password Hashing** (`BCryptPasswordEncoder`)
- **CSRF Protection** (`CookieCsrfTokenRepository`)
- **Rate Limiting** (`RateLimiterService` for login, registration, and messaging)
- **Session Security** (`HttpOnly`, `SameSite=Lax`, configurable `Secure` cookie, and session fixation migration)
- **Role-Based Access Control** & active blocked-user checks (`AuthInterceptor`)
- **Expiring Token Workflows** for Email Verification and Password Reset
- **File Upload Validation** (extension whitelist and size limits for avatars and resumes)
- **Input Validation & Parameterized JPA Queries**

---

# 💡 Learning Outcomes

This project helped me strengthen my practical knowledge in:

- Spring Boot & Spring Security Development
- MVC & Layered Architecture
- Spring Data JPA & Hibernate ORM
- MySQL Database Design
- Thymeleaf Template Engine & Bootstrap UI
- Async JavaScript (`fetch`) Integration
- Automated Testing (JUnit 5, MockMvc, H2)
- Docker Containerization & GitHub Actions CI/CD
- Git & GitHub

---
# 🚀 Future Enhancements

Although AlumniBridge already provides a comprehensive platform for students and alumni, several enhancements can further improve the application.

### Planned Features

- ☁️ Cloud Object Storage (AWS S3 / Cloudflare R2) for Resumes & Avatars
- 📈 User Activity Reports & Advanced Admin Analytics Charts
- 🔔 Real-Time Push Notifications
- 💬 WebSocket-Based Instant Chat
- 📹 Alumni Mentorship Session Scheduling
- 🎓 Alumni Success Stories
- 📅 Calendar Integration

---

# 📊 Project Highlights

✅ Developed using **Java 21** and **Spring Boot 3.5.13**

✅ Implemented **Spring MVC Layered Architecture**

✅ Secured with **Spring Security (BCrypt, CSRF, Rate Limiting, Session Protection)**

✅ Utilized **Spring Data JPA (Hibernate)** with **MySQL**

✅ Integrated **Brevo HTTPS Email API** for verification and password recovery

✅ Supports **Resume & Avatar Uploads** with type/size validation

✅ Automated testing with **JUnit 5, Spring Security Test & H2**

✅ Containerized with **Multi-Stage Docker & Docker Compose**

✅ Automated **GitHub Actions CI/CD** pipeline (Build/Test → GHCR → Railway)

---

# 🎯 Why AlumniBridge?

AlumniBridge was developed to strengthen the connection between students, alumni, and educational institutions.

The platform enables users to:

- Connect with alumni
- Explore career opportunities
- Participate in alumni events
- Build professional relationships
- Share knowledge and experiences
- Improve career guidance through networking

This project demonstrates practical implementation of enterprise-level concepts including authentication, layered architecture, ORM, and responsive UI development.

---

# 🧠 Skills Demonstrated

### Backend

- Java
- Spring Boot
- Spring MVC
- Spring Data JPA
- Hibernate
- REST-ready Architecture

### Frontend

- HTML5
- CSS3
- Bootstrap
- Thymeleaf
- JavaScript

### Database

- MySQL
- Entity Relationships
- CRUD Operations

### Tools

- Eclipse IDE
- Maven
- Git
- GitHub

### Concepts

- Object-Oriented Programming
- MVC Architecture
- Layered Architecture
- Authentication & Authorization
- Session Management
- Repository Pattern
- Dependency Injection

---

# 🌟 Project Impact

This project helped me gain practical experience in developing a real-world full-stack web application using the Spring ecosystem.

Throughout the development process, I improved my understanding of:

- Enterprise application architecture
- Database design
- Spring Boot development
- Frontend integration
- Clean code practices
- Version control with Git
- Problem-solving and debugging

---

# 🤝 Contribution

Contributions, suggestions, and feedback are always welcome.

If you have ideas for improving AlumniBridge:

1. Fork this repository.
2. Create a new feature branch.
3. Commit your changes.
4. Push the branch.
5. Open a Pull Request.

---

# 👨‍💻 About the Developer

## Nagaratnakar Mandadi

**Java Full Stack Developer**

Passionate about building scalable, secure, and user-friendly web applications using modern Java technologies.

### Technical Interests

- Spring Boot
- Java Backend Development
- Full Stack Web Development
- REST APIs
- Database Design
- Software Architecture

---

# 📬 Contact

📧 **Email**

nagaratnakarmandadi@gmail.com

---

💻 **GitHub**

https://github.com/nagaratnakarmandadi

---

💼 **LinkedIn**

https://www.linkedin.com/in/nagaratnakar-mandadi/

---

# ⭐ Support

If you found this project useful, please consider giving it a **⭐ Star** on GitHub.

Your support motivates me to build and share more projects.

---

# 📄 License

This project is created for **learning, educational, and portfolio purposes**.

You are welcome to explore the codebase, learn from it, and adapt ideas for your own educational projects.

---

# 🙏 Acknowledgements

Special thanks to:

- Spring Boot Community
- Hibernate Documentation
- Bootstrap Team
- Thymeleaf Team
- MySQL Community
- Open Source Contributors

---

<div align="center">

## ⭐ Thank You for Visiting ⭐

### If you like this project, don't forget to ⭐ Star the repository.

**Happy Coding! 🚀**

Developed with ❤️ by **Nagaratnakar Mandadi**

</div>
