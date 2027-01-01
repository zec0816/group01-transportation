// Complaint tickets: filter by status and move each one along its workflow (UC-28).
const NEXT = {
  OPEN: [["IN_PROGRESS", "Start work", "primary"]],
  IN_PROGRESS: [["RESOLVED", "Resolve", "success"]],
  RESOLVED: [["CLOSED", "Close", "secondary"], ["IN_PROGRESS", "Reopen", "primary"]],
  CLOSED: [],
};
let tickets = [];
let change = null;
const statusFilter = document.getElementById("status-filter");
if (Admin.requireLogin()) loadComplaints();
statusFilter.addEventListener("change", loadComplaints);

async function loadComplaints() {
  const body = document.getElementById("complaints");
  try {
    tickets = await Admin.list("/complaints", { status: statusFilter.value });
    body.innerHTML = tickets.length ? tickets.map((t) => `<tr>
        <td>#${t.ticketId}</td>
        <td class="fw-semibold">${Admin.esc(t.passengerName)}</td>
        <td>${t.trip ? "#" + t.trip.tripId : "-"}</td>
        <td>${Admin.esc(t.category.replace("_", " "))}</td>
        <td><div class="fw-semibold">${Admin.esc(t.subject)}</div><div class="small text-muted">${Admin.esc(t.description)}</div></td>
        <td>${Admin.badge(t.status)}</td>
        <td>${Admin.esc(t.staffNote || "-")}</td>
        <td>${Admin.dateTime(t.updatedAt)}</td>
        <td class="actions">${NEXT[t.status].map(([next, label, color]) =>
          `<button class="btn btn-sm btn-outline-${color}" onclick="openStatus(${t.ticketId}, '${next}')">${label}</button>`).join(" ")}</td></tr>`).join("")
      : Admin.emptyRow(9, "No complaints.");
  } catch (e) { body.innerHTML = Admin.emptyRow(9, Admin.esc(e.message)); }
}

function openStatus(id, status) {
  change = { id, status };
  const ticket = tickets.find((t) => t.ticketId === id);
  document.getElementById("status-summary").innerHTML =
    `#${id} ${Admin.esc(ticket.subject)}: ${Admin.badge(ticket.status)} to ${Admin.badge(status)}`;
  const note = document.getElementById("status-note");
  note.value = "";
  note.required = status === "RESOLVED";
  document.getElementById("status-required").textContent = note.required ? "(required)" : "(optional)";
  Admin.modal("status-modal").show();
}

document.getElementById("status-form").addEventListener("submit", (e) => {
  e.preventDefault();
  Admin.busy(document.getElementById("status-save"), async () => {
    try {
      await Admin.api(`/complaints/${change.id}/status`, { method: "PUT",
        body: { status: change.status, note: document.getElementById("status-note").value } });
      Admin.toast("Complaint updated. The passenger has been notified.");
      Admin.modal("status-modal").hide();
      loadComplaints();
    } catch (err) { Admin.error(err); }
  });
});
