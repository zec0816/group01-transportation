/*
 * Book My Bus - shared admin helpers.
 * Every admin page loads ../config.js, Bootstrap 5, then this file, then its own script.
 * Provides: sidebar, login guard, API calls, toasts, modals and formatting.
 */
const Admin = (() => {
  const key = (() => {
    try { return JSON.parse(localStorage.getItem("uuid")) || ""; } catch { return ""; }
  })();

  const NAV = [
    { section: "Overview" },
    { page: "dashboard", href: "Admin_Home.html", icon: "bi-speedometer2", label: "Dashboard" },
    { section: "Route, Fleet & Trips" },
    { page: "routes", href: "route.html", icon: "bi-signpost-split", label: "Routes & Stops" },
    { page: "buses", href: "bus.html", icon: "bi-bus-front", label: "Buses" },
    { page: "layouts", href: "seat-layouts.html", icon: "bi-grid-3x3-gap", label: "Seat Layouts" },
    { page: "drivers", href: "drivers.html", icon: "bi-person-badge", label: "Drivers" },
    { page: "trips", href: "trips.html", icon: "bi-calendar-event", label: "Trips" },
    { page: "timetables", href: "timetables.html", icon: "bi-arrow-repeat", label: "Timetables" },
    { page: "maintenance", href: "maintenance.html", icon: "bi-tools", label: "Maintenance & Alerts" },
    { section: "Feedback & Analytics" },
    { page: "feedback", href: "feedback.html", icon: "bi-chat-square-text", label: "Feedback" },
    { page: "complaints", href: "complaints.html", icon: "bi-exclamation-diamond", label: "Complaints" },
    { page: "driver-scores", href: "driver-scores.html", icon: "bi-trophy", label: "Driver Performance" },
    { page: "operations", href: "operations.html", icon: "bi-bar-chart", label: "Operations Dashboard" },
    { section: "Accounts" },
    { page: "users", href: "Admin_User_Deatils.html", icon: "bi-people", label: "Users" },
  ];

  // ---------------- layout ----------------

  function renderSidebar() {
    const el = document.getElementById("sidebar");
    if (!el) return;
    const current = document.body.dataset.page;
    const items = NAV.map((n) => n.section
      ? `<div class="nav-section">${n.section}</div>`
      : `<a class="nav-link ${n.page === current ? "active" : ""}" href="${n.href}"><i class="bi ${n.icon}"></i>${n.label}</a>`
    ).join("");
    el.innerHTML = `
      <div class="brand"><img src="../User-Side/images/Book_My_Bus_Logo.png" alt=""><span>Book My Bus Admin</span></div>
      <nav class="nav flex-column">${items}
        <div class="nav-section"></div>
        <a class="nav-link" href="#" id="logout-link"><i class="bi bi-box-arrow-left"></i>Logout</a>
      </nav>`;
    document.getElementById("logout-link").addEventListener("click", logout);
  }

  async function logout(e) {
    e.preventDefault();
    if (!confirm("Log out of the admin panel?")) return;
    try { await fetch(`${API_BASE_URL}/admin/logout?key=${encodeURIComponent(key)}`, { method: "POST" }); } catch { /* ignore */ }
    localStorage.setItem("uuid", JSON.stringify(""));
    localStorage.setItem("username", JSON.stringify(""));
    window.location.href = "../index.html";
  }

  function requireLogin() {
    if (!key) {
      alert("Please log in as admin first.");
      window.location.href = "../User-Side/login.html";
      return false;
    }
    return true;
  }

  // ---------------- API ----------------

  /** Calls the backend; adds ?key=. Throws Error(message) on failure (message = backend's message). */
  async function api(path, { method = "GET", body, params = {} } = {}) {
    const url = new URL(API_BASE_URL + path);
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== "") url.searchParams.set(k, v);
    });
    url.searchParams.set("key", key);
    let res;
    try {
      res = await fetch(url, {
        method,
        headers: body !== undefined ? { "Content-Type": "application/json" } : {},
        body: body !== undefined ? JSON.stringify(body) : undefined,
      });
    } catch {
      throw new Error(`Cannot reach the backend at ${API_BASE_URL}. Is the Spring Boot app running?`);
    }
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }
    // 302 FOUND is used by some older endpoints for successful reads
    if (!res.ok && res.status !== 302) {
      throw new Error((data && data.message) || `Request failed (${res.status})`);
    }
    return data;
  }

  /** Like api() for list endpoints, but "list is empty" errors become []. */
  async function list(path, params) {
    try {
      const data = await api(path, { params });
      return Array.isArray(data) ? data : [];
    } catch (e) {
      if (/empty|not found/i.test(e.message)) return [];
      throw e;
    }
  }

  // ---------------- feedback ----------------

  function toast(message, type = "success") {
    let area = document.querySelector(".toast-area");
    if (!area) {
      area = document.createElement("div");
      area.className = "toast-area";
      document.body.appendChild(area);
    }
    // backend joins several reasons with "; " - show them as a list
    const parts = String(message).split("; ");
    const html = parts.length > 1
      ? `<ul class="reason-list">${parts.map((p) => `<li>${esc(p)}</li>`).join("")}</ul>`
      : esc(message);
    const el = document.createElement("div");
    el.className = `alert alert-${type} shadow-sm mb-0`;
    el.style.maxWidth = "460px";
    el.innerHTML = `<div class="d-flex gap-2"><div class="flex-grow-1">${html}</div>
      <button type="button" class="btn-close btn-sm"></button></div>`;
    el.querySelector(".btn-close").onclick = () => el.remove();
    area.appendChild(el);
    setTimeout(() => el.remove(), type === "success" ? 3500 : 9000);
  }

  const error = (e) => toast(e.message || e, "danger");

  // ---------------- modals & forms ----------------

  const modal = (id) => bootstrap.Modal.getOrCreateInstance(document.getElementById(id));

  /** Form values as an object: empty fields left out, type=number converted to numbers. */
  function formValues(form) {
    const out = {};
    form.querySelectorAll("input[name], select[name], textarea[name]").forEach((el) => {
      if (el.type === "checkbox") { out[el.name] = el.checked; return; }
      if (el.value === "") return;
      out[el.name] = el.type === "number" ? Number(el.value) : el.value;
    });
    return out;
  }

  /** Puts object values into matching form fields (by name). */
  function fillForm(form, data) {
    form.reset();
    Object.entries(data || {}).forEach(([k, v]) => {
      const el = form.querySelector(`[name="${k}"]`);
      if (el && v !== null && v !== undefined) el.value = v;
    });
  }

  function fillSelect(select, items, valueOf, labelOf, placeholder) {
    select.innerHTML = (placeholder ? `<option value="">${placeholder}</option>` : "")
      + items.map((i) => `<option value="${esc(valueOf(i))}">${esc(labelOf(i))}</option>`).join("");
  }

  /** Disables a submit button while an async action runs. */
  async function busy(button, action) {
    const label = button.innerHTML;
    button.disabled = true;
    button.innerHTML = `<span class="spinner-border spinner-border-sm me-1"></span>Saving`;
    try { return await action(); } finally { button.disabled = false; button.innerHTML = label; }
  }

  // ---------------- formatting ----------------

  function esc(v) {
    return String(v ?? "").replace(/ -> /g, " → ").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  function date(d) {
    if (!d) return "-";
    return new Date(d + "T00:00:00").toLocaleDateString("en-MY", { day: "2-digit", month: "short", year: "numeric" });
  }

  function dateTime(dt) {
    if (!dt) return "-";
    return new Date(dt).toLocaleString("en-MY", { weekday: "short", day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit", hour12: false });
  }

  const BADGE = {
    SCHEDULED: "primary", DELAYED: "warning", DEPARTED: "info", COMPLETED: "success", CANCELLED: "secondary",
    ACTIVE: "success", RETIRED: "secondary", ON_LEAVE: "warning", INACTIVE: "secondary",
    EXPIRED: "danger", DUE_SOON: "warning", OPEN: "warning", DONE: "success",
    IN_PROGRESS: "info", RESOLVED: "success", CLOSED: "secondary",
  };
  const badge = (status) => `<span class="badge text-bg-${BADGE[status] || "light"}">${esc(status)}</span>`;

  /** Coloured date: red if past, amber if within 30 days. */
  function expiry(d) {
    if (!d) return `<span class="text-danger small">not recorded</span>`;
    const days = Math.round((new Date(d + "T00:00:00") - new Date().setHours(0, 0, 0, 0)) / 86400000);
    const cls = days < 0 ? "text-danger fw-semibold" : days <= 30 ? "text-warning-emphasis fw-semibold" : "";
    return `<span class="${cls}" title="${days} day(s)">${date(d)}</span>`;
  }

  /** Today's date as yyyy-MM-dd in local time (toISOString would give the UTC date). */
  function today(offsetDays = 0) {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  }

  const emptyRow = (cols, text) => `<tr class="empty-row"><td colspan="${cols}">${text}</td></tr>`;

  const routeName = (r) => r ? `${r.routeFrom} → ${r.routeTo}` : "-";
  const busName = (b) => b ? `${b.plateNumber || "#" + b.busId}${b.busName ? " · " + b.busName : ""}` : "-";

  /** Draws a SeatMap from the backend: rows of seat numbers, null = aisle. */
  function seatMap(map) {
    const rows = map.rows.map((row) => `<div class="seat-row">${row.map((s) => s
      ? `<div class="seat">${esc(s)}</div>`
      : `<div class="seat aisle"></div>`).join("")}</div>`).join("");
    return `<div class="mb-2"><strong>${esc(map.layoutName)}</strong>
        <span class="text-muted ms-2">${esc(map.layoutType)} · ${map.totalSeats} seats</span></div>
      <div class="seat-map"><div class="seat-front">Front of bus (driver)</div>${rows}</div>`;
  }

  document.addEventListener("DOMContentLoaded", renderSidebar);

  return { key, api, list, toast, error, modal, formValues, fillForm, fillSelect, busy, esc, date, dateTime, badge, expiry, emptyRow, today, routeName, busName, seatMap, requireLogin };
})();
