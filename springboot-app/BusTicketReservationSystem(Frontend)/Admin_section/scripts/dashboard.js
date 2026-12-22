// Dashboard: counts, next departures, fleet alerts and trips at risk.
if (Admin.requireLogin()) loadDashboard();

async function loadDashboard() {
  const safe = (p) => p.catch(() => []);
  const [routes, buses, drivers, trips, users, reservations, alerts, atRisk] = await Promise.all([
    safe(Admin.list("/route/viewall")),
    safe(Admin.list("/Bus/viewAllBus")),
    safe(Admin.list("/drivers")),
    safe(Admin.list("/trips")),
    safe(Admin.list("/user/viewall")),
    safe(Admin.list("/reservation/viewall")),
    safe(Admin.list("/fleet/alerts", { withinDays: 30 })),
    safe(Admin.list("/trips/at-risk", { days: 7 })),
  ]);

  const now = new Date();
  const upcoming = trips
    .filter((t) => ["SCHEDULED", "DELAYED"].includes(t.status) && new Date(t.departureTime) > now)
    .sort((a, b) => new Date(a.departureTime) - new Date(b.departureTime));

  const stat = (label, value, icon, color, href) => `
    <div class="col-6 col-lg-3 col-xxl">
      <a href="${href}" class="text-decoration-none text-reset">
        <div class="card stat-card"><div class="card-body d-flex justify-content-between align-items-center">
          <div><div class="stat-value">${value}</div><div class="stat-label">${label}</div></div>
          <div class="stat-icon bg-${color}-subtle text-${color}"><i class="bi ${icon}"></i></div>
        </div></div>
      </a>
    </div>`;
  document.getElementById("stats").innerHTML = [
    stat("Routes", routes.length, "bi-signpost-split", "primary", "route.html"),
    stat("Buses", buses.length, "bi-bus-front", "info", "bus.html"),
    stat("Drivers", drivers.length, "bi-person-badge", "success", "drivers.html"),
    stat("Upcoming trips", upcoming.length, "bi-calendar-event", "warning", "trips.html"),
    stat("Users", users.length, "bi-people", "secondary", "Admin_User_Deatils.html"),
    stat("Reservations", reservations.length, "bi-ticket-perforated", "danger", "Admin_Home.html"),
  ].join("");

  document.getElementById("next-trips").innerHTML = upcoming.length
    ? upcoming.slice(0, 8).map((t) => `<tr>
        <td>${Admin.dateTime(t.departureTime)}</td>
        <td>${Admin.esc(Admin.routeName(t.route))}</td>
        <td>${Admin.esc(t.bus.plateNumber)}</td>
        <td>${t.availableSeats} / ${t.totalSeats}</td>
        <td>${Admin.badge(t.status)}</td></tr>`).join("")
    : Admin.emptyRow(5, "No upcoming trips. Schedule one on the Trips page.");

  document.getElementById("alerts").innerHTML = alerts.length
    ? alerts.slice(0, 6).map((a) => `<li class="list-group-item d-flex justify-content-between">
        <span>${Admin.esc(a.name)} <span class="text-muted">· ${a.item.replace("_", " ").toLowerCase()}</span></span>
        <span>${Admin.date(a.dueDate)} ${Admin.badge(a.severity)}</span></li>`).join("")
    : `<li class="list-group-item text-muted">No expiries in the next 30 days.</li>`;

  document.getElementById("at-risk").innerHTML = atRisk.length
    ? atRisk.map((t) => `<li class="list-group-item">
        <div class="d-flex justify-content-between"><strong>Trip #${t.tripId} · ${Admin.esc(t.route)}</strong>
        <span class="text-muted small">${Admin.dateTime(t.departureTime)}</span></div>
        <div class="small text-danger">${Admin.esc(t.issues[0])}</div></li>`).join("")
    : `<li class="list-group-item text-muted">All upcoming trips have a valid bus and driver.</li>`;
}
