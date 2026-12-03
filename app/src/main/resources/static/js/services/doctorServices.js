import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = `${API_BASE_URL}/doctor`;
const parseResponse = async (response) => {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || `Request failed (${response.status})`);
  return data;
};

export async function getDoctors() {
  try {
    const data = await parseResponse(await fetch(DOCTOR_API));
    return data.doctors || [];
  } catch (error) {
    console.error("getDoctors failed:", error);
    return [];
  }
}

export async function deleteDoctor(id, token) {
  try {
    const data = await parseResponse(await fetch(`${DOCTOR_API}/${encodeURIComponent(id)}/${encodeURIComponent(token)}`, {
      method: "DELETE"
    }));
    return { success: true, message: data.message || "Doctor deleted successfully" };
  } catch (error) {
    console.error("deleteDoctor failed:", error);
    return { success: false, message: error.message };
  }
}

export async function saveDoctor(doctor, token) {
  try {
    const data = await parseResponse(await fetch(`${DOCTOR_API}/${encodeURIComponent(token)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    }));
    return { success: true, message: data.message || "Doctor saved successfully" };
  } catch (error) {
    console.error("saveDoctor failed:", error);
    return { success: false, message: error.message };
  }
}

export async function updateDoctor(doctor, token) {
  try {
    const data = await parseResponse(await fetch(`${DOCTOR_API}/${encodeURIComponent(token)}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    }));
    return { success: true, message: data.message || "Doctor updated successfully" };
  } catch (error) {
    console.error("updateDoctor failed:", error);
    return { success: false, message: error.message };
  }
}

export async function filterDoctors(name, time, specialty) {
  const params = [name, time, specialty].map(value => encodeURIComponent(value || "null"));
  try {
    const data = await parseResponse(await fetch(`${DOCTOR_API}/filter/${params.join("/")}`));
    return { doctors: data.doctors || [] };
  } catch (error) {
    console.error("filterDoctors failed:", error);
    return { doctors: [], message: error.message };
  }
}


export async function getDoctorProfile(token) {
  const data = await parseResponse(await fetch(`${DOCTOR_API}/profile/${encodeURIComponent(token)}`));
  return data.doctor;
}

export async function updateDoctorProfile(profile, token) {
  const data = await parseResponse(await fetch(`${DOCTOR_API}/profile/${encodeURIComponent(token)}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(profile)
  }));
  return data;
}

export async function updateDoctorAvailability(availableTimes, token) {
  const data = await parseResponse(await fetch(`${DOCTOR_API}/availability/${encodeURIComponent(token)}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ availableTimes })
  }));
  return data;
}

export async function getDoctorAvailability(doctorId, date, token) {
  const path = ["availability", "patient", doctorId, date, token]
    .map(value => encodeURIComponent(value)).join("/");
  const data = await parseResponse(await fetch(`${DOCTOR_API}/${path}`));
  return data.availableTimes || [];
}
