import { API_BASE_URL } from "../config/config.js";
import { openModal } from "../components/modals.js";

window.openModal = openModal;

window.addEventListener("DOMContentLoaded", () => {
  document.getElementById("adminLogin")?.addEventListener("click", () => openModal("adminLogin"));
  document.getElementById("doctorLogin")?.addEventListener("click", () => openModal("doctorLogin"));
  document.getElementById("patientAccess")?.addEventListener("click", () => window.selectRole?.("patient"));
});

window.adminLoginHandler = async function () {
  const username = document.getElementById("username")?.value.trim();
  const password = document.getElementById("password")?.value;
  try {
    const response = await fetch(`${API_BASE_URL}/admin`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || "Invalid admin credentials");
    localStorage.setItem("token", data.token);
    localStorage.setItem("userRole", "admin");
    window.location.href = `/adminDashboard/${encodeURIComponent(data.token)}`;
  } catch (error) {
    alert(error.message || "Unable to log in as admin");
  }
};

window.doctorLoginHandler = async function () {
  const email = document.getElementById("email")?.value.trim();
  const password = document.getElementById("password")?.value;
  try {
    const response = await fetch(`${API_BASE_URL}/doctor/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || "Invalid doctor credentials");
    localStorage.setItem("token", data.token);
    localStorage.setItem("userRole", "doctor");
    window.location.href = `/doctorDashboard/${encodeURIComponent(data.token)}`;
  } catch (error) {
    alert(error.message || "Unable to log in as doctor");
  }
};
