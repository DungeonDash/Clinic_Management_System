// loggedPatient.js 
import { getDoctors } from './services/doctorServices.js';
import { createDoctorCard } from './components/doctorCard.js';
import { filterDoctors } from './services/doctorServices.js';
import { bookAppointment } from './services/appointmentRecordService.js';
import { getDoctorAvailability } from './services/doctorServices.js';


document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();
});

function loadDoctorCards() {
  getDoctors()
    .then(doctors => {
      const contentDiv = document.getElementById("content");
      contentDiv.innerHTML = "";

      doctors.forEach(doctor => {
        const card = createDoctorCard(doctor);
        contentDiv.appendChild(card);
      });
    })
    .catch(error => {
      console.error("Failed to load doctors:", error);
    });
}

export function showBookingOverlay(event, doctor, patient) {
  const ripple = document.createElement("div");
  ripple.classList.add("ripple-overlay");
  ripple.style.left = `${event.clientX}px`;
  ripple.style.top = `${event.clientY}px`;
  document.body.appendChild(ripple);
  requestAnimationFrame(() => ripple.classList.add("active"));

  const modalApp = document.createElement("div");
  modalApp.classList.add("modalApp");
  modalApp.innerHTML = `
    <h2>Book Appointment</h2>
    <input class="input-field" type="text" id="booking-patient" disabled />
    <input class="input-field" type="text" id="booking-doctor" disabled />
    <input class="input-field" type="text" id="booking-specialty" disabled />
    <input class="input-field" type="email" id="booking-email" disabled />
    <input class="input-field" type="date" id="appointment-date" />
    <select class="input-field" id="appointment-time">
      <option value="">Select time</option>
    </select>
    <button class="confirm-booking" type="button">Confirm Booking</button>
    <button class="cancel-booking" type="button">Cancel</button>
  `;

  modalApp.querySelector("#booking-patient").value = patient?.name || "";
  modalApp.querySelector("#booking-doctor").value = doctor?.name || "";
  modalApp.querySelector("#booking-specialty").value = doctor?.specialty || "";
  modalApp.querySelector("#booking-email").value = doctor?.email || "";

  const dateInput = modalApp.querySelector("#appointment-date");
  const localToday = new Date();
  const today = `${localToday.getFullYear()}-${String(localToday.getMonth() + 1).padStart(2, "0")}-${String(localToday.getDate()).padStart(2, "0")}`;
  dateInput.min = today;

  const timeSelect = modalApp.querySelector("#appointment-time");
  const confirmButton = modalApp.querySelector(".confirm-booking");
  confirmButton.disabled = true;
  let availabilityRequest = 0;

  const loadAvailableTimes = async () => {
    const selectedDate = dateInput.value;
    const requestId = ++availabilityRequest;
    timeSelect.replaceChildren(new Option("Select time", ""));
    confirmButton.disabled = true;
    if (!selectedDate || selectedDate < today) return;

    try {
      const availableTimes = await getDoctorAvailability(doctor.id, selectedDate, localStorage.getItem("token"));
      if (requestId !== availabilityRequest) return;
      if (!availableTimes.length) {
        timeSelect.replaceChildren(new Option("No available slots", ""));
        return;
      }
      availableTimes.forEach(slot => timeSelect.add(new Option(slot, slot)));
      confirmButton.disabled = false;
    } catch (error) {
      if (requestId !== availabilityRequest) return;
      timeSelect.replaceChildren(new Option("Unable to load slots", ""));
      alert(error.message || "Unable to load available appointment times.");
    }
  };

  dateInput.addEventListener("change", loadAvailableTimes);
  timeSelect.addEventListener("change", () => {
    confirmButton.disabled = !timeSelect.value;
  });

  document.body.appendChild(modalApp);
  requestAnimationFrame(() => modalApp.classList.add("active"));

  const close = () => {
    ripple.remove();
    modalApp.remove();
  };
  modalApp.querySelector(".cancel-booking").addEventListener("click", close);

  confirmButton.addEventListener("click", async () => {
    const date = dateInput.value;
    const slot = timeSelect.value;
    const token = localStorage.getItem("token");
    if (!date || !slot) {
      alert("Please select an appointment date and time.");
      return;
    }
    if (date < today) {
      alert("Please select a future date.");
      return;
    }
    if (!token || !doctor?.id || !patient?.id) {
      alert("Your session is incomplete. Please log in again.");
      return;
    }

    const rawStart = slot.split("-")[0].trim();
    const startTime = normalizeTime(rawStart);
    if (!startTime) {
      alert("The selected doctor's time slot has an invalid format.");
      return;
    }

    confirmButton.disabled = true;
    const appointment = {
      doctor: { id: doctor.id },
      patient: { id: patient.id },
      appointmentTime: `${date}T${startTime}`,
      status: 0
    };

    const { success, message } = await bookAppointment(appointment, token);
    if (success) {
      alert("Appointment booked successfully.");
      close();
    } else {
      alert(`Failed to book appointment: ${message}`);
      confirmButton.disabled = false;
      await loadAvailableTimes();
    }
  });
}

function normalizeTime(value) {
  const time = value.trim();
  const twelveHour = time.match(/^(\d{1,2}):(\d{2})\s*(AM|PM)$/i);
  if (twelveHour) {
    let hours = Number(twelveHour[1]) % 12;
    if (twelveHour[3].toUpperCase() === "PM") hours += 12;
    return `${String(hours).padStart(2, "0")}:${twelveHour[2]}:00`;
  }
  const twentyFourHour = time.match(/^(\d{1,2}):(\d{2})(?::(\d{2}))?$/);
  if (!twentyFourHour) return null;
  return `${String(Number(twentyFourHour[1])).padStart(2, "0")}:${twentyFourHour[2]}:${twentyFourHour[3] || "00"}`;
}


// Filter Input
document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);



function filterDoctorsOnChange() {
  const searchBar = document.getElementById("searchBar")?.value.trim() || "";
  const filterTime = document.getElementById("filterTime")?.value || "";
  const filterSpecialty = document.getElementById("filterSpecialty")?.value || "";


  const name = searchBar.length > 0 ? searchBar : null;
  const time = filterTime.length > 0 ? filterTime : null;
  const specialty = filterSpecialty.length > 0 ? filterSpecialty : null;

  filterDoctors(name, time, specialty)
    .then(response => {
      const doctors = response.doctors || [];
      const contentDiv = document.getElementById("content");
      if (!contentDiv) return;
      contentDiv.replaceChildren();

      if (doctors.length > 0) {
        console.log(doctors);
        doctors.forEach(doctor => {
          const card = createDoctorCard(doctor);
          contentDiv.appendChild(card);
        });
      } else {
        contentDiv.innerHTML = "<p>No doctors found with the given filters.</p>";
        console.log("Nothing");
      }
    })
    .catch(error => {
      console.error("Failed to filter doctors:", error);
      alert("❌ An error occurred while filtering doctors.");
    });
}

export function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  if (!contentDiv) return;
  contentDiv.replaceChildren();

  doctors.forEach(doctor => {
    const card = createDoctorCard(doctor);
    contentDiv.appendChild(card);
  });

}
