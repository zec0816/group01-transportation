/* Shared by the passenger pages of Module 5: navigation, login check, API calls and messages. */
const Passenger = (() => {
  const read = (name) => { try { return JSON.parse(localStorage.getItem(name)) || ""; } catch { return ""; } };
  const key = read("uuid");
  const PAGES = [["feedback", "Feedback"], ["complaints", "Complaints"], ["notifications", "Notifications"]];

  function renderNav() {
    const current = document.body.dataset.page;
    document.getElementById("nav").innerHTML = `
      <nav class="navbar navbar-expand navbar-dark mb-4"><div class="container flex-wrap">
        <a class="navbar-brand fw-semibold" href="../index.html">Book My Bus</a>
        <div class="navbar-nav me-auto flex-wrap">${PAGES.map(([page, label]) =>
          `<a class="nav-link ${page === current ? "active" : ""}" href="./${page}.html">${label}<span id="count-${page}"></span></a>`).join("")}</div>
        <span class="text-white small">${esc(read("username"))}</span>
      </div></nav>`;
    if (key) refreshCount();
  }

  async function refreshCount() {
    try {
      const unread = (await api("/notifications", { params: { unreadOnly: true } })).length;
      document.getElementById("count-notifications").innerHTML = unread ? ` <span class="badge text-bg-warning">${unread}</span>` : "";
    } catch { /* the page itself shows the error */ }
  }

  function requireLogin() {
    if (key) return true;
    alert("Please log in first.");
    window.location.href = "./login.html";
    return false;
  }

  /** Calls the backend; throws Error(message) with the backend's own message. */
  async function api(path, { method = "GET", body, params = {} } = {}) {
    const url = new URL(API_BASE_URL + path);
    Object.entries(params).forEach(([k, v]) => url.searchParams.set(k, v));
    url.searchParams.set("key", key);
    let res;
    try {
      res = await fetch(url, { method, headers: body ? { "Content-Type": "application/json" } : {}, body: body && JSON.stringify(body) });
    } catch { throw new Error(`Cannot reach the backend at ${API_BASE_URL}. Is the Spring Boot app running?`); }
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = null; }
    if (!res.ok) throw new Error((data && data.message) || `Request failed (${res.status})`);
    return data;
  }

  function message(text, type = "success") {
    let area = document.querySelector(".messages");
    if (!area) { area = document.createElement("div"); area.className = "messages"; document.body.appendChild(area); }
    const el = document.createElement("div");
    el.className = `alert alert-${type} shadow-sm mb-0`;
    el.setAttribute("role", "status");
    el.textContent = text;
    area.appendChild(el);
    setTimeout(() => el.remove(), type === "success" ? 3500 : 8000);
  }

  const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const dateTime = (v) => v ? new Date(v).toLocaleString("en-MY", { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit", hour12: false }) : "-";
  const empty = (text) => `<p class="text-muted text-center py-4 mb-0">${esc(text)}</p>`;

  document.addEventListener("DOMContentLoaded", renderNav);
  return { api, requireLogin, message, error: (e) => message(e.message, "danger"), esc, dateTime, empty, refreshCount };
})();
