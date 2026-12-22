// Trips: filter/list, schedule, reassign, delay, cancel, depart, complete, seat map.
const lookups = { routes: [], buses: [], drivers: [] };
let trips = [];
let currentTrip = null;
let disruption = null; // "delay" | "cancel"

if (Admin.requireLogin()) init();

async function init() {
  try {
    [lookups.routes, lookups.buses, lookups.drivers] = await Promise.all([
      Admin.list("/route/viewall"), Admin.list("/Bus/viewAllBus"), Admin.list("/drivers")]);
  } catch (e) { Admin.error(e); }
  const label = { routes: Admin.routeName, buses: Admin.busName, drivers: (d) => `${d.fullName} (${d.licenceNumber})` };
  const id = { routes: (r) => r.routeId, buses: (b) => b.busId, drivers: (d) => d.driverId };
  document.querySelectorAll("select[data-list]").forEach((s) => {
    const kind = s.dataset.list;
    Admin.fillSelect(s, lookups[kind], id[kind], label[kind], "Choose…");
  });
  Admin.fillSelect(document.getElementById("filter-route"), lookups.routes, (r) => r.routeId, Admin.routeName, "All routes");
  loadTrips();
}

async function loadTrips() {
  const body = document.getElementById("trips");
  try {
    trips = await Admin.list("/trips", Admin.formValues(document.getElementById("filter-form")));
    body.innerHTML = trips.length ? trips.map(row).join("") : Admin.emptyRow(9, "No trips match. Schedule one or generate them from a timetable.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(9, Admin.esc(e.message));
  }
}

function row(t) {
  const upcoming = t.status === "SCHEDULED" || t.status === "DELAYED";
  const item = (icon, text, fn, cls = "") => `<li><a class="dropdown-item ${cls}" href="#" onclick="${fn}(${t.tripId});return false;">
    <i class="bi ${icon} me-2"></i>${text}</a></li>`;
  const delayNote = t.delayMinutes ? `<div class="small text-warning-emphasis">+${t.delayMinutes} min · ${Admin.esc(t.statusReason || "")}</div>` : "";
  const cancelNote = t.status === "CANCELLED" ? `<div class="small text-muted">${Admin.esc(t.statusReason || "")}</div>` : "";
  return `<tr>
    <td>${t.tripId}</td>
    <td>${Admin.dateTime(t.departureTime)}${delayNote}</td>
    <td>${Admin.dateTime(t.arrivalTime)}</td>
    <td>${Admin.esc(Admin.routeName(t.route))}${t.timetableId ? ` <span class="badge text-bg-light border" title="From timetable">TT${t.timetableId}</span>` : ""}</td>
    <td>${Admin.esc(t.bus.plateNumber)}</td>
    <td>${Admin.esc(t.driver.fullName)}</td>
    <td>${t.availableSeats} / ${t.totalSeats}</td>
    <td>${Admin.badge(t.status)}${cancelNote}</td>
    <td class="actions"><div class="dropdown">
      <button class="btn btn-sm btn-outline-secondary dropdown-toggle" data-bs-toggle="dropdown"
        data-bs-config='{"popperConfig":{"strategy":"fixed"}}'>Actions</button>
      <ul class="dropdown-menu dropdown-menu-end">
        ${item("bi-grid-3x3-gap", "Seat map", "showSeatMap")}
        ${upcoming ? item("bi-arrow-left-right", "Reassign bus / driver", "openAssign")
          + item("bi-hourglass-split", "Delay", "openDelay")
          + item("bi-box-arrow-right", "Mark departed", "markDeparted")
          + `<li><hr class="dropdown-divider"></li>` + item("bi-x-circle", "Cancel trip", "openCancel", "text-danger") : ""}
        ${t.status === "DEPARTED" ? item("bi-flag", "Mark completed", "markCompleted") : ""}
      </ul></div></td></tr>`;
}

document.getElementById("filter-form").addEventListener("submit", (e) => { e.preventDefault(); loadTrips(); });
function clearFilter() { document.getElementById("filter-form").reset(); loadTrips(); }

// ---------- schedule ----------
function openSchedule() {
  document.getElementById("schedule-form").reset();
  Admin.modal("schedule-modal").show();
}

document.getElementById("schedule-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  ["routeId", "busId", "driverId"].forEach((k) => (data[k] = Number(data[k])));
  Admin.busy(document.getElementById("schedule-save"), async () => {
    try {
      const trip = await Admin.api("/trips", { method: "POST", body: data });
      Admin.toast(`Trip #${trip.tripId} scheduled: arrives ${Admin.dateTime(trip.arrivalTime)}`);
      Admin.modal("schedule-modal").hide();
      loadTrips();
    } catch (err) { Admin.error(err); }
  });
});

