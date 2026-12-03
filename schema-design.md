# Database Schema Design – Smart Clinic Management System

## 1. Overview

The application uses two persistence technologies:

- **MySQL** stores administrator, doctor, patient, and appointment records through Spring Data JPA / Hibernate.
- **MongoDB** stores prescription documents through Spring Data MongoDB.

The schema below documents the entity mappings implemented in `app/src/main/java/com/project/back_end/models`. It intentionally describes the fields currently present in the code rather than fields from an earlier conceptual draft.

## 2. MySQL relational schema

### 2.1 `admin`

| Column | SQL type | Constraints | Java field |
|---|---|---|---|
| `admin_id` | BIGINT | Primary key, auto-increment | `Long id` |
| `username` | VARCHAR(255) | NOT NULL, UNIQUE | `String username` |
| `password` | VARCHAR(255) | NOT NULL | `String password` |

Administrator records are provisioned through environment-backed startup configuration. There is no public admin registration endpoint. Passwords are stored as BCrypt hashes.

### 2.2 `patients`

| Column | SQL type | Constraints | Java field |
|---|---|---|---|
| `patient_id` | BIGINT | Primary key, auto-increment | `Long id` |
| `name` | VARCHAR(100) | NOT NULL | `String name` |
| `email` | VARCHAR(150) | NOT NULL, UNIQUE | `String email` |
| `password` | VARCHAR(255) | NOT NULL | `String password` |
| `phone` | VARCHAR(10) | NOT NULL, UNIQUE | `String phone` |
| `address` | VARCHAR(255) | NOT NULL | `String address` |

Patient passwords are stored as BCrypt hashes and are excluded from JSON serialization. Email, phone, length, and presence constraints are validated by Jakarta Bean Validation and database constraints where applicable.

### 2.3 `doctors`

| Column | SQL type | Constraints | Java field |
|---|---|---|---|
| `doctor_id` | BIGINT | Primary key, auto-increment | `Long id` |
| `name` | VARCHAR(100) | NOT NULL | `String name` |
| `specialty` | VARCHAR(50) | NOT NULL | `String specialty` |
| `email` | VARCHAR(255) | NOT NULL, UNIQUE | `String email` |
| `password` | VARCHAR(255) | NOT NULL | `String password` |
| `phone` | VARCHAR(10) | NOT NULL, UNIQUE | `String phone` |

Doctor passwords are stored as BCrypt hashes and are excluded from JSON serialization. The Java model uses the field name `specialty` (not `specialization`).

### 2.4 `doctor_available_times` (JPA element collection)

`Doctor.availableTimes` is mapped using `@ElementCollection`, so Hibernate stores the strings in a separate collection table.

| Column | SQL type | Constraints | Description |
|---|---|---|---|
| `doctor_id` | BIGINT | Foreign key to `doctors.doctor_id`, NOT NULL | Owning doctor |
| `available_time` | VARCHAR(255) | NOT NULL | Slot text, e.g. `09:00 - 10:00` |

A doctor can have multiple availability slot rows. These are value records, not independent entities.

### 2.5 `appointments`

| Column | SQL type | Constraints | Java field |
|---|---|---|---|
| `appointment_id` | BIGINT | Primary key, auto-increment | `Long id` |
| `doctor_id` | BIGINT | Foreign key to `doctors.doctor_id`, NOT NULL | `Doctor doctor` |
| `patient_id` | BIGINT | Foreign key to `patients.patient_id`, NOT NULL | `Patient patient` |
| `appointment_time` | DATETIME | NOT NULL | `LocalDateTime appointmentTime` |
| `status` | INT | NOT NULL | `Integer status` |

`Appointment` uses `@ManyToOne` for both doctor and patient. The end time is derived in Java as one hour after `appointmentTime`; it is not stored in a separate database column.

Status values currently implemented:

| Value | Meaning |
|---:|---|
| `0` | Scheduled |
| `1` | Completed |

The model also exposes transient helper properties for the end time, date portion, and time portion. Those helper properties are not persisted.

