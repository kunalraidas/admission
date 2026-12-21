# Admission Portal API

A Spring Boot REST backend for a college admission workflow: prospective students register as leads, submit an application with documents, get automatic follow-up emails, and are admitted or rejected by an admin. Admitted students are promoted to the `STUDENT` role and unlock an ERP dashboard.

[![CI](https://github.com/kunalraidas/admission/actions/workflows/ci.yml/badge.svg)](https://github.com/kunalraidas/admission/actions/workflows/ci.yml) ![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0-brightgreen) ![SQL Server](https://img.shields.io/badge/DB-SQL%20Server-blue) ![License](https://img.shields.io/badge/license-MIT-lightgrey)

## Features

- **JWT authentication** with BCrypt-hashed passwords and stateless sessions
- **Role-based access** (`APPLICANT`, `STUDENT`, `ADMIN`) enforced in the security filter chain and with `@PreAuthorize`
- **Lead tracking**: every registration also creates a visitor record with a status pipeline (`NEW → APPLIED → FOLLOW_UP → VERIFIED → ADMITTED / REJECTED`)
- **Application form** tied to the logged-in user (identity comes from the JWT, not from the request)
- **Document uploads** (photo, ID proof, 10th/12th/graduation marksheets, signature) with type and size validation
- **Scheduled follow-up emails** via Gmail SMTP, every day at 10:00
- **Admin approval flow** that updates the application, the lead and the user's role in one step
- **Default admin seeded** on first start from environment variables

## Admission flow

```mermaid
flowchart LR
    A[Register<br/>/auth/register] --> B[Login<br/>JWT issued]
    B --> C[Submit application<br/>/application/submit]
    C --> D[Upload documents<br/>/document/*]
    D --> E{Admin review<br/>/admin/applications}
    E -- approve --> F[Role → STUDENT<br/>/erp/dashboard]
    E -- reject --> G[Status → REJECTED]
    S[[Daily scheduler]] -. follow-up email .-> B
```

## Tech stack

| Layer | Choice |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Security, Mail) |
| Auth | JJWT 0.12, BCrypt |
| Database | Microsoft SQL Server |
| Config | spring-dotenv (`.env` file) |
| Build | Maven wrapper |

## API overview

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/courses` | Public | List offered courses |
| POST | `/auth/register` | Public | Create applicant account and lead |
| POST | `/auth/login` | Public | Get a JWT |
| POST | `/visitor` | Public | Submit an enquiry (lead) |
| GET | `/visitor/me` | Logged in | Own lead record |
| GET/PUT/DELETE | `/visitor`, `/visitor/{id}`, `/visitor/{id}/status` | Admin | Manage leads |
| POST | `/application/submit` | Applicant | Submit application |
| GET | `/application/me` | Applicant, Student, Admin | Own application |
| POST | `/document/photo`, `/idproof`, `/marksheet/{10th,12th,graduation}`, `/signature` | Applicant, Student, Admin | Upload documents (JPEG, PNG or PDF, max 5 MB) |
| GET | `/admin/visitors`, `/admin/applications`, `/admin/applications/{id}` | Admin | Review leads and applications |
| PUT | `/admin/applications/{id}/approve`, `/reject` | Admin | Decide an application |
| GET | `/erp/dashboard` | Student | Admitted student's dashboard |

Send the token as `Authorization: Bearer <token>` on protected endpoints.

## Project structure

```
src/main/java/com/kunal/admission
├── config/       Security, JWT filter, CORS, admin seeder, exception handler
├── controller/   REST endpoints
├── service/      Business logic, email, follow-up scheduler
├── repository/   Spring Data JPA repositories
├── model/        JPA entities (User, Visitor, StudentApplication)
├── dto/          Request/response objects
├── datavalues/   Enums (Role, AdmissionStatus)
└── util/         JWT helper
```

## Running locally

**Prerequisites:** JDK 17+, a running SQL Server with a database named `studentDb` and a SQL login, and a Gmail App Password for sending email.

```bash
git clone https://github.com/kunalraidas/admission.git
cd admission
cp .env.example .env      # then fill in your values
./mvnw spring-boot:run    # Windows: mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080`. Tables are created automatically (`ddl-auto=update`). CORS allows a frontend on `http://localhost:5173`.

### Environment variables

| Variable | Description |
|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | SQL Server login |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Gmail address and App Password |
| `JWT_SECRET` | HMAC signing key, at least 32 characters |
| `UPLOAD_DIR` | Folder for uploaded documents |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` | Default admin created on first start |

## Tests

```bash
./mvnw test
```

Tests run against an in-memory H2 database, so they need no SQL Server, mail account or `.env`. They cover JWT signing and validation, registration and login, the application and approval workflow, and the role rules end to end through the real security filter. GitHub Actions runs them on every push and pull request.

## Roadmap

- [ ] OpenAPI / Swagger UI docs
- [ ] Docker Compose setup with SQL Server
- [ ] React frontend

## License

[MIT](LICENSE)
