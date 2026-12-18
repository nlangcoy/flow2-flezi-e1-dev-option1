"<div align="center">

# User Registration Portal

A lightweight Spring Boot application for user registration and authentication.

[Features](#features) • [Getting Started](#getting-started) • [API](#api-overview) • [Configuration](#configuration) • [Testing](#testing)

</div>

## Deployment Guide

> [!CAUTION]
> **HTTPS is mandatory.** Deploy the application only behind an HTTPS-enabled reverse proxy or an HTTPS-capable hosting platform. HTTP deployments are not supported for production because authentication cookies and JWTs must be protected in transit.

1. Build the application:

   ```bash
   cd userregistration
   ./mvnw clean package
   ```

2. Provision a Java 21 runtime and deploy the generated JAR from `target/`.

3. Configure a reverse proxy or load balancer to:
   - Redirect all HTTP traffic to HTTPS.
   - Terminate TLS with a valid certificate.
   - Forward requests to the Spring Boot application on port `8080`.

4. Use environment-specific secrets and configuration outside the repository. Replace the in-memory H2 database and ephemeral JWT signing key with persistent, production-ready services before storing real user data.

5. Verify the deployment:
   - The public URL uses HTTPS.
   - `/index.html` loads successfully.
   - `/register` and `/login` work over HTTPS.
   - `/h2-console` is disabled or restricted in production.

## Overview

This application provides a browser-based registration and login experience backed by a REST API. Registered users can sign in to access a personalized welcome page.

The project uses an in-memory H2 database, BCrypt password hashing, and signed JWT authentication delivered through both the response body and an `HttpOnly` cookie.

## Features

- User registration with email and password validation
- Duplicate-email protection
- BCrypt password hashing
- Login with JWT generation
- JWT authentication from the HTTP authorization header or `AUTH_TOKEN` cookie
- Five failed-login-attempt limit with a 15-minute account lock
- Protected `/home` welcome page
- Responsive login and registration interface
- In-memory H2 database with the H2 web console

## Technology Stack

| Category | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.2.1-SNAPSHOT |
| Security | Spring Security, BCrypt |
| Persistence | Spring Data JPA, H2 |
| Build Tool | Maven |
| Frontend | HTML, CSS, vanilla JavaScript |
| Testing | JUnit 5, Spring MockMvc |

## Getting Started

### Prerequisites

- Java 21 or later
- Maven Wrapper included in `userregistration/`

No separate Maven installation is required.

### Run the Application

From the repository root:

**Windows**

```powershell
cd userregistration
.\mvnw.cmd spring-boot:run
```

**macOS/Linux**

```bash
cd userregistration
./mvnw spring-boot:run
```

The application starts at:

- Web portal: http://localhost:8080/
- H2 console: http://localhost:8080/h2-console

### Demo Account

A demo administrator account is created automatically when the application starts:

| Field | Value |
| --- | --- |
| Email | `admin@fpt.com` |
| Password | `FPTcebu123` |

## API Overview

### Register

```http
POST /register
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "Password123"
}
```

Successful registration returns `201 Created`.

### Login

```http
POST /login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "Password123"
}
```

Successful login returns `200 OK`, a JWT with its expiry, and sets an `AUTH_TOKEN` cookie.

### Access the Protected Page

Open http://localhost:8080/home after logging in.

If no valid authentication is present, the application redirects to `/index.html`.

## Validation and Security

- Email addresses are trimmed, converted to lowercase, and limited to 254 characters.
- Emails must satisfy the application's RFC 5322-style validation.
- Passwords must be at least 8 characters and contain only letters and numbers.
- Passwords are never stored in plain text.
- Login responses use a generic unauthorized message for unknown users or wrong passwords.
- Five consecutive wrong passwords lock the account for 15 minutes.
- JWTs expire after one hour.
- The JWT signing key is generated in memory on startup, so existing tokens become invalid after restart.

## Configuration

The application uses `userregistration/src/main/resources/application.properties`:

```properties
spring.application.name=userregistration
spring.datasource.url=jdbc:h2:mem:userregistrations;DB_CLOSE_DELAY=-1
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.jpa.hibernate.ddl-auto=create
```

H2 is configured as an in-memory database. All users are removed when the application stops.

For the H2 console, use:

| Field | Value |
| --- | --- |
| JDBC URL | `jdbc:h2:mem:userregistrations` |
| Username | `sa` |
| Password | *(leave empty)* |

## Testing

Run the test suite from the `userregistration` directory:

```bash
.\mvnw.cmd test
```

The tests cover application startup, registration validation, duplicate emails, password hashing, login behavior, JWT responses, account lockout, failed-login reset, and the seeded administrator account.

## Project Structure

```text
flow2-flezi-e1-dev-option1/
├── README.md
├── endpoints.rest
└── userregistration/
    ├── mvnw / mvnw.cmd
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/fpt/fleziflow2/userregistration/
        │   │   ├── config/       # Security configuration
        │   │   ├── controller/   # REST and page controllers
        │   │   ├── dto/          # API request and response models
        │   │   ├── exception/    # Registration and validation exceptions
        │   │   ├── model/        # JPA user entity
        │   │   ├── repository/   # Database access
        │   │   └── service/      # Authentication and JWT services
        │   └── resources/
        │       ├── static/       # Login and welcome pages
        │       └── application.properties
        └── test/
            └── java/"
