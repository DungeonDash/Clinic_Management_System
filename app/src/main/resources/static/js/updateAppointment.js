import { updateAppointment } from "./services/appointmentRecordService.js";
import { getDoctors, getDoctorAvailability } from "./services/doctorServices.js";

document.addEventListener("DOMContentLoaded", initializePage);

async function initializePage() {
  const token = localStorage.getItem("token");
  const urlParams = new URLSearchParams(window.location.search);
  const appointmentId = urlParams.get("appointmentId");
  const patientId = urlParams.get("patientId");
  const doctorId = urlParams.get("doctorId");
  const patientName = urlParams.get("patientName");
  const doctorName = urlParams.get("doctorName");
  const appointmentDate = urlParams.get("appointmentDate");
  const appointmentTime = urlParams.get("appointmentTime");

  if (!token || !patientId || !appointmentId || !doctorId) {
    alert("Missing appointment or session information. Returning to appointments.");
    window.location.href = "/pages/patientAppointments.html";
    return;
  }

  try {
    const doctors = await getDoctors();
    const doctor = doctors.find(candidate => String(candidate.id) === String(doctorId));
    if (!doctor) {
      alert("Doctor not found.");
      window.location.href = "/pages/patientAppointments.html";
      return;
    }

    const patientNameInput = document.getElementById("patientName");
    const doctorNameInput = document.getElementById("doctorName");
    const dateInput = document.getElementById("appointmentDate");
    const timeSelect = document.getElementById("appointmentTime");
    const form = document.getElementById("updateAppointmentForm");
    const submitButton = form?.querySelector('[type="submit"]');

    patientNameInput.value = patientName || "You";
    doctorNameInput.value = doctorName || doctor.name;
    dateInput.value = appointmentDate || "";

    const todayDate = new Date();
    dateInput.min = `${todayDate.getFullYear()}-${String(todayDate.getMonth() + 1).padStart(2, "0")}-${String(todayDate.getDate()).padStart(2, "0")}`;

    const originalStart = (appointmentTime || "").slice(0, 5);
    let requestSequence = 0;

    const loadTimes = async () => {
      const date = dateInput.value;
      const sequence = ++requestSequence;
      timeSelect.replaceChildren(new Option("Loading available times...", ""));
      if (submitButton) submitButton.disabled = true;
      if (!date || date < dateInput.min) {
        timeSelect.replaceChildren(new Option("Select a future date first", ""));
        return;
      }

      try {
        const availableTimes = await getDoctorAvailability(doctor.id, date, token);
        if (sequence !== requestSequence) return;

        const options = [...availableTimes];
        // Keep the existing slot selectable when the patient leaves the appointment unchanged.
        if (date === appointmentDate && originalStart) {
          const existingSlot = (doctor.availableTimes || []).find(slot => slot.split("-")[0].trim() === originalStart);
          if (existingSlot && !options.includes(existingSlot)) options.push(existingSlot);
        }

        timeSelect.replaceChildren(new Option(options.length ? "Select time" : "No available slots", ""));
        options.forEach(slot => timeSelect.add(new Option(slot, slot)));
        if (date === appointmentDate) {
          const currentOption = options.find(slot => slot.split("-")[0].trim() === originalStart);
          if (currentOption) timeSelect.value = currentOption;
        }
        if (submitButton) submitButton.disabled = options.length === 0;
      } catch (error) {
        if (sequence !== requestSequence) return;
        timeSelect.replaceChildren(new Option("Unable to load available times", ""));
        alert(error.message || "Unable to load available appointment times.");
      }
    };

    dateInput.addEventListener("change", loadTimes);
    timeSelect.addEventListener("change", () => {
      if (submitButton) submitButton.disabled = !timeSelect.value;
    });
    await loadTimes();

    form.addEventListener("submit", async event => {
      event.preventDefault();
      const date = dateInput.value;
      const time = timeSelect.value;
      if (!date || !time) {
        alert("Please select both date and time.");
        return;
      }

      const startTime = time.split("-")[0].trim();
      const normalizedStart = /^\d{1,2}:\d{2}$/.test(startTime)
        ? `${startTime.padStart(5, "0")}:00`
        : startTime;

      if (submitButton) submitButton.disabled = true;
      const updatedAppointment = {
        id: Number(appointmentId),
        doctor: { id: doctor.id },
        patient: { id: Number(patientId) },
        appointmentTime: `${date}T${normalizedStart}`,
        status: 0
      };

      const result = await updateAppointment(updatedAppointment, token);
      if (result.success) {
        alert("Appointment updated successfully.");
        window.location.href = "/pages/patientAppointments.html";
      } else {
        alert(`Failed to update appointment: ${result.message}`);
        if (submitButton) submitButton.disabled = false;
        await loadTimes();
      }
    });
  } catch (error) {
    console.error("Unable to load appointment update form:", error);
    alert("Failed to load doctor data. Please try again.");
  }
}
