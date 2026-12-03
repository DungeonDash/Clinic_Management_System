function selectRole(role) {
  if (role === "patient") {
    setRole("patient");
    window.location.href = "/pages/patientDashboard.html";
    return;
  }
  if (role === "loggedPatient") {
    setRole("loggedPatient");
    window.location.href = "/pages/loggedPatientDashboard.html";
    return;
  }
  const token = localStorage.getItem("token");
  if (role === "admin" && token) {
    setRole("admin");
    window.location.href = `/adminDashboard/${encodeURIComponent(token)}`;
  } else if (role === "doctor" && token) {
    setRole("doctor");
    window.location.href = `/doctorDashboard/${encodeURIComponent(token)}`;
  }
}

function renderContent() {
  const role = getRole();
  const path = window.location.pathname;
  const publicPaths = ["/", "/index.html", "/pages/patientDashboard.html"];
  if (!role && !publicPaths.includes(path)) {
    window.location.href = "/";
    return;
  }
  if ((role === "admin" || role === "doctor" || role === "loggedPatient") && !localStorage.getItem("token")) {
    clearRole();
    window.location.href = "/";
  }
}

window.selectRole = selectRole;
window.renderContent = renderContent;
