// appointmentRecordService.js
import { API_BASE_URL } from "../config/config.js";
const APPOINTMENT_API = `${API_BASE_URL}/appointments`;


//This is for the doctor to get all the patient Appointments
export async function getAllAppointments(date, patientName, token) {
  const path = [date, patientName, token].map(value => encodeURIComponent(value)).join("/");
  const response = await fetch(`${APPOINTMENT_API}/${path}`);
  if (!response.ok) {
    throw new Error("Failed to fetch appointments");
  }

  return await response.json();
}

export async function bookAppointment(appointment, token) {
  try {
    const response = await fetch(`${APPOINTMENT_API}/${token}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(appointment)
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || "Something went wrong"
    };
  } catch (error) {
    console.error("Error while booking appointment:", error);
    return {
      success: false,
      message: "Network error. Please try again later."
    };
  }
}

export async function updateAppointment(appointment, token) {
  try {
    const response = await fetch(`${APPOINTMENT_API}/${token}`, {
      method: "PUT",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(appointment)
    });

    const data = await response.json();
    return {
      success: response.ok,
      message: data.message || "Something went wrong"
    };
  } catch (error) {
    console.error("Error while booking appointment:", error);
    return {
      success: false,
      message: "Network error. Please try again later."
    };
  }
}


// Fetch the authenticated patient's appointments for the legacy appointment-record page.
export async function getAppointmentRecord() {
  const { getPatientData, getPatientAppointments } = await import("./patientServices.js");
  const token = localStorage.getItem("token");
  if (!token) return [];
  const patient = await getPatientData(token);
  if (!patient) return [];
  return (await getPatientAppointments(patient.id, token, "patient")) || [];
}

export async function cancelAppointment(appointmentId, token) {
  try {
    const response = await fetch(`${APPOINTMENT_API}/${encodeURIComponent(appointmentId)}/${encodeURIComponent(token)}`, {
      method: "DELETE"
    });
    const data = await response.json().catch(() => ({}));
    return { success: response.ok, message: data.message || `Request failed (${response.status})` };
  } catch (error) {
    console.error("Error cancelling appointment:", error);
    return { success: false, message: "Network error. Please try again later." };
  }
}
