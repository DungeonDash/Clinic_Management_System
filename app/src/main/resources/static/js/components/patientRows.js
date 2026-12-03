export function createPatientRow(patient, appointmentId, doctorId, status = 0) {
  const row = document.createElement("tr");
  const idCell = document.createElement("td");
  idCell.textContent = patient.id;
  idCell.className = "patient-id";
  idCell.title = "Open patient record";
  idCell.addEventListener("click", () => {
    const query = new URLSearchParams({ id: patient.id, doctorId }).toString();
    window.location.href = `/pages/patientRecord.html?${query}`;
  });

  const nameCell = document.createElement("td");
  nameCell.textContent = patient.name || "";
  const phoneCell = document.createElement("td");
  phoneCell.textContent = patient.phone || "";
  const emailCell = document.createElement("td");
  emailCell.textContent = patient.email || "";
  const actionCell = document.createElement("td");
  const button = document.createElement("button");
  button.type = "button";
  const completed = Number(status) === 1;
  button.textContent = completed ? "View prescription" : "Add prescription";
  button.addEventListener("click", () => {
    const query = new URLSearchParams({
      appointmentId,
      patientName: patient.name || "",
      ...(completed ? { mode: "view" } : {})
    }).toString();
    window.location.href = `/pages/addPrescription.html?${query}`;
  });
  actionCell.appendChild(button);
  row.append(idCell, nameCell, phoneCell, emailCell, actionCell);
  return row;
}
