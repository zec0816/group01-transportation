// Operations dashboard: key figures for a period, and the CSV/PDF export (UC-30).
const period = document.getElementById("period");
period.from.value = Admin.today(-30);
period.to.value = Admin.today();
if (Admin.requireLogin()) loadDashboard();
period.addEventListener("submit", (e) => { e.preventDefault(); loadDashboard(); });

async function loadDashboard() {
  const stats = document.getElementById("stats");
  const routes = document.getElementById("routes");
  const stat = (label, value, note, icon, color) => `
    <div class="col-sm-6 col-xl-4"><div class="card stat-card h-100"><div class="card-body d-flex justify-content-between align-items-center">
      <div><div class="stat-value">${value}</div><div class="stat-label">${label}</div><div class="small text-muted">${note}</div></div>
      <div class="stat-icon bg-${color}-subtle text-${color}"><i class="bi ${icon}"></i></div></div></div></div>`;
  const money = (v) => "RM " + Number(v).toLocaleString("en-MY", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  try {
    const d = await Admin.api("/analytics/dashboard", { params: Admin.formValues(period) });
    stats.innerHTML = [
      stat("Seats filled", d.seatsFilledPercent.toFixed(1) + "%", `${d.seatsSold} of ${d.seatsOffered} seats`, "bi-people", "primary"),
      stat("Net revenue", d.payments ? money(d.payments.net) : "Not available",
        d.payments ? `${money(d.payments.refunded)} refunded` : "Needs the payment module", "bi-cash-stack", "success"),
      stat("Trip cancellation rate", d.cancellationRatePercent.toFixed(1) + "%", `${d.cancelledTrips} of ${d.trips} trips`, "bi-x-circle", "danger"),
      stat("Trips delayed", d.delayedTrips, "not counting cancelled trips", "bi-clock-history", "warning"),
      stat("Average rating", d.averageRating === null ? "-" : d.averageRating.toFixed(1) + " / 10", `${d.reviews} review(s)`, "bi-star", "info"),
      stat("Unresolved complaints", d.unresolvedComplaints, "open or in progress now", "bi-exclamation-diamond", "secondary"),
    ].join("");
    routes.innerHTML = d.routes.length ? d.routes.map((r) => `<tr><td class="fw-semibold">${Admin.esc(r.route)}</td><td>${r.trips}</td>
        <td>${r.seatsSold}</td><td>${r.seatsOffered}</td>
        <td style="min-width: 180px"><div class="d-flex align-items-center gap-2">${r.filledPercent.toFixed(1)}%
          <div class="progress flex-grow-1" style="height: 8px"><div class="progress-bar" style="width: ${r.filledPercent}%"></div></div></div></td></tr>`).join("")
      : Admin.emptyRow(5, "No trips in this period.");
  } catch (e) {
    stats.innerHTML = "";
    routes.innerHTML = Admin.emptyRow(5, Admin.esc(e.message));
  }
}

async function exportReport(format) {
  const params = new URLSearchParams({ ...Admin.formValues(period), format, key: Admin.key });
  try {
    const res = await fetch(`${API_BASE_URL}/analytics/report?${params}`);
    if (!res.ok) throw new Error((await res.json()).message);
    const link = document.createElement("a");
    link.href = URL.createObjectURL(await res.blob());
    link.download = `operations-report.${format.toLowerCase()}`;
    link.click();
    URL.revokeObjectURL(link.href);
  } catch (e) { Admin.error(e); }
}
