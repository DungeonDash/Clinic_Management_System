import { getAllAppointments } from "./services/appointmentRecordService.js";
import {
  getDoctorProfile,
  updateDoctorProfile,
  updateDoctorAvailability
} from "./services/doctorServices.js";
import { createPatientRow } from "./components/patientRows.js";

const tableBody = () => document.getElementById("patientTableBody");
let selectedDate = localToday();
let patientName = null;
let doctorProfile = null;

function localToday() {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
}

async function loadAppointments() {
  const body = tableBody();
  if (!body) return;
  const token = localStorage.getItem("token");
  if (!token) {
    body.innerHTML = '<tr><td colspan="5">Please log in again.</td></tr>';
    return;
  }

  body.innerHTML = '<tr><td colspan="5">Loading appointments...</td></tr>';
  try {
    const response = await getAllAppointments(selectedDate, patientName || "null", token);
    const appointments = response.appointments || [];
    body.replaceChildren();
    if (!appointments.length) {
      body.innerHTML = '<tr><td colspan="5">No appointments found for this date.</td></tr>';
      return;
    }
    appointments.forEach(appointment => {
      const patient = {
        id: appointment.patientId,
        name: appointment.patientName,
        phone: appointment.patientPhone,
        email: appointment.patientEmail
      };
      body.appendChild(createPatientRow(patient, appointment.id, appointment.doctorId, appointment.status));
    });
  } catch (error) {
    console.error("Unable to load appointments:", error);
    body.innerHTML = '<tr><td colspan="5">Error loading appointments. Try again later.</td></tr>';
  }
}

async function loadProfile() {
  const token = localStorage.getItem("token");
  if (!token) return;
  try {
    doctorProfile = await getDoctorProfile(token);
    document.getElementById("profileName").value = doctorProfile.name || "";
    document.getElementById("profileSpecialty").value = doctorProfile.specialty || "";
    document.getElementById("profileEmail").value = doctorProfile.email || "";
    document.getElementById("profilePhone").value = doctorProfile.phone || "";
    renderAvailabilityOptions(doctorProfile.availableTimes || []);
  } catch (error) {
    console.error("Unable to load doctor profile:", error);
  }
}

function renderAvailabilityOptions(selectedSlots) {
  const container = document.getElementById("doctorAvailabilityOptions");
  if (!container) return;
  const standardSlots = [
    "09:00 - 10:00", "10:00 - 11:00", "11:00 - 12:00", "12:00 - 13:00",
    "13:00 - 14:00", "14:00 - 15:00", "15:00 - 16:00", "16:00 - 17:00"
  ];
  const normalizeSlot = slot => {
    const parts = String(slot).split("-");
    return parts.length === 2 ? `${parts[0].trim()} - ${parts[1].trim()}` : String(slot).trim();
  };
  const activeSlots = new Set(selectedSlots.map(normalizeSlot));
  const allSlots = [...new Set([...standardSlots, ...selectedSlots.map(normalizeSlot)])].sort();
  container.replaceChildren();
  allSlots.forEach(slot => {
    const label = document.createElement("label");
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.name = "doctorAvailability";
    checkbox.value = slot;
    checkbox.checked = activeSlots.has(slot);
    label.append(checkbox, document.createTextNode(` ${slot}`));
    container.appendChild(label);
  });
}

document.addEventListener("DOMContentLoaded", () => {
  const datePicker = document.getElementById("datePicker");
  const todayButton = document.getElementById("todayButton");
  const searchBar = document.getElementById("searchBar");
  const settingsButton = document.getElementById("profileSettingsButton");
  const settingsPanel = document.getElementById("profileSettingsPanel");
  if (datePicker) datePicker.value = selectedDate;

  searchBar?.addEventListener("input", () => {
    patientName = searchBar.value.trim() || null;
    loadAppointments();
  });
  todayButton?.addEventListener("click", () => {
    selectedDate = localToday();
    if (datePicker) datePicker.value = selectedDate;
    loadAppointments();
  });
  datePicker?.addEventListener("change", () => {
    if (datePicker.value) {
      selectedDate = datePicker.value;
      loadAppointments();
    }
  });

  settingsButton?.addEventListener("click", async () => {
    if (!settingsPanel) return;
    settingsPanel.hidden = !settingsPanel.hidden;
    if (!settingsPanel.hidden && !doctorProfile) await loadProfile();
  });

  document.getElementById("doctorProfileForm")?.addEventListener("submit", async event => {
    event.preventDefault();
    const token = localStorage.getItem("token");
    const profile = {
      name: document.getElementById("profileName").value.trim(),
      specialty: document.getElementById("profileSpecialty").value.trim(),
      phone: document.getElementById("profilePhone").value.trim()
    };
    try {
      const response = await updateDoctorProfile(profile, token);
      doctorProfile = response.doctor;
      alert(response.message || "Profile updated successfully.");
    } catch (error) {
      alert(error.message || "Unable to update profile.");
    }
  });

  document.getElementById("doctorAvailabilityForm")?.addEventListener("submit", async event => {
    event.preventDefault();
    const token = localStorage.getItem("token");
    const availableTimes = [...document.querySelectorAll('input[name="doctorAvailability"]:checked')]
      .map(input => input.value);
    try {
      const response = await updateDoctorAvailability(availableTimes, token);
      if (doctorProfile) doctorProfile.availableTimes = response.availableTimes || availableTimes;
      alert(response.message || "Availability updated successfully.");
    } catch (error) {
      alert(error.message || "Unable to update availability.");
    }
  });

  loadAppointments();
});
