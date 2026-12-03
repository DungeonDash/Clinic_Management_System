// prescriptionServices.js
import { API_BASE_URL } from "../config/config.js";

const PRESCRIPTION_API = `${API_BASE_URL}/prescription`;

async function readResponse(response) {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || `Request failed (${response.status})`);
  return data;
}

export async function savePrescription(prescription, token) {
  try {
    const data = await readResponse(await fetch(`${PRESCRIPTION_API}/${encodeURIComponent(token)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(prescription)
    }));
    return { success: true, message: data.message || "Prescription saved successfully" };
  } catch (error) {
    console.error("savePrescription failed:", error);
    return { success: false, message: error.message };
  }
}

export async function getPrescription(appointmentId, token) {
  const data = await readResponse(await fetch(`${PRESCRIPTION_API}/${encodeURIComponent(appointmentId)}/${encodeURIComponent(token)}`));
  return data;
}
