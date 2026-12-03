import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { openModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";

const content = () => document.getElementById("content");

window.adminAddDoctor = async function () {
  const token = localStorage.getItem("token");
  if (!token) return alert("Please log in again.");

  const availableTimes = [...document.querySelectorAll('input[name="availability"]:checked')]
    .map(input => input.value);
  const doctor = {
    name: document.getElementById("doctorName")?.value.trim(),
    specialty: document.getElementById("specialization")?.value,
    email: document.getElementById("doctorEmail")?.value.trim(),
    password: document.getElementById("doctorPassword")?.value,
    phone: document.getElementById("doctorPhone")?.value.trim(),
    availableTimes
  };

  const result = await saveDoctor(doctor, token);
  alert(result.message);
  if (result.success) {
    document.getElementById("modal").style.display = "none";
    await loadDoctorCards();
  }
};

async function renderDoctorCards(doctors) {
  const container = content();
  if (!container) return;
  container.replaceChildren();
  if (!doctors.length) {
    container.textContent = "No doctors found with the given filters.";
    return;
  }
  for (const doctor of doctors) container.appendChild(createDoctorCard(doctor));
}

async function loadDoctorCards() {
  await renderDoctorCards(await getDoctors());
}

async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar")?.value.trim() || null;
  const time = document.getElementById("filterTime")?.value || null;
  const specialty = document.getElementById("filterSpecialty")?.value || null;
  const result = await filterDoctors(name, time, specialty);
  await renderDoctorCards(result.doctors || []);
}

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("addDocBtn")?.addEventListener("click", () => openModal("addDoctor"));
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
  loadDoctorCards();
});
