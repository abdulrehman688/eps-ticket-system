/* ============================================================
   Landing Page JavaScript
   Fetches live dashboard stats and populates hero queue preview
   ============================================================ */

async function loadLiveStats() {
  try {
    const dashboard = await api.get('/dashboard');
    const m = dashboard.metrics;

    document.getElementById('live-total').textContent = m.totalTickets ?? 0;
    document.getElementById('live-processed').textContent = m.processedTickets ?? 0;
    document.getElementById('live-waiting').textContent = m.waitingTickets ?? 0;
    document.getElementById('live-cpu').textContent = `${(m.cpuUtilization ?? 0).toFixed(1)}%`;

    document.getElementById('hero-turnaround').textContent = `${(m.avgTurnaroundTime ?? 3.1).toFixed(1)}`;
    document.getElementById('hero-waiting').textContent = `${(m.avgWaitingTime ?? 1.3).toFixed(1)}`;
    document.getElementById('hero-cpu').textContent = `${(m.cpuUtilization ?? 100).toFixed(0)}%`;
    document.getElementById('hero-switches').textContent = m.contextSwitches ?? 8;

    if (dashboard.waitingTickets && dashboard.waitingTickets.length > 0) {
      renderQueuePreview(dashboard.waitingTickets.slice(0, 4));
    }
  } catch (e) {
    // Backend not running - keep static fallback values
    console.info('Backend not reachable, showing static preview values.');
  }
}

function renderQueuePreview(tickets) {
  const container = document.getElementById('hero-queue-rows');
  container.innerHTML = '';

  tickets.forEach(t => {
    const row = document.createElement('div');
    row.className = 'queue-row' + (t.boosted ? ' boosted' : '');
    row.innerHTML = `
      <span class="badge ${severityBadgeClass(t.severity)}">${tierLabel(t.queue)}</span>
      <span class="queue-row-name">${t.issueType} — ${t.customer}</span>
      <span class="queue-row-score">${t.priorityScore?.toFixed(1) ?? '—'}${t.boosted ? ' <small>↑ aging</small>' : ''}</span>
    `;
    container.appendChild(row);
  });
}

document.addEventListener('DOMContentLoaded', loadLiveStats);

// Subscribe to dashboard refresh events for live updates
document.addEventListener('DOMContentLoaded', () => {
  ehpsSocket.on('DASHBOARD_REFRESH', (data) => {
    if (!data) return;
    document.getElementById('live-total').textContent = data.totalTickets ?? 0;
    document.getElementById('live-processed').textContent = data.processedTickets ?? 0;
    document.getElementById('live-waiting').textContent = data.waitingTickets ?? 0;
    document.getElementById('live-cpu').textContent = `${(data.cpuUtilization ?? 0).toFixed(1)}%`;
  });

  ehpsSocket.on('QUEUE_UPDATE', (data) => {
    if (!data) return;
    const all = Object.values(data).flat();
    if (all.length > 0) {
      renderQueuePreview(all.slice(0, 4));
    }
  });
});
