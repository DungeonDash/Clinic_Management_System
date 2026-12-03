function renderFooter() {
  const footer = document.getElementById("footer");
  if (!footer) return;
  footer.innerHTML = `
    <footer class="footer">
      <div class="footer-container">
        <div class="footer-logo">
          <img src="/assets/images/logo/logo.png" alt="Smart Clinic logo">
          <p>© ${new Date().getFullYear()} Smart Clinic Management System.</p>
        </div>
        <div class="footer-links">
          <div class="footer-column"><h4>Clinic</h4><a href="/">Home</a></div>
          <div class="footer-column"><h4>Account</h4><a href="/pages/patientDashboard.html">Patient portal</a></div>
          <div class="footer-column"><h4>Support</h4><span>Contact your clinic administrator</span></div>
        </div>
      </div>
    </footer>`;
}

document.addEventListener("DOMContentLoaded", renderFooter);
