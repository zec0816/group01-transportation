// Recurring timetables: list, create, generate trips (with skipped-date report), deactivate, delete.
const DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
const lookups = { routes: [], buses: [], drivers: [] };
let timetables = [];
let current = null;

if (Admin.requireLogin()) init();

async function init() {
  document.getElementById("days").innerHTML = DAYS.map((d) => `
    <div class="form-check"><input class="form-check-input" type="checkbox" value="${d}" id="day-${d}">
      <label class="form-check-label" for="day-${d}">${d.slice(0, 3)}</label></div>`).join("");
  try {
    [lookups.routes, lookups.buses, lookups.drivers] = await Promise.all([
      Admin.list("/route/viewall"), Admin.list("/Bus/viewAllBus"), Admin.list("/drivers")]);
  } catch (e) { Admin.error(e); }
  const label = { routes: Admin.routeName, buses: Admin.busName, drivers: (d) => d.fullName };
  const id = { routes: (r) => r.routeId, buses: (b) => b.busId, drivers: (d) => d.driverId };
  document.querySelectorAll("select[data-list]").forEach((s) =>
    Admin.fillSelect(s, lookups[s.dataset.list], id[s.dataset.list], label[s.dataset.list], "Choose…"));
  loadTimetables();
}

async function loadTimetables() {
  const body = document.getElementById("timetables");
  try {
    timetables = await Admin.list("/timetables");
    body.innerHTML = timetables.length ? timetables.map((t) => `<tr>
        <td>${t.timetableId}</td>
        <td class="fw-semibold">${Admin.esc(Admin.routeName(t.route))}</td>
        <td>${t.departureTime.slice(0, 5)}</td>
        <td>${DAYS.filter((d) => t.operatingDays.includes(d)).map((d) => `<span class="badge text-bg-light border">${d.slice(0, 3)}</span>`).join(" ")}</td>
        <td class="text-nowrap">${Admin.date(t.validFrom)} – ${Admin.date(t.validTo)}</td>
        <td>${Admin.esc(t.bus.plateNumber)}</td>
        <td>${Admin.esc(t.driver.fullName)}</td>
        <td>${t.active ? Admin.badge("ACTIVE") : Admin.badge("INACTIVE")}</td>
        <td class="actions">
          ${t.active ? `<button class="btn btn-sm btn-primary" onclick="openGenerate(${t.timetableId})"><i class="bi bi-lightning-charge"></i> Generate</button>
          <button class="btn btn-sm btn-outline-secondary" title="Deactivate" onclick="deactivate(${t.timetableId})"><i class="bi bi-pause-circle"></i></button>` : ""}
          <button class="btn btn-sm btn-outline-danger" title="Delete" onclick="removeTimetable(${t.timetableId})"><i class="bi bi-trash"></i></button>
        </td></tr>`).join("")
      : Admin.emptyRow(9, "No timetables yet.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(9, Admin.esc(e.message));
  }
}

function openCreate() {
  document.getElementById("create-form").reset();
  Admin.modal("create-modal").show();
}

document.getElementById("create-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  ["routeId", "busId", "driverId"].forEach((k) => (data[k] = Number(data[k])));
  data.operatingDays = [...document.querySelectorAll("#days input:checked")].map((c) => c.value);
  if (!data.operatingDays.length) { Admin.error("Pick at least one operating day"); return; }
  Admin.busy(document.getElementById("create-save"), async () => {
    try {
      const t = await Admin.api("/timetables", { method: "POST", body: data });
      Admin.toast(`Timetable #${t.timetableId} created. Use Generate to create its trips.`);
      Admin.modal("create-modal").hide();
      loadTimetables();
    } catch (err) { Admin.error(err); }
  });
});

function openGenerate(id) {
  current = timetables.find((t) => t.timetableId === id);
  const form = document.getElementById("generate-form");
  const today = Admin.today();
  form.from.value = current.validFrom > today ? current.validFrom : today;
  form.to.value = current.validTo;
  document.getElementById("generate-title").textContent = `Generate trips · ${Admin.routeName(current.route)} at ${current.departureTime.slice(0, 5)}`;
  document.getElementById("generate-result").innerHTML = "";
  Admin.modal("generate-modal").show();
}

document.getElementById("generate-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const out = document.getElementById("generate-result");
  Admin.busy(document.getElementById("generate-save"), async () => {
    try {
      const r = await Admin.api(`/timetables/${current.timetableId}/generate`, { method: "POST",
        params: { from: e.target.from.value, to: e.target.to.value } });
      out.innerHTML = `
        <div class="d-flex gap-2 mb-3">
          <span class="badge text-bg-success fs-6">${r.createdCount} created</span>
          <span class="badge text-bg-${r.skippedCount ? "warning" : "secondary"} fs-6">${r.skippedCount} skipped</span></div>
        <table class="table table-sm">
          <thead><tr><th>Date</th><th>Result</th></tr></thead>
          <tbody>
            ${r.created.map((c) => `<tr><td class="text-nowrap">${Admin.dateTime(c.departureTime)}</td>
              <td class="text-success"><i class="bi bi-check-circle me-1"></i>Trip #${c.tripId} created</td></tr>`).join("")}
            ${r.skipped.map((s) => {
              const done = s.reasons.length === 1 && /already generated/.test(s.reasons[0]);
              return `<tr><td class="text-nowrap">${Admin.date(s.date)}</td>
                <td class="${done ? "text-muted" : "text-danger"}"><ul class="reason-list">${s.reasons.map((x) => `<li>${Admin.esc(x)}</li>`).join("")}</ul></td></tr>`;
            }).join("")}
            ${!r.createdCount && !r.skippedCount ? `<tr><td colspan="2" class="text-muted">No operating days in this range.</td></tr>` : ""}
          </tbody>
        </table>`;
    } catch (err) { out.innerHTML = `<div class="alert alert-danger">${Admin.esc(err.message)}</div>`; }
  });
});

async function deactivate(id) {
  if (!confirm("Deactivate this timetable? Trips already generated are kept.")) return;
  try {
    await Admin.api(`/timetables/${id}/deactivate`, { method: "PUT" });
    Admin.toast("Timetable deactivated");
    loadTimetables();
  } catch (e) { Admin.error(e); }
}

async function removeTimetable(id) {
  if (!confirm(`Delete timetable #${id}?`)) return;
  try {
    await Admin.api(`/timetables/${id}`, { method: "DELETE" });
    Admin.toast("Timetable deleted");
    loadTimetables();
  } catch (e) { Admin.error(e); }
}