## 3. MySQL relationships and rules

| Relationship | Cardinality | Implementation |
|---|---|---|
| Patient → Appointments | One-to-many | `appointments.patient_id` references `patients.patient_id` |
| Doctor → Appointments | One-to-many | `appointments.doctor_id` references `doctors.doctor_id` |
| Doctor → Available times | One-to-many value collection | `doctor_available_times.doctor_id` references `doctors.doctor_id` |
| Admin → other records | Management relationship only | No direct foreign key is defined |

Business rules enforced by the service layer:

- A patient can book a one-hour appointment with a doctor.
- The requested start time must be in the future and match one of the doctor's configured availability slots.
- A doctor cannot have overlapping scheduled appointments.
- A patient can only update or cancel their own scheduled appointment.
- A completed appointment cannot be updated or cancelled through the patient appointment endpoints.
- Doctor deletion currently deletes that doctor's appointment rows first. This behaviour removes history and should be replaced by deactivation or restricted deletion before using real clinical data.
- Patient cancellation currently deletes the scheduled appointment because the implemented status model has no `CANCELLED` value. For auditability, consider adding that status before production use.

The service layer checks for overlaps in a transaction. If the application is deployed with concurrent booking traffic, the booking operation should also lock the doctor row or use a database-level strategy that prevents two simultaneous requests from taking the same slot.

## 4. MongoDB document schema

### 4.1 Collection: `prescriptions`

The `Prescription` model is annotated with `@Document(collection = "prescriptions")`.

| Field | BSON / Java type | Requirement | Description |
|---|---|---|---|
| `_id` | ObjectId stored as String in Java | Generated by MongoDB when omitted | Unique prescription identifier |
| `patientName` | String | Required, 3–100 characters | Patient name captured on the prescription |
| `appointmentId` | Long | Required | Logical reference to `appointments.appointment_id` in MySQL |
| `medication` | String | Required, 3–100 characters | Medication name |
| `dosage` | String | Required, 3–20 characters | Dosage instructions |
| `doctorNotes` | String | Optional, max 200 characters | Doctor's notes |

Example document (MongoDB Extended JSON):

```json
{
  "_id": { "$oid": "674a9f12b8c4d6e7f1234567" },
  "patientName": "Aarav Sharma",
  "appointmentId": 501,
  "medication": "Paracetamol",
  "dosage": "500mg twice daily",
  "doctorNotes": "Take after meals. Review if symptoms persist."
}
```

`appointmentId` is a logical cross-database reference only. MongoDB does not enforce a foreign key to MySQL; the application validates that the appointment exists and belongs to the authenticated doctor before saving a prescription.

The current implementation allows one prescription document per appointment and queries prescriptions by `appointmentId`.

## 5. Validation and security

- Required model fields use Jakarta Bean Validation annotations such as `@NotNull`, `@Size`, `@Email`, and `@Pattern`.
- Request controllers must use `@Valid` to trigger request-body validation.
- Passwords for admin, doctor, and patient accounts are hashed with BCrypt before persistence.
- Password fields use Jackson write-only access, preventing password values from being included in serialized entity responses.
- Email and phone uniqueness is enforced in the database and checked in service methods. Application checks improve error messages; unique constraints remain the final protection against concurrent duplicates.
- The current application uses local-time `LocalDateTime` values for appointments. Configure the same timezone consistently in the application, database, and browser.

## 6. Monthly appointment reporting

The script `sql/monthly_appointment_statistics.sql` creates the MySQL stored procedure `GetMonthlyAppointmentStatistics(report_year)`. It groups appointment records by month using `appointment_time` and returns monthly counts for the requested year.

Example:

```sql
CALL GetMonthlyAppointmentStatistics(2026);
```

## 7. Schema management

The development configuration uses Hibernate `ddl-auto=update` to create or update MySQL tables from JPA entities. MongoDB creates the `prescriptions` collection when the first document is saved. For production, use versioned database migrations and set Hibernate to `validate` rather than relying on automatic schema changes.
