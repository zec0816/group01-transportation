// Passenger complaints: lodge a ticket and track its status (UC-28).
const COLORS = { OPEN: "warning", IN_PROGRESS: "info", RESOLVED: "success", CLOSED: "secondary" };
const form = document.getElementById("complaint-form");
if (Passenger.requireLogin()) load();

async function load() {
  const list = document.getElementById("complaints");
  try {
    const tickets = await Passenger.api("/complaints/mine");
    list.innerHTML = tickets.length ? tickets.map((t) => `
      <div class="card mb-3"><div class="card-body">
        <div class="d-flex justify-content-between gap-2"><strong>#${t.ticketId} ${Passenger.esc(t.subject)}</strong>
          <span><span class="badge text-bg-${COLORS[t.status]}">${t.status.replace("_", " ")}</span></span></div>
        <div class="small text-muted">${t.category.replace("_", " ").toLowerCase()}${t.trip ? `, trip #${t.trip.tripId}` : ""}, updated ${Passenger.dateTime(t.updatedAt)}</div>
        <p class="my-2">${Passenger.esc(t.description)}</p>
        ${t.staffNote ? `<div class="alert alert-light border mb-0"><strong>Staff note:</strong> ${Passenger.esc(t.staffNote)}</div>` : ""}
      </div></div>`).join("") : Passenger.empty("You have not lodged any complaints.");
  } catch (e) { list.innerHTML = Passenger.empty(e.message); }
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const ticket = await Passenger.api("/complaints", { method: "POST", body: { category: form.category.value,
      tripId: form.tripId.value ? Number(form.tripId.value) : null, subject: form.subject.value, description: form.description.value } });
    Passenger.message(`Complaint #${ticket.ticketId} lodged`);
    form.reset();
    load();
  } catch (err) { Passenger.error(err); }
});
