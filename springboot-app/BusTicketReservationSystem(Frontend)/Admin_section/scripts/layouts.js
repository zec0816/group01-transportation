// Seat layout templates: list, preview seat map, create, delete.
if (Admin.requireLogin()) loadLayouts();

async function loadLayouts() {
  const list = document.getElementById("layouts");
  try {
    const layouts = await Admin.list("/seat-layouts");
    list.innerHTML = layouts.length ? layouts.map((l) => `
      <li class="list-group-item d-flex justify-content-between align-items-center">
        <div><div class="fw-semibold">${Admin.esc(l.name)}</div>
          <div class="small text-muted">${l.layoutType === "VIP_2_1" ? "VIP 2+1" : "Standard 2+2"} · ${l.rowCount} rows
          ${l.backRowSeats ? ` + back row of ${l.backRowSeats}` : ""} · <strong>${l.totalSeats} seats</strong></div></div>
        <div class="text-nowrap">
          <button class="btn btn-sm btn-outline-primary" onclick="preview(${l.layoutId})"><i class="bi bi-eye"></i></button>
          <button class="btn btn-sm btn-outline-danger" onclick="deleteLayout(${l.layoutId})"><i class="bi bi-trash"></i></button>
        </div></li>`).join("")
      : `<li class="list-group-item text-muted">No templates.</li>`;
    if (layouts.length) preview(layouts[0].layoutId);
  } catch (e) {
    list.innerHTML = `<li class="list-group-item text-danger">${Admin.esc(e.message)}</li>`;
  }
}

async function preview(id) {
  try {
    document.getElementById("preview").innerHTML = Admin.seatMap(await Admin.api(`/seat-layouts/${id}/seat-map`));
  } catch (e) { Admin.error(e); }
}

document.getElementById("layout-form").addEventListener("submit", (e) => {
  e.preventDefault();
  Admin.busy(document.getElementById("layout-save"), async () => {
    try {
      await Admin.api("/seat-layouts", { method: "POST", body: Admin.formValues(e.target) });
      Admin.toast("Template created");
      Admin.modal("layout-modal").hide();
      e.target.reset();
      loadLayouts();
    } catch (err) { Admin.error(err); }
  });
});

async function deleteLayout(id) {
  if (!confirm("Delete this template?")) return;
  try {
    await Admin.api(`/seat-layouts/${id}`, { method: "DELETE" });
    Admin.toast("Template deleted");
    loadLayouts();
  } catch (e) { Admin.error(e); }
}
