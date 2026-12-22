// Buses: fleet list, add/edit (seat layout, documents), delete, compliance check.
let buses = [];
let layouts = [];
let checkBusId = null;

if (Admin.requireLogin()) init();

async function init() {
  layouts = await Admin.list("/seat-layouts").catch((e) => { Admin.error(e); return []; });
  Admin.fillSelect(document.querySelector('[name="seatLayoutId"]'), layouts, (l) => l.layoutId,
    (l) => `${l.name} (${l.totalSeats} seats)`, "Choose a template");
  loadBuses();
}

async function loadBuses() {
  const body = document.getElementById("buses");
  try {
    buses = await Admin.list("/Bus/viewAllBus");
    body.innerHTML = buses.length ? buses.map((b) => `<tr>
        <td class="fw-semibold">${Admin.esc(b.plateNumber || "-")}</td>
        <td>${Admin.esc(b.busName || "-")}</td>
        <td>${Admin.esc(b.busType || "-")}</td>
        <td>${Admin.esc(b.seatLayout?.name || "-")}</td>
        <td>${b.seats ?? "-"}</td>
        <td>${Admin.badge(b.status)}</td>
        <td>${Admin.expiry(b.roadTaxExpiry)}</td>
        <td>${Admin.expiry(b.permitExpiry)}</td>
        <td>${b.nextServiceDue ? Admin.expiry(b.nextServiceDue) : "-"}</td>
        <td class="actions">
          <button class="btn btn-sm btn-outline-primary" title="Compliance check" onclick="openCheck(${b.busId})"><i class="bi bi-shield-check"></i></button>
          <button class="btn btn-sm btn-outline-secondary" title="Edit" onclick="openBus(${b.busId})"><i class="bi bi-pencil"></i></button>
          <button class="btn btn-sm btn-outline-danger" title="Delete" onclick="deleteBus(${b.busId})"><i class="bi bi-trash"></i></button>
        </td></tr>`).join("")
      : Admin.emptyRow(10, "No buses yet. Add the first one.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(10, Admin.esc(e.message));
  }
}

function openBus(id) {
  const bus = buses.find((b) => b.busId === id);
  const form = document.getElementById("bus-form");
  Admin.fillForm(form, bus && { ...bus, seatLayoutId: bus.seatLayout?.layoutId });
  document.getElementById("bus-title").textContent = bus ? `Edit bus ${bus.plateNumber}` : "Add bus";
  Admin.modal("bus-modal").show();
}

document.getElementById("bus-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  if (data.seatLayoutId) data.seatLayoutId = Number(data.seatLayoutId);

  Admin.busy(document.getElementById("bus-save"), async () => {
    try {
      if (data.busId) {
        const current = buses.find((b) => b.busId === Number(data.busId));
        // only send the layout when it changes (a bus with upcoming trips cannot change seats)
        if (current?.seatLayout?.layoutId === data.seatLayoutId) delete data.seatLayoutId;
        await Admin.api("/Bus/update", { method: "PUT", body: { ...data, busId: Number(data.busId) } });
        Admin.toast("Bus updated");
      } else {
        await Admin.api("/Bus/add", { method: "POST", body: data });
        Admin.toast("Bus added");
      }
      Admin.modal("bus-modal").hide();
      loadBuses();
    } catch (err) { Admin.error(err); }
  });
});

async function deleteBus(id) {
  if (!confirm(`Delete bus #${id}?`)) return;
  try {
    await Admin.api(`/Bus/delete/${id}`, { method: "DELETE" });
    Admin.toast("Bus deleted");
    loadBuses();
  } catch (e) { Admin.error(e); }
}

function openCheck(id) {
  checkBusId = id;
  document.getElementById("check-date").value = Admin.today();
  document.getElementById("check-result").innerHTML = "";
  Admin.modal("check-modal").show();
  runCheck();
}

async function runCheck() {
  const out = document.getElementById("check-result");
  try {
    const r = await Admin.api(`/fleet/buses/${checkBusId}/compliance`, { params: { date: document.getElementById("check-date").value } });
    out.innerHTML = r.operable
      ? `<div class="alert alert-success mb-0"><i class="bi bi-check-circle me-1"></i>${Admin.esc(r.name)} can operate on ${Admin.date(r.date)}.</div>`
      : `<div class="alert alert-danger mb-0"><strong>${Admin.esc(r.name)} is blocked on ${Admin.date(r.date)}:</strong>
          <ul class="reason-list">${r.issues.map((i) => `<li>${Admin.esc(i)}</li>`).join("")}</ul></div>`;
  } catch (e) { out.innerHTML = `<div class="alert alert-danger mb-0">${Admin.esc(e.message)}</div>`; }
}
