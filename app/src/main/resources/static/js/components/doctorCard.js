import { showBookingOverlay } from "../loggedPatient.js";
import { deleteDoctor } from "../services/doctorServices.js";
import { getPatientData } from "../services/patientServices.js";

export function createDoctorCard(doctor) {
  const card = document.createElement("article");
  card.className = "doctor-card";

  const info = document.createElement("div");
  info.className = "doctor-info";
  const title = document.createElement("h3");
  title.textContent = doctor.name || "Doctor";
  const specialty = document.createElement("p");
  specialty.textContent = `Specialty: ${doctor.specialty || "Not specified"}`;
  const email = document.createElement("p");
  email.textContent = `Email: ${doctor.email || "Not available"}`;
  const times = document.createElement("p");
  times.textContent = `Available times: ${(doctor.availableTimes || []).join(", ") || "Not specified"}`;
  info.append(title, specialty, email, times);
  card.appendChild(info);

  const actions = document.createElement("div");
  actions.className = "doctor-actions";
  const role = localStorage.getItem("userRole");

  if (role === "admin") {
    const remove = document.createElement("button");
    remove.type = "button";
    remove.textContent = "Delete Doctor";
    remove.addEventListener("click", async () => {
      if (!window.confirm(`Delete ${doctor.name} and their associated appointments?`)) return;
      const result = await deleteDoctor(doctor.id, localStorage.getItem("token"));
      alert(result.message);
      if (result.success) card.remove();
    });
    actions.appendChild(remove);
  } else {
    const book = document.createElement("button");
    book.type = "button";
    book.textContent = "Book Appointment";
    book.addEventListener("click", async event => {
      if (role !== "loggedPatient") {
        alert("Please log in or sign up as a patient before booking.");
        return;
      }
      const token = localStorage.getItem("token");
      const patient = await getPatientData(token);
      if (!patient) {
        alert("Unable to load your patient profile. Please log in again.");
        return;
      }
      showBookingOverlay(event, doctor, patient);
    });
    actions.appendChild(book);
  }

  card.appendChild(actions);
  return card;
}
