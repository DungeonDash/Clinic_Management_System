export function createPatientRecordRow(appointment) {
  const row = document.createElement("tr");
  const values = [appointment.appointmentDate, appointment.id, appointment.patientId];
  values.forEach(value => {
    const cell = document.createElement("td");
    cell.textContent = value ?? "";
    row.appendChild(cell);
  });
  const action = document.createElement("td");
  if (Number(appointment.status) === 1) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = "View prescription";
    button.addEventListener("click", () => {
      const query = new URLSearchParams({ mode: "view", appointmentId: appointment.id }).toString();
      window.location.href = `/pages/addPrescription.html?${query}`;
    });
    action.appendChild(button);
  } else {
    action.textContent = "-";
  }
  row.appendChild(action);
  return row;
}
