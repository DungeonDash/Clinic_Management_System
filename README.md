# Smart Clinic Management System

A Spring Boot application for managing clinic patients, doctors, appointments, and prescriptions. The application uses Thymeleaf for the Admin and Doctor dashboards, static HTML/JavaScript pages for patient workflows, MySQL for relational data, and MongoDB for prescriptions.

## Technology Stack

- Java 17
- Spring Boot 3.4.4
- Spring MVC and REST controllers
- Thymeleaf
- Spring Data JPA / Hibernate
- MySQL
- Spring Data MongoDB
- Jakarta Bean Validation
- JWT authentication (JJWT)
- BCrypt password hashing
- Maven

## Project Structure

```text
java-database-capstone/
├── app/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/project/back_end/
│       │   ├── config/       # Password, CORS, and optional admin seed configuration
│       │   ├── controllers/  # REST controllers and API exception handling
│       │   ├── DTO/          # Request and response DTOs
│       │   ├── models/       # JPA entities and MongoDB document
│       │   ├── mvc/          # Thymeleaf dashboard controller
│       │   ├── repo/         # JPA and Mongo repositories
│       │   └── services/     # Business logic and token service
│       ├── main/resources/
│       │   ├── static/       # Patient pages, CSS, and JavaScript
│       │   └── templates/    # Admin and Doctor Thymeleaf dashboards
│       └── test/             # Automated tests
├── schema-design.md
├── schema-architecture.md
├── user_stories.md
└── sql/
    └── monthly_appointment_statistics.sql
```

## Prerequisites

Install Java 17, MySQL 8+, and MongoDB 6+ (or compatible managed services). Maven 3.9+ is optional because the project includes the Maven Wrapper.

The application expects a MySQL database named `cms` by default. The JDBC URL can create it automatically when the database user has sufficient permissions.

## Configuration

The application reads connection strings and secrets from environment variables. Configure these before starting the backend.

| Variable | Purpose | Local default |
|---|---|---|
| `MYSQL_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/cms?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC` |
| `MYSQL_USERNAME` | MySQL username | `root` |
| `MYSQL_PASSWORD` | MySQL password | empty |
| `MONGODB_URI` | MongoDB connection URI | `mongodb://localhost:27017/prescriptions` |
| `JWT_SECRET` | JWT signing secret (minimum 32 UTF-8 bytes) | Development-only fallback in `application.properties` |
| `JWT_EXPIRATION_MS` | Token validity in milliseconds | `604800000` (7 days) |
| `JPA_DDL_AUTO` | Hibernate schema mode | `update` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed browser origins | localhost origins |
| `ADMIN_USERNAME` | Optional initial admin username | not set |
| `ADMIN_PASSWORD` | Optional initial admin password | not set |

To create the first administrator automatically, set both `ADMIN_USERNAME` and `ADMIN_PASSWORD`. On startup, the application creates the admin only when the username does not already exist. The password is stored as a BCrypt hash. Do not use the development JWT fallback or weak admin credentials in production.

Example (PowerShell):

```powershell
$env:MYSQL_URL = "jdbc:mysql://localhost:3306/cms?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC"
$env:MYSQL_USERNAME = "root"
$env:MYSQL_PASSWORD = "your-mysql-password"
$env:MONGODB_URI = "mongodb://localhost:27017/prescriptions"
$env:JWT_SECRET = "replace-this-with-a-long-random-secret-of-at-least-32-bytes"
$env:ADMIN_USERNAME = "clinic-admin"
$env:ADMIN_PASSWORD = "replace-with-a-strong-admin-password"
```

## Run the Application

From the `app` directory, run the Maven Wrapper (Windows: `mvnw.cmd`):

```bash
./mvnw spring-boot:run
```

Or build and run the JAR:

```bash
./mvnw clean test package
java -jar target/back-end-0.0.1-SNAPSHOT.jar
```

You can use `mvn` instead of `./mvnw` when Maven is already installed.

Open `http://localhost:8080/`.

## Main Workflows

- **Admin:** log in, view doctors, add doctors, filter doctors, and delete doctors.
- **Patient:** browse doctors without an account, sign up, log in, choose from date-specific unbooked one-hour slots, review upcoming appointments, and update/cancel eligible scheduled bookings.
- **Doctor:** log in, view daily appointments, search patients, open patient appointment records, update profile details, manage recurring daily availability slots, and create/view prescriptions.
- **Prescription:** saved in MongoDB and linked to the MySQL appointment by `appointmentId`. A prescription marks its appointment as completed (`status = 1`).

