// Notification centre: bookings, delays, reminders, replies and complaint updates (UC-29).
const LABELS = { TRIP_DELAYED: ["Trip delayed", "bi-clock-history"], TRIP_CANCELLED: ["Trip cancelled", "bi-x-circle"],
  BOOKING_CONFIRMED: ["Booking confirmed", "bi-check-circle"], TRIP_REMINDER: ["Trip reminder", "bi-bell"],
  FEEDBACK_REPLY: ["Reply to your review", "bi-chat-square-text"], COMPLAINT_UPDATE: ["Complaint update", "bi-exclamation-diamond"] };
const unreadOnly = document.getElementById("unread-only");
if (Passenger.requireLogin()) load();
unreadOnly.addEventListener("change", load);

async function load() {
  const list = document.getElementById("notifications");
  try {
    const items = await Passenger.api("/notifications", { params: { unreadOnly: unreadOnly.checked } });
    list.innerHTML = items.length ? items.map((n) => `
      <div class="card mb-2 ${n.readAt ? "" : "unread"}"><div class="card-body py-3 d-flex gap-3">
        <i class="bi ${LABELS[n.type][1]} fs-5 text-success"></i>
        <div class="flex-grow-1"><div class="${n.readAt ? "" : "fw-semibold"}">${LABELS[n.type][0]}</div>
          <div>${Passenger.esc(n.message)}</div><div class="small text-muted">${Passenger.dateTime(n.createdAt)}</div></div>
        ${n.readAt ? "" : `<div><button class="btn btn-sm btn-light text-nowrap" onclick="markRead(${n.notificationId})">Mark as read</button></div>`}
      </div></div>`).join("") : Passenger.empty("No notifications.");
  } catch (e) { list.innerHTML = Passenger.empty(e.message); }
}

async function mark(path) {
  try { await Passenger.api(path, { method: "PUT" }); load(); Passenger.refreshCount(); } catch (e) { Passenger.error(e); }
}
const markRead = (id) => mark(`/notifications/${id}/read`);
document.getElementById("read-all").addEventListener("click", () => mark("/notifications/read-all"));
