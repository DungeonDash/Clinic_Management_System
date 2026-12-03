// patientAppointment.js
import { getPatientData, filterAppointments } from "./services/patientServices.js";
import { cancelAppointment } from "./services/appointmentRecordService.js";

const tableBody = document.getElementById("patientTableBody");
const token = localStorage.getItem("token");

let currentAppointments = [];
let patientId = null;
let currentCondition = "future";
let currentDoctorName = null;

document.addEventListener("DOMContentLoaded", initializePage);

async function initializePage() {
  try {
    if (!token) throw new Error("No token found");

    const patient = await getPatientData(token);
    if (!patient) throw new Error("Failed to fetch patient details");

    patientId = Number(patient.id);

    await reloadAppointments();
  } catch (error) {
    console.error("Error loading appointments:", error);
    alert("❌ Failed to load your appointments.");
  }
}

function renderAppointments(appointments) {
  tableBody.innerHTML = "";

  const actionTh = document.querySelector("#patientTable thead tr th:last-child");
  if (actionTh) {
    actionTh.style.display = "table-cell"; // Always show "Actions" column
  }

  if (!appointments.length) {
    tableBody.innerHTML = `<tr><td colspan="5" style="text-align:center;">No Appointments Found</td></tr>`;
    return;
  }

  appointments.forEach(appointment => {
    const tr = document.createElement("tr");
    [appointment.patientName || "You", appointment.doctorName, appointment.appointmentDate,
      appointment.appointmentTimeOnly].forEach(value => {
      const cell = document.createElement("td");
      cell.textContent = value ?? "";
      tr.appendChild(cell);
    });

    const actionCell = document.createElement("td");
    const isScheduled = Number(appointment.status) === 0;
    const isFuture = appointment.appointmentTime
      ? new Date(appointment.appointmentTime).getTime() > Date.now()
      : false;
    if (isScheduled && isFuture) {
      const editButton = document.createElement("button");
      editButton.type = "button";
      editButton.className = "prescription-btn";
      editButton.textContent = "Edit";
      editButton.addEventListener("click", () => redirectToUpdatePage(appointment));

      const cancelButton = document.createElement("button");
      cancelButton.type = "button";
      cancelButton.className = "prescription-btn";
      cancelButton.textContent = "Cancel";
      cancelButton.addEventListener("click", () => handleCancelAppointment(appointment));
      actionCell.append(editButton, cancelButton);
    } else {
      actionCell.textContent = "-";
    }
    tr.appendChild(actionCell);
    tableBody.appendChild(tr);
  });
}

function redirectToUpdatePage(appointment) {
  // Prepare the query parameters
  const queryString = new URLSearchParams({
    appointmentId: appointment.id,
    patientId: appointment.patientId,
    patientName: appointment.patientName || "You",
    doctorName: appointment.doctorName,
    doctorId: appointment.doctorId,
    appointmentDate: appointment.appointmentDate,
    appointmentTime: appointment.appointmentTimeOnly,
  }).toString();

  // Redirect to the update page with the query string
  setTimeout(() => {
    window.location.href = `/pages/updateAppointment.html?${queryString}`;
  }, 100);
}


// Search and Filter Listeners
document.getElementById("searchBar")?.addEventListener("input", handleFilterChange);
document.getElementById("appointmentFilter")?.addEventListener("change", handleFilterChange);

async function handleFilterChange() {
  const searchBarValue = document.getElementById("searchBar")?.value.trim() || "";
  const filterValue = document.getElementById("appointmentFilter")?.value || "future";
  currentDoctorName = searchBarValue || null;
  currentCondition = filterValue;
  await reloadAppointments();
}

async function reloadAppointments() {
  try {
    const condition = currentCondition === "allAppointments" ? null : currentCondition;
    const response = await filterAppointments(condition, currentDoctorName, token);
    currentAppointments = (response?.appointments || [])
      .filter(app => Number(app.patientId) === patientId);
    renderAppointments(currentAppointments);
  } catch (error) {
    console.error("Failed to load appointments:", error);
    alert("An error occurred while loading appointments.");
  }
}

async function handleCancelAppointment(appointment) {
  if (!window.confirm("Cancel this appointment?")) return;
  const result = await cancelAppointment(appointment.id, token);
  if (!result.success) {
    alert(result.message || "Unable to cancel this appointment.");
    return;
  }
  alert(result.message || "Appointment cancelled successfully.");
  await reloadAppointments();
}

