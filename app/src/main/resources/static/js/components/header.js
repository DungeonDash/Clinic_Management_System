function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");
  if ((["admin", "doctor", "loggedPatient"].includes(role)) && !token) {
    localStorage.removeItem("userRole");
    window.location.href = "/";
    return;
  }

  let nav = "";
  if (role === "admin") {
    nav = '<button id="addDocBtn" class="adminBtn" type="button">Add Doctor</button><button class="adminBtn" type="button" onclick="logout()">Logout</button>';
  } else if (role === "doctor") {
    nav = `<a class="adminBtn" href="/doctorDashboard/${encodeURIComponent(token)}">Dashboard</a><button class="adminBtn" type="button" onclick="logout()">Logout</button>`;
  } else if (role === "patient") {
    nav = '<button id="patientLogin" class="adminBtn" type="button">Login</button><button id="patientSignup" class="adminBtn" type="button">Sign Up</button>';
  } else if (role === "loggedPatient") {
    nav = '<a class="adminBtn" href="/pages/loggedPatientDashboard.html">Home</a><a class="adminBtn" href="/pages/patientAppointments.html">Appointments</a><button class="adminBtn" type="button" onclick="logoutPatient()">Logout</button>';
  }

  headerDiv.innerHTML = `
    <header class="header">
      <a class="logo-section" href="/" aria-label="Smart Clinic home">
        <img src="/assets/images/logo/logo.png" alt="Smart Clinic logo" class="logo-img">
        <span class="logo-title">Smart Clinic</span>
      </a>
      <nav>${nav}</nav>
    </header>`;

  document.getElementById("patientLogin")?.addEventListener("click", () => window.openModal?.("patientLogin"));
  document.getElementById("patientSignup")?.addEventListener("click", () => window.openModal?.("patientSignup"));
}

async function logout() {
  const token = localStorage.getItem("token");
  try {
    if (token) {
      await fetch(`/auth/logout/${encodeURIComponent(token)}`, { method: "POST" });
    }
  } catch (error) {
    console.warn("Server logout could not be confirmed:", error);
  } finally {
    localStorage.removeItem("token");
    localStorage.removeItem("userRole");
    window.location.href = "/";
  }
}

function logoutPatient() {
  logout();
}

window.renderHeader = renderHeader;
window.logout = logout;
window.logoutPatient = logoutPatient;
document.addEventListener("DOMContentLoaded", renderHeader);
