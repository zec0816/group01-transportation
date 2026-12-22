// Drivers: list, add/edit, delete, 14-day duty roster.
let drivers = [];
if (Admin.requireLogin()) loadDrivers();

async function loadDrivers() {
  const body = document.getElementById("drivers");
  try {
    drivers = await Admin.list("/drivers");
    body.innerHTML = drivers.length ? drivers.map((d) => `<tr>
        <td>${d.driverId}</td>
        <td class="fw-semibold">${Admin.esc(d.fullName)}</td>
        <td>${Admin.esc(d.licenceNumber)}</td>
        <td>${Admin.expiry(d.licenceExpiry)}</td>
        <td>${Admin.esc(d.phone || "-")}</td>
        <td>${Admin.badge(d.status)}</td>
        <td class="actions">
          <button class="btn btn-sm btn-outline-primary" title="Duty roster" onclick="openSchedule(${d.driverId})"><i class="bi bi-calendar-week"></i></button>
          <button class="btn btn-sm btn-outline-secondary" title="Edit" onclick="openDriver(${d.driverId})"><i class="bi bi-pencil"></i></button>
          <button class="btn btn-sm btn-outline-danger" title="Delete" onclick="deleteDriver(${d.driverId})"><i class="bi bi-trash"></i></button>
        </td></tr>`).join("")
      : Admin.emptyRow(7, "No drivers yet. Add the first one.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(7, Admin.esc(e.message));
  }
}

function openDriver(id) {
  const driver = drivers.find((d) => d.driverId === id);
  Admin.fillForm(document.getElementById("driver-form"), driver);
  document.getElementById("driver-title").textContent = driver ? `Edit ${driver.fullName}` : "Add driver";
  Admin.modal("driver-modal").show();
}

document.getElementById("driver-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const data = Admin.formValues(e.target);
  Admin.busy(document.getElementById("driver-save"), async () => {
    try {
      if (data.driverId) {
        await Admin.api(`/drivers/${data.driverId}`, { method: "PUT", body: data });
        Admin.toast("Driver updated");
      } else {
        await Admin.api("/drivers", { method: "POST", body: data });
        Admin.toast("Driver added");
      }
      Admin.modal("driver-modal").hide();
      loadDrivers();
    } catch (err) { Admin.error(err); }
  });
});

async function deleteDriver(id) {
  if (!confirm(`Delete driver #${id}?`)) return;
  try {
    await Admin.api(`/drivers/${id}`, { method: "DELETE" });
    Admin.toast("Driver deleted");
    loadDrivers();
  } catch (e) { Admin.error(e); }
}

async function openSchedule(id) {
  const driver = drivers.find((d) => d.driverId === id);
  document.getElementById("schedule-title").textContent = `Duty roster · ${driver.fullName} · next 14 days`;
  const body = document.getElementById("schedule");
  body.innerHTML = Admin.emptyRow(6, "Loading…");
  Admin.modal("schedule-modal").show();
  try {
    const trips = await Admin.api(`/drivers/${id}/schedule`, {
      params: { from: `${Admin.today()}T00:00:00`, to: `${Admin.today(14)}T23:59:59` } });
    body.innerHTML = trips.length ? trips.map((t) => `<tr><td>#${t.tripId}</td>
        <td>${Admin.dateTime(t.departureTime)}</td><td>${Admin.dateTime(t.arrivalTime)}</td>
        <td>${Admin.esc(Admin.routeName(t.route))}</td><td>${Admin.esc(t.bus.plateNumber)}</td><td>${Admin.badge(t.status)}</td></tr>`).join("")
      : Admin.emptyRow(6, "No trips in the next 14 days.");
  } catch (e) { body.innerHTML = Admin.emptyRow(6, Admin.esc(e.message)); }
}
