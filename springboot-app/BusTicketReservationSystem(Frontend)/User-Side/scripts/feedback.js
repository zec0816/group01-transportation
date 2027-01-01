// Passenger feedback: review a boarded trip, edit your own reviews, read replies (UC-25).
const form = document.getElementById("review-form");
let reviews = [];
let editing = null;
if (Passenger.requireLogin()) load();

async function load() {
  try {
    const [trips, mine] = await Promise.all([Passenger.api("/feedback/reviewable-trips"), Passenger.api("/feedback/mine")]);
    reviews = mine;
    form.tripId.innerHTML = trips.length
      ? trips.map((t) => `<option value="${t.tripId}">${Passenger.esc(t.route)}, ${Passenger.dateTime(t.departureTime)} (driver: ${Passenger.esc(t.driverName)})</option>`).join("")
      : `<option value="">No trips to review</option>`;
    document.getElementById("save").disabled = !trips.length;
    document.getElementById("reviews").innerHTML = mine.length ? mine.map((f) => `
      <div class="card mb-3"><div class="card-body">
        <div class="d-flex justify-content-between gap-2"><strong>${Passenger.esc(f.trip.route.routeFrom)} to ${Passenger.esc(f.trip.route.routeTo)}</strong>
          <button class="btn btn-sm btn-outline-secondary" onclick="edit(${f.feedbackId})">Edit</button></div>
        <div class="small text-muted">Trip #${f.trip.tripId}, written ${Passenger.dateTime(f.createdAt)}${f.updatedAt ? " (edited)" : ""}</div>
        <div class="my-2">Driver ${f.driverRating}/10 · Service ${f.serviceRating}/10 · Overall ${f.overallRating}/10</div>
        ${f.comments ? `<p class="mb-0">${Passenger.esc(f.comments)}</p>` : ""}
        ${f.reply ? `<div class="alert alert-light border mt-3 mb-0"><strong>Operator reply:</strong> ${Passenger.esc(f.reply)}</div>` : ""}
      </div></div>`).join("") : Passenger.empty("You have not written any reviews yet.");
  } catch (e) { document.getElementById("reviews").innerHTML = Passenger.empty(e.message); }
}

function setEditing(review) {
  editing = review;
  document.getElementById("form-title").textContent = review ? `Edit review of trip #${review.trip.tripId}` : "Review a trip";
  document.getElementById("trip-group").classList.toggle("d-none", !!review);
  form.tripId.disabled = !!review;
  document.getElementById("cancel-edit").classList.toggle("d-none", !review);
  form.reset();
  if (review) ["driverRating", "serviceRating", "overallRating", "comments"].forEach((n) => { form[n].value = review[n] ?? ""; });
}

function edit(id) {
  setEditing(reviews.find((f) => f.feedbackId === id));
  document.getElementById("save").disabled = false;
  form.scrollIntoView({ behavior: "smooth", block: "center" });
}

document.getElementById("cancel-edit").addEventListener("click", () => { setEditing(null); load(); });

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  const body = { driverRating: Number(form.driverRating.value), serviceRating: Number(form.serviceRating.value),
    overallRating: Number(form.overallRating.value), comments: form.comments.value };
  try {
    if (editing) await Passenger.api(`/feedback/${editing.feedbackId}`, { method: "PUT", body });
    else await Passenger.api("/feedback", { method: "POST", body: { ...body, tripId: Number(form.tripId.value) } });
    Passenger.message(editing ? "Review updated" : "Thank you for your feedback");
    setEditing(null);
    load();
  } catch (err) { Passenger.error(err); }
});
