// Feedback management: list and filter reviews, reply to one (UC-27).
let reviews = [];
let replyTo = null;
const filters = document.getElementById("filters");
if (Admin.requireLogin()) { loadDrivers(); loadReviews(); }

async function loadDrivers() {
  const drivers = await Admin.list("/drivers").catch(() => []);
  Admin.fillSelect(document.getElementById("f-driver"), drivers, (d) => d.driverId, (d) => d.fullName, "All drivers");
}

async function loadReviews() {
  const body = document.getElementById("reviews");
  try {
    reviews = await Admin.list("/feedback", Admin.formValues(filters));
    body.innerHTML = reviews.length ? reviews.map((f) => `<tr>
        <td>${f.feedbackId}</td>
        <td class="fw-semibold">${Admin.esc(f.passengerName)}</td>
        <td>#${f.trip.tripId} ${Admin.esc(Admin.routeName(f.trip.route))}</td>
        <td>${Admin.esc(f.driver.fullName)}</td>
        <td>${f.driverRating} / ${f.serviceRating} / ${f.overallRating}</td>
        <td>${Admin.esc(f.comments || "-")}</td>
        <td>${Admin.dateTime(f.createdAt)}${f.updatedAt ? `<div class="small text-muted">edited</div>` : ""}</td>
        <td>${f.reply ? Admin.esc(f.reply) : `<span class="text-muted">none yet</span>`}</td>
        <td class="actions"><button class="btn btn-sm btn-outline-primary" onclick="openReply(${f.feedbackId})">
          <i class="bi bi-reply me-1"></i>${f.reply ? "Change reply" : "Reply"}</button></td></tr>`).join("")
      : Admin.emptyRow(9, "No reviews match.");
  } catch (e) { body.innerHTML = Admin.emptyRow(9, Admin.esc(e.message)); }
}

filters.addEventListener("submit", (e) => { e.preventDefault(); loadReviews(); });
filters.addEventListener("reset", () => setTimeout(loadReviews));

function openReply(id) {
  replyTo = reviews.find((f) => f.feedbackId === id);
  document.getElementById("reply-review").textContent =
    `${replyTo.passengerName}, ${replyTo.overallRating}/10: ${replyTo.comments || "(no comments)"}`;
  document.getElementById("reply-text").value = replyTo.reply || "";
  Admin.modal("reply-modal").show();
}

document.getElementById("reply-form").addEventListener("submit", (e) => {
  e.preventDefault();
  Admin.busy(document.getElementById("reply-save"), async () => {
    try {
      await Admin.api(`/feedback/${replyTo.feedbackId}/reply`, { method: "PUT", body: { reply: document.getElementById("reply-text").value } });
      Admin.toast("Reply sent. The passenger has been notified.");
      Admin.modal("reply-modal").hide();
      loadReviews();
    } catch (err) { Admin.error(err); }
  });
});