## API Routes

The backend exposes these routes using `api.path=/`:

| Method | Route | Purpose |
|---|---|---|
| `POST` | `/admin` | Admin login |
| `POST` | `/auth/logout/{token}` | Revoke the current JWT session |
| `GET` | `/doctor` | Public doctor list |
| `GET` | `/doctor/filter/{name}/{time}/{specialty}` | Filter doctors |
| `GET` | `/doctor/availability/{user}/{doctorId}/{date}/{token}` | Doctor's unbooked slots for a date |
| `GET` | `/doctor/profile/{token}` | Read the authenticated doctor's profile |
| `PUT` | `/doctor/profile/{token}` | Update the authenticated doctor's name, specialty, and phone |
| `PUT` | `/doctor/availability/{token}` | Update recurring daily availability slots |
| `POST` | `/doctor/login` | Doctor login |
| `POST` | `/doctor/{token}` | Admin creates a doctor |
| `PUT` | `/doctor/{token}` | Admin updates a doctor |
| `DELETE` | `/doctor/{doctorId}/{token}` | Admin deletes doctor and associated appointments |
| `POST` | `/patient` | Patient registration |
| `POST` | `/patient/login` | Patient login |
| `GET` | `/patient/{token}` | Current patient profile |
| `GET` | `/patient/{id}/{user}/{token}` | Patient appointments or doctor-scoped patient appointments |
| `GET` | `/patient/filter/{condition}/{name}/{token}` | Filter patient appointments |
| `POST` | `/appointments/{token}` | Book an appointment |
| `PUT` | `/appointments/{token}` | Update an appointment |
| `DELETE` | `/appointments/{appointmentId}/{token}` | Cancel a scheduled appointment |
| `GET` | `/appointments/{date}/{patientName}/{token}` | Doctor's appointments for a date |
| `POST` | `/prescription/{token}` | Create prescription for a doctor's appointment |
| `GET` | `/prescription/{appointmentId}/{token}` | Read prescription(s) for an appointment |

JWT tokens are passed in path segments to preserve the existing frontend API contract. For a production-facing API, move tokens to the `Authorization: Bearer` header so credentials do not appear in URL/access logs. Logout revocation is held in process memory, so revoked tokens become valid again if the backend process restarts and revocation is not shared across multiple instances. Use a persistent shared deny-list (for example, Redis or a database table) before production deployment. The browser clears its local token even when the server cannot be reached, but server-side revocation cannot be confirmed in that case.

## Appointment Rules

- Appointment status `0` means Scheduled; `1` means Completed.
- Every appointment lasts one hour.
- An appointment must be in the future and must match one of the doctor's configured `availableTimes` start times.
- The service checks for overlapping bookings before saving or updating an appointment.
- The current cancellation endpoint deletes a scheduled appointment because the model currently defines only Scheduled and Completed statuses.
- Doctor availability is currently a recurring weekly/daily slot list. The doctor can remove recurring slots, but the current schema does not store date-specific time-off exceptions.
- The current doctor deletion workflow deletes that doctor's MySQL appointment rows first, as specified by the source implementation notes. This removes appointment history and can leave MongoDB prescription documents whose `appointmentId` no longer resolves. Change this policy to deactivation or coordinated archival before using the application with real patient records.

## Monthly Appointment Stored Procedure

The SQL script `sql/monthly_appointment_statistics.sql` defines `GetMonthlyAppointmentStatistics(report_year)`. Run it in MySQL CLI and execute:

```sql
CALL GetMonthlyAppointmentStatistics(2026);
```

It returns appointment counts grouped by month for the selected year.

## Tests

Run from `app`:

```bash
./mvnw test
```

The test profile uses an in-memory H2 database for JPA context tests. A running MongoDB instance is not required for the existing context-load test unless a test performs MongoDB operations.

## Notes

- JPA creates/updates the relational tables from the entity definitions in development (`ddl-auto=update`).
- MongoDB creates the `prescriptions` collection when the first prescription is saved. The unique `appointmentId` index prevents more than one prescription from being stored for the same appointment.
- Passwords for Admin, Doctor, and Patient accounts are hashed using BCrypt before persistence.
- Password fields are excluded from JSON serialization.
- The project archive supplied for this implementation did not include a standalone Smart Clinic PRD file. The implementation follows the checked-in schema, user stories, source comments, and requirements previously provided in this conversation.
#   C l i n i c _ M a n a g e m e n t _ S y s t e m  
 