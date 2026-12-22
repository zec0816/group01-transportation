// Maintenance & alerts: expiry alerts, trips at risk, workshop records, document updates.
let buses = [];
let records = [];
let currentRecord = null;

if (Admin.requireLogin()) init();

async function init() {
  try { buses = await Admin.list("/Bus/viewAllBus"); } catch (e) { Admin.error(e); }
  document.querySelectorAll("select[data-buses]").forEach((s) =>
    Admin.fillSelect(s, buses, (b) => b.busId, Admin.busName, "Choose a bus"));
  Admin.fillSelect(document.getElementById("history-bus"), buses, (b) => b.busId, Admin.busName,
    buses.length ? null : "No buses");
  // remember the selected bus so the history does not reset to the first bus when coming back
  const saved = sessionStorage.getItem("maintenanceBus");
  if (saved && buses.some((b) => String(b.busId) === saved)) document.getElementById("history-bus").value = saved;
  document.getElementById("alert-window").onchange = loadAlerts;
  document.getElementById("history-bus").onchange = loadHistory;
  refresh();
}

function refresh() {
  loadAlerts();
  loadAtRisk();
  loadHistory();
}

async function loadAlerts() {
  const body = document.getElementById("alerts");
  try {
    const alerts = await Admin.list("/fleet/alerts", { withinDays: document.getElementById("alert-window").value });
    body.innerHTML = alerts.length ? alerts.map((a) => `<tr>
        <td><i class="bi ${a.subject === "BUS" ? "bi-bus-front" : "bi-person-badge"} me-1 text-muted"></i>${Admin.esc(a.name)}</td>
        <td>${a.item.replace("_", " ")}</td>
        <td>${Admin.date(a.dueDate)}</td>
        <td>${a.daysLeft}</td>
        <td>${Admin.badge(a.severity)}</td></tr>`).join("")
      : Admin.emptyRow(5, "Nothing expires in this window.");
  } catch (e) { body.innerHTML = Admin.emptyRow(5, Admin.esc(e.message)); }
}

async function loadAtRisk() {
  const body = document.getElementById("at-risk");
  try {
    const trips = await Admin.list("/trips/at-risk", { days: 14 });
    body.innerHTML = trips.length ? trips.map((t) => `<tr>
        <td>#${t.tripId}<div class="small text-muted">${Admin.esc(t.route)}</div></td>
        <td>${Admin.dateTime(t.departureTime)}</td>
        <td>${Admin.esc(t.plateNumber)}</td>
        <td class="small text-danger"><ul class="reason-list">${t.issues.map((i) => `<li>${Admin.esc(i)}</li>`).join("")}</ul></td></tr>`).join("")
      : Admin.emptyRow(4, "All upcoming trips are fine.");
  } catch (e) { body.innerHTML = Admin.emptyRow(4, Admin.esc(e.message)); }
}

async function loadHistory() {
  const body = document.getElementById("history");
  const busId = document.getElementById("history-bus").value;
  if (busId) sessionStorage.setItem("maintenanceBus", busId);
  if (!busId) { body.innerHTML = Admin.emptyRow(9, "Add a bus first."); return; }
  try {
    records = await Admin.list(`/fleet/buses/${busId}/maintenance`);
    body.innerHTML = records.length ? records.map((r) => `<tr>
        <td>${r.recordId}</td>
        <td>${r.maintenanceType.replace("_", " ")}</td>
        <td>${Admin.esc(r.description || "-")}</td>
        <td>${Admin.date(r.startDate)}</td>
        <td>${Admin.date(r.expectedEndDate)}</td>
        <td>${Admin.date(r.completedDate)}</td>
        <td>${r.cost != null ? Number(r.cost).toFixed(2) : "-"}</td>
        <td>${r.open ? Admin.badge("OPEN") : Admin.badge("DONE")}</td>
        <td class="actions">${r.open ? `<button class="btn btn-sm btn-success" onclick="openComplete(${r.recordId})">Complete</button>` : ""}</td></tr>`).join("")
      : Admin.emptyRow(9, "No maintenance recorded for this bus.");
  } catch (e) { body.innerHTML = Admin.emptyRow(9, Admin.esc(e.message)); }
}

// ---------- workshop ----------
function openWorkshop() {
  const form = document.getElementById("workshop-form");
  form.reset();
  form.busId.value = document.getElementById("history-bus").value;
  form.startDate.value = Admin.today();
  Admin.modal("workshop-modal").show();
}

document.getElementById("workshop-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  data.busId = Number(data.busId);
  Admin.busy(document.getElementById("workshop-save"), async () => {
    try {
      const res = await Admin.api("/fleet/maintenance", { method: "POST", body: data });
      const n = res.tripsNeedingReassignment.length;
      Admin.toast(n ? `Recorded. ${n} upcoming trip(s) now need another bus (see Trips at risk).` : "Recorded. No upcoming trips affected.",
        n ? "warning" : "success");
      Admin.modal("workshop-modal").hide();
      document.getElementById("history-bus").value = data.busId;
      refresh();
    } catch (err) { Admin.error(err); }
  });
});

// ---------- complete ----------
function openComplete(id) {
  currentRecord = records.find((r) => r.recordId === id);
  const form = document.getElementById("complete-form");
  form.reset();
  // cannot complete before the workshop visit started
  const today = Admin.today();
  form.completedDate.value = currentRecord.startDate > today ? currentRecord.startDate : today;
  form.completedDate.min = currentRecord.startDate;
  document.getElementById("complete-title").textContent = `Complete record #${id}`;
  Admin.modal("complete-modal").show();
}

document.getElementById("complete-form").addEventListener("submit", (e) => {
  e.preventDefault();
  Admin.busy(document.getElementById("complete-save"), async () => {
    try {
      await Admin.api(`/fleet/maintenance/${currentRecord.recordId}/complete`, { method: "PUT", body: Admin.formValues(e.target) });
      Admin.toast("Maintenance completed. The bus is back in service.");
      Admin.modal("complete-modal").hide();
      refresh();
    } catch (err) { Admin.error(err); }
  });
});

// ---------- documents ----------
function openDocs() {
  const form = document.getElementById("docs-form");
  form.reset();
  form.busId.value = document.getElementById("history-bus").value;
  Admin.modal("docs-modal").show();
}

document.getElementById("docs-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const { busId, ...dates } = Admin.formValues(e.target);
  if (!Object.keys(dates).length) { Admin.error("Fill in at least one date"); return; }
  Admin.busy(document.getElementById("docs-save"), async () => {
    try {
      const bus = await Admin.api(`/fleet/buses/${busId}/documents`, { method: "PUT", body: dates });
      Admin.toast(`Documents of ${bus.plateNumber} updated`);
      Admin.modal("docs-modal").hide();
      refresh();
    } catch (err) { Admin.error(err); }
  });
});