// ---------- reassign ----------
function openAssign(id) {
  currentTrip = trips.find((t) => t.tripId === id);
  const form = document.getElementById("assign-form");
  form.busId.value = currentTrip.bus.busId;
  form.driverId.value = currentTrip.driver.driverId;
  document.getElementById("assign-title").textContent = `Reassign trip #${id}`;
  Admin.modal("assign-modal").show();
}

document.getElementById("assign-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const form = e.target;
  Admin.busy(document.getElementById("assign-save"), async () => {
    try {
      await Admin.api(`/trips/${currentTrip.tripId}/assignment`, { method: "PUT",
        body: { busId: Number(form.busId.value), driverId: Number(form.driverId.value) } });
      Admin.toast("Trip reassigned");
      Admin.modal("assign-modal").hide();
      loadTrips();
    } catch (err) { Admin.error(err); }
  });
});

// ---------- delay / cancel ----------
function openDisruption(id, kind) {
  currentTrip = trips.find((t) => t.tripId === id);
  disruption = kind;
  const form = document.getElementById("disrupt-form");
  form.reset();
  document.getElementById("minutes-group").hidden = kind !== "delay";
  form.minutes.required = kind === "delay";
  document.getElementById("disrupt-title").textContent =
    `${kind === "delay" ? "Delay" : "Cancel"} trip #${id} · ${Admin.routeName(currentTrip.route)}`;
  Admin.modal("disrupt-modal").show();
}
const openDelay = (id) => openDisruption(id, "delay");
const openCancel = (id) => openDisruption(id, "cancel");

document.getElementById("disrupt-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const body = Admin.formValues(e.target);
  Admin.busy(document.getElementById("disrupt-save"), async () => {
    try {
      const res = await Admin.api(`/trips/${currentTrip.tripId}/${disruption}`, { method: "PUT", body });
      Admin.toast(`Trip #${res.trip.tripId} ${res.trip.status.toLowerCase()}. ${res.passengersNotified} passenger(s) notified.`);
      Admin.modal("disrupt-modal").hide();
      loadTrips();
    } catch (err) { Admin.error(err); }
  });
});

// ---------- status ----------
async function setStatus(id, action, label) {
  try {
    await Admin.api(`/trips/${id}/${action}`, { method: "PUT" });
    Admin.toast(`Trip #${id} ${label}`);
    loadTrips();
  } catch (e) { Admin.error(e); }
}
const markDeparted = (id) => setStatus(id, "depart", "departed");
const markCompleted = (id) => setStatus(id, "complete", "completed");

// ---------- seat map ----------
async function showSeatMap(id) {
  const trip = trips.find((t) => t.tripId === id);
  document.getElementById("seat-title").textContent = `Seat map · trip #${id} · ${trip.bus.plateNumber}`;
  const body = document.getElementById("seat-body");
  body.innerHTML = `<div class="spinner-border"></div>`;
  Admin.modal("seat-modal").show();
  try {
    body.innerHTML = Admin.seatMap(await Admin.api(`/trips/${id}/seat-map`));
  } catch (e) { body.innerHTML = `<div class="alert alert-warning mb-0">${Admin.esc(e.message)}</div>`; }
}
