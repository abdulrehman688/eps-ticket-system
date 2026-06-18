/* ============================================================
   Dashboard Page JavaScript
   Loads /api/dashboard, renders KPIs, queue loads, and ticket
   lists. Subscribes to WebSocket events for live refresh.
   ============================================================ */

async function loadDashboard() {
  try {
    const data = await api.get('/dashboard');
    renderMetrics(data.metrics);
    renderRecentTickets(data.recentTickets || []);
    renderWaitingTickets(data.waitingTickets || []);
  } catch (e) {
    console.error('Failed to load dashboard', e);
    document.getElementById('recent-tickets-list').innerHTML =
      `<div class="empty-state">Could not connect to backend at ${API_BASE}.<br>Make sure the Spring Boot server is running on port 8080.</div>`;
    document.getElementById('waiting-tickets-list').innerHTML = '';
  }
}

function renderMetrics(m) {
  if (!m) return;
  document.getElementById('kpi-total').textContent = m.totalTickets ?? 0;
  document.getElementById('kpi-processed').textContent = m.processedTickets ?? 0;
  document.getElementById('kpi-waiting').textContent = m.waitingTickets ?? 0;
  document.getElementById('kpi-switches').textContent = m.contextSwitches ?? 0;

  document.getElementById('kpi-turnaround').textContent = `${(m.avgTurnaroundTime ?? 0).toFixed(1)}ms`;
  document.getElementById('kpi-waiting-time').textContent = `${(m.avgWaitingTime ?? 0).toFixed(1)}ms`;

  const cpu = m.cpuUtilization ?? 0;
  document.getElementById('kpi-cpu').textContent = `${cpu.toFixed(1)}%`;
  document.getElementById('kpi-cpu-bar').style.width = `${Math.min(100, cpu)}%`;

  const totalLoad = (m.queueLoadTier1 ?? 0) + (m.queueLoadTier2 ?? 0) + (m.queueLoadTier3 ?? 0) + (m.queueLoadTier4 ?? 0);
  document.getElementById('kpi-queue-load').textContent = totalLoad;

  const maxLoad = Math.max(1, m.queueLoadTier1, m.queueLoadTier2, m.queueLoadTier3, m.queueLoadTier4);
  setTierLoad('tier1', m.queueLoadTier1, maxLoad);
  setTierLoad('tier2', m.queueLoadTier2, maxLoad);
  setTierLoad('tier3', m.queueLoadTier3, maxLoad);
  setTierLoad('tier4', m.queueLoadTier4, maxLoad);
}

function setTierLoad(tier, count, maxLoad) {
  count = count ?? 0;
  document.getElementById(`count-${tier}`).textContent = count;
  document.getElementById(`load-${tier}`).style.width = `${Math.min(100, (count / maxLoad) * 100)}%`;
}

function renderRecentTickets(tickets) {
  const container = document.getElementById('recent-tickets-list');
  if (!tickets.length) {
    container.innerHTML = '<div class="empty-state">No tickets yet. Create one to get started.</div>';
    return;
  }
  container.innerHTML = tickets.map(t => `
    <a class="ticket-row" href="ticket-detail.html?id=${t.id}">
      <span class="badge ${severityBadgeClass(t.severity)}">${t.severity}</span>
      <div class="ticket-row-info">
        <div class="ticket-row-title">#${t.id} — ${t.issueType} (${t.customer})</div>
        <div class="ticket-row-meta">
          <span class="badge ${statusBadgeClass(t.status)}" style="margin-right:0.4rem;">${t.status}</span>
          ${tierLabel(t.queue)} tier
        </div>
      </div>
    </a>
  `).join('');
}

function renderWaitingTickets(tickets) {
  const container = document.getElementById('waiting-tickets-list');
  if (!tickets.length) {
    container.innerHTML = '<div class="empty-state">Queue is empty. No tickets waiting.</div>';
    return;
  }
  container.innerHTML = tickets.slice(0, 6).map(t => `
    <a class="ticket-row" href="ticket-detail.html?id=${t.id}">
      <span class="badge ${severityBadgeClass(t.severity)}">${tierLabel(t.queue)}</span>
      <div class="ticket-row-info">
        <div class="ticket-row-title">#${t.id} — ${t.issueType} (${t.customer})</div>
        <div class="ticket-row-meta">Waiting ${formatMs(t.waitingTime)} · Customer value ${t.customerValue}/10</div>
      </div>
      <div class="ticket-row-score">
        ${t.priorityScore?.toFixed(1) ?? '—'}
        <small>${t.boosted ? '↑ Aging' : 'Score'}</small>
      </div>
    </a>
  `).join('');
}

async function processNextTicket() {
  const btn = document.getElementById('process-next-btn');
  btn.disabled = true;
  btn.textContent = 'Processing…';
  try {
    const result = await api.get('/tickets/next');
    if (result && result.id) {
      btn.textContent = `Processed #${result.id}`;
    } else {
      btn.textContent = 'Queue empty';
    }
    await loadDashboard();
  } catch (e) {
    btn.textContent = 'Error';
    console.error(e);
  } finally {
    setTimeout(() => {
      btn.disabled = false;
      btn.textContent = 'Process Next Ticket';
    }, 1500);
  }
}

document.addEventListener('DOMContentLoaded', () => {
  loadDashboard();
  document.getElementById('process-next-btn').addEventListener('click', processNextTicket);

  // Live updates
  ehpsSocket.on('DASHBOARD_REFRESH', (data) => {
    if (data) renderMetrics(data);
  });
  ehpsSocket.on('TICKET_PROCESSED', () => {
    loadDashboard();
  });
  ehpsSocket.on('QUEUE_UPDATE', () => {
    loadDashboard();
  });

  // Periodic refresh as fallback if WebSocket is unavailable
  setInterval(loadDashboard, 15000);
});
