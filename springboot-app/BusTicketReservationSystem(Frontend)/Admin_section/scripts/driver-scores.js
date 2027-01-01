// Driver performance: ranked scores from 0 to 100 (UC-26).
if (Admin.requireLogin()) loadScores();

async function loadScores() {
  const body = document.getElementById("scores");
  const one = (v, suffix) => v === null ? "-" : v.toFixed(1) + suffix;
  const color = (score) => score >= 80 ? "success" : score >= 60 ? "warning" : "danger";
  try {
    const scores = await Admin.list("/analytics/driver-scores");
    body.innerHTML = scores.length ? scores.map((s, i) => `<tr>
        <td>${s.score === null ? "-" : i + 1}</td>
        <td class="fw-semibold">${Admin.esc(s.driverName)}</td>
        <td style="min-width: 190px">${s.score === null ? `<span class="text-muted">No data yet</span>` : `
          <div class="d-flex align-items-center gap-2"><strong>${s.score}</strong>
            <div class="progress flex-grow-1" style="height: 8px"><div class="progress-bar bg-${color(s.score)}" style="width: ${s.score}%"></div></div></div>`}</td>
        <td>${one(s.averageRating, " / 10")}</td><td>${s.reviews}</td><td>${s.tripsRun}</td><td>${one(s.onTimePercent, "%")}</td>
        <td>${s.score !== null && s.provisional ? `<span class="badge text-bg-light" title="Fewer than 3 reviews">Provisional</span>` : ""}</td></tr>`).join("")
      : Admin.emptyRow(8, "No drivers yet.");
  } catch (e) { body.innerHTML = Admin.emptyRow(8, Admin.esc(e.message)); }
}
