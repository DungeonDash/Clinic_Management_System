// appointmentRow.js
export function getAppointments(appointment) {
  const row = document.createElement("tr");
  [appointment.patientName, appointment.doctorName, appointment.appointmentDate,
    appointment.appointmentTimeOnly].forEach(value => {
    const cell = document.createElement("td");
    cell.textContent = value ?? "";
    row.appendChild(cell);
  });

  const action = document.createElement("td");
  if (Number(appointment.status) === 0) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = "Edit";
    button.addEventListener("click", () => {
      const query = new URLSearchParams({
        appointmentId: appointment.id,
        patientId: appointment.patientId,
        patientName: appointment.patientName || "You",
        doctorName: appointment.doctorName || "",
        doctorId: appointment.doctorId,
        appointmentDate: appointment.appointmentDate,
        appointmentTime: appointment.appointmentTimeOnly
      }).toString();
      window.location.href = `/pages/updateAppointment.html?${query}`;
    });
    action.appendChild(button);
  } else {
    action.textContent = "-";
  }
  row.appendChild(action);
  return row;
}
