// Routes & stops: list, add, edit (route + stops), delete.
let routes = [];
if (Admin.requireLogin()) loadRoutes();

async function loadRoutes() {
  const body = document.getElementById("routes");
  try {
    routes = await Admin.list("/route/viewall");
    body.innerHTML = routes.length ? routes.map((r) => `<tr>
        <td>${r.routeId}</td>
        <td class="fw-semibold">${Admin.esc(Admin.routeName(r))}</td>
        <td>${r.distance ?? "-"} km</td>
        <td>${r.durationMinutes ? `${Math.floor(r.durationMinutes / 60)}h ${r.durationMinutes % 60}m` : `<span class="text-danger small">not set</span>`}</td>
        <td>${(r.stops || []).map((s) => `<span class="badge text-bg-light border me-1">${s.stopOrder}. ${Admin.esc(s.stopName)}</span>`).join("") || `<span class="text-muted">-</span>`}</td>
        <td class="actions">
          <button class="btn btn-sm btn-outline-secondary" onclick="openRoute(${r.routeId})"><i class="bi bi-pencil"></i></button>
          <button class="btn btn-sm btn-outline-danger" onclick="deleteRoute(${r.routeId})"><i class="bi bi-trash"></i></button>
        </td></tr>`).join("")
      : Admin.emptyRow(6, "No routes yet. Add the first one.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(6, Admin.esc(e.message));
  }
}

function addStopRow(stop = {}) {
  const row = document.createElement("div");
  row.className = "stop-row";
  row.innerHTML = `
    <input class="form-control form-control-sm" data-f="stopName" required placeholder="e.g. Ipoh" value="${Admin.esc(stop.stopName || "")}">
    <input class="form-control form-control-sm" data-f="kmFromOrigin" type="number" min="1" value="${stop.kmFromOrigin ?? ""}">
    <input class="form-control form-control-sm" data-f="minutesFromOrigin" type="number" min="1" value="${stop.minutesFromOrigin ?? ""}">
    <button type="button" class="btn btn-sm btn-outline-danger"><i class="bi bi-x"></i></button>`;
  row.querySelector("button").onclick = () => row.remove();
  document.getElementById("stops").appendChild(row);
}

function readStops() {
  return [...document.querySelectorAll("#stops .stop-row")].map((row, i) => {
    const stop = { stopOrder: i + 1 };
    row.querySelectorAll("input").forEach((input) => {
      if (input.value !== "") stop[input.dataset.f] = input.type === "number" ? Number(input.value) : input.value;
    });
    return stop;
  });
}

function openRoute(id) {
  const route = routes.find((r) => r.routeId === id);
  const form = document.getElementById("route-form");
  Admin.fillForm(form, route);
  document.getElementById("route-title").textContent = route ? `Edit route #${id}` : "Add route";
  document.getElementById("stops").innerHTML = "";
  (route?.stops || []).forEach(addStopRow);
  Admin.modal("route-modal").show();
}

document.getElementById("route-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  const stops = readStops();
  Admin.busy(document.getElementById("route-save"), async () => {
    try {
      if (data.routeId) {
        await Admin.api("/route/update", { method: "PUT", body: { ...data, routeId: Number(data.routeId) } });
        await Admin.api(`/route/${data.routeId}/stops`, { method: "PUT", body: stops });
        Admin.toast("Route updated");
      } else {
        await Admin.api("/route/add", { method: "POST", body: { ...data, stops } });
        Admin.toast("Route added");
      }
      Admin.modal("route-modal").hide();
      loadRoutes();
    } catch (err) { Admin.error(err); }
  });
});

async function deleteRoute(id) {
  if (!confirm(`Delete route #${id}?`)) return;
  try {
    await Admin.api(`/route/delete/${id}`, { method: "DELETE" });
    Admin.toast("Route deleted");
    loadRoutes();
  } catch (e) { Admin.error(e); }
}
