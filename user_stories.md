# Admin User Stories

## User Story 1: Admin Login

**Title:**
As an admin, I want to log into the portal using my username and password, so that I can securely manage the platform.

**Acceptance Criteria:**
1. Admin can log in using valid credentials.
2. Invalid credentials display an appropriate error message.
3. Successful login redirects the admin to the Admin Dashboard.

**Priority:** High

**Story Points:** 3

**Notes:**
- Only authorized admin accounts can access the admin portal.

---

## User Story 2: Admin Logout

**Title:**
As an admin, I want to log out of the portal, so that I can protect system access.

**Acceptance Criteria:**
1. Admin can log out using the logout option.
2. The session is invalidated after logout.
3. Admin is redirected to the login page.

**Priority:** High

**Story Points:** 2

**Notes:**
- Protected pages should not be accessible after logout.

---

## User Story 3: Add Doctor

**Title:**
As an admin, I want to add doctors to the portal, so that patients can find and book appointments with them.

**Acceptance Criteria:**
1. Admin can add doctor details such as name, specialization, and contact information.
2. The system validates the required fields before saving.
3. Successfully added doctors appear in the doctor listing.

**Priority:** High

**Story Points:** 5

**Notes:**
- Mandatory fields must not be left empty.

---

## User Story 4: Delete Doctor

**Title:**
As an admin, I want to delete a doctor's profile from the portal, so that outdated or unnecessary doctor records can be removed.

**Acceptance Criteria:**
1. Admin can select and delete a doctor's profile.
2. The system asks for confirmation before deletion.
3. The deleted doctor no longer appears in the doctor listing.

**Priority:** Medium

**Story Points:** 3

**Notes:**
- Only authorized admins can delete doctor profiles.

---

## User Story 5: View Monthly Appointment Statistics

**Title:**
As an admin, I want to run a stored procedure in MySQL to get the number of appointments per month, so that I can track platform usage statistics.

**Acceptance Criteria:**
1. Admin can execute the stored procedure through MySQL CLI.
2. The procedure returns the total number of appointments grouped by month.
3. The results display accurate monthly appointment statistics.

**Priority:** Medium

**Story Points:** 5

**Notes:**
- The stored procedure must be implemented and executed in MySQL.




# Patient User Stories

## User Story 1: View Doctors Without Login

**Title:**
As a patient, I want to view a list of doctors without logging in, so that I can explore available options before registering.

**Acceptance Criteria:**
1. Patients can access the doctor listing without authentication.
2. Doctor names and specializations are displayed.
3. Patients can browse available doctors without creating an account.

**Priority:** High

**Story Points:** 3

**Notes:**
- Doctor listing should be publicly accessible.

---

## User Story 2: Patient Registration

**Title:**
As a patient, I want to sign up using my email and password, so that I can book appointments.

**Acceptance Criteria:**
1. Patients can register by providing the required details.
2. The system validates the entered information.
3. Successful registration creates a patient account.

**Priority:** High

**Story Points:** 5

**Notes:**
- Email addresses must be unique.
- Passwords must be securely stored.

---

## User Story 3: Patient Login

**Title:**
As a patient, I want to log into the portal, so that I can manage my bookings.

**Acceptance Criteria:**
1. Patients can log in using valid credentials.
2. Invalid credentials display an appropriate error message.
3. Successful login redirects patients to their dashboard.

**Priority:** High

**Story Points:** 3

**Notes:**
- Only registered patients can log in.

---

## User Story 4: Patient Logout

**Title:**
As a patient, I want to log out of the portal, so that I can secure my account.

**Acceptance Criteria:**
1. Patients can log out using the logout option.
2. The active session is invalidated.
3. Patients are redirected to the login page.

**Priority:** High

**Story Points:** 2

**Notes:**
- Protected pages should not be accessible after logout.

---

## User Story 5: Book Doctor Appointment

**Title:**
As a patient, I want to log in and book an hour-long appointment with a doctor, so that I can consult with them.

**Acceptance Criteria:**
1. Patients can select a doctor and an available appointment slot.
2. Each appointment must have a duration of one hour.
3. Successful booking is saved and displayed in the patient's appointments.

**Priority:** High

**Story Points:** 8

**Notes:**
- Patients must be authenticated before booking.
- Only available appointment slots can be booked.

---

## User Story 6: View Upcoming Appointments

**Title:**
As a patient, I want to view my upcoming appointments, so that I can prepare accordingly.

**Acceptance Criteria:**
1. Patients can view their scheduled upcoming appointments.
2. Appointment details include doctor name, date, and time.
3. Only appointments belonging to the logged-in patient are displayed.

**Priority:** High

**Story Points:** 3

**Notes:**
- Patients must be authenticated to access their appointment history.

# Doctor User Stories

## User Story 1: Doctor Login

**Title:**
As a doctor, I want to log into the portal, so that I can manage my appointments.

**Acceptance Criteria:**
1. Doctors can log in using valid credentials.
2. Invalid credentials display an appropriate error message.
3. Successful login redirects doctors to the Doctor Dashboard.

**Priority:** High

**Story Points:** 3

**Notes:**
- Only authorized doctor accounts can access the portal.

---

## User Story 2: Doctor Logout

**Title:**
As a doctor, I want to log out of the portal, so that I can protect my data.

**Acceptance Criteria:**
1. Doctors can log out using the logout option.
2. The active session is invalidated.
3. Doctors are redirected to the login page.

**Priority:** High

**Story Points:** 2

**Notes:**
- Protected pages should not be accessible after logout.

---

## User Story 3: View Appointment Calendar

**Title:**
As a doctor, I want to view my appointment calendar, so that I can stay organized.

**Acceptance Criteria:**
1. Doctors can view their scheduled appointments in a calendar.
2. Each appointment displays its date, time, and patient details.
3. The calendar displays only appointments assigned to the logged-in doctor.

**Priority:** High

**Story Points:** 5

**Notes:**
- Appointment information should be retrieved from the database.

---

## User Story 4: Mark Unavailability

**Title:**
As a doctor, I want to mark my unavailability, so that patients can only book available time slots.

**Acceptance Criteria:**
1. Doctors can mark specific dates or time slots as unavailable.
2. Unavailable slots cannot be booked by patients.
3. Updated availability is reflected in the appointment booking system.

**Priority:** High

**Story Points:** 5

**Notes:**
- Existing appointments should not be silently removed when availability changes.

---

## User Story 5: Update Doctor Profile

**Title:**
As a doctor, I want to update my profile with specialization and contact information, so that patients have up-to-date information.

**Acceptance Criteria:**
1. Doctors can update their profile information.
2. The system validates the updated information.
3. Changes are saved and reflected in the doctor profile.

**Priority:** Medium

**Story Points:** 3

**Notes:**
- Only the logged-in doctor can update their own profile.

---

## User Story 6: View Patient Details

**Title:**
As a doctor, I want to view patient details for upcoming appointments, so that I can be prepared.

**Acceptance Criteria:**
1. Doctors can view patient details associated with their upcoming appointments.
2. Patient information is displayed with the relevant appointment details.
3. Doctors cannot access patient details unrelated to their appointments.

**Priority:** High

**Story Points:** 5

**Notes:**
- Patient information must be accessible only to authorized doctors.
