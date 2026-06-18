/* ============================================================
   Admin Dashboard JavaScript
   Agent management, queue control, algorithm monitor, ticket
   resolution table.
   ============================================================ */

const AGENT_STATUS_CLASS = { AVAILABLE: 'status-available', BUSY: 'status-busy', OFFLINE: 'status-offline' };

async function loadAgents() {
  try {
    const agents = await api.get('/agents');
    renderAgents(agents);
  } catch (e) {
    document.getElementById('agents-list').innerHTML =
      `<div class="empty-state">Could not load agents. Is the backend running?</div>`;
  }
}

function renderAgents(agents) {
  const container = document.getElementById('agents-list');
  if (!agents.length) {
    container.innerHTML = '<div class="empty-state">No agents configured.</div>';
    return;
  }
  container.innerHTML = agents.map(a => `
    <div class="agent-row">
      <div class="agent-info">
        <div class="agent-avatar">${a.name.split(' ').map(p => p[0]).join('').slice(0,2)}</div>
        <div>
          <div class="agent-name">${a.name}</div>
          <div class="agent-meta">${a.resolvedCount} resolved · ${a.currentTicketId ? `Working on #${a.currentTicketId}` : 'No active ticket'}</div>
        </div>
      </div>
      <span class="agent-status-badge ${AGENT_STATUS_CLASS[a.status] || 'status-offline'}">${a.status}</span>
    </div>
  `).join('');
}

function loadWeights() {
  // EPS uses pure preemptive priority + aging (no weighted formula).
  // These mirror the values in backend/data/settings.json.
  const params = [
    { label: 'Mode', value: 'Preemptive' },
    { label: 'Priority Source', value: 'Severity' },
    { label: 'Aging Interval', value: '3 units' },
    { label: 'Aging Boost', value: '−1' },
    { label: 'Starvation Limit', value: '6 units' }
  ];
  document.getElementById('weights-grid').innerHTML = params.map(p => `
    <div class="weight-item">
      <div class="weight-value">${p.value}</div>
      <div class="weight-label">${p.label}</div>
    </div>
  `).join('');
}

async function loadAdminTickets() {
  try {
    const tickets = await api.get('/tickets');
    renderAdminTickets(tickets);
  } catch (e) {
    document.getElementById('admin-tickets-body').innerHTML =
      `<tr><td colspan="8" class="text-center">Could not connect to backend at ${API_BASE}</td></tr>`;
  }
}

function renderAdminTickets(tickets) {
  const body = document.getElementById('admin-tickets-body');
  if (!tickets.length) {
    body.innerHTML = '<tr><td colspan="8" class="text-center">No tickets yet.</td></tr>';
    return;
  }

  // Sort: WAITING/PROCESSING first (by score desc), then RESOLVED
  const sorted = [...tickets].sort((a, b) => {
    const rank = s => s === 'RESOLVED' ? 1 : 0;
    if (rank(a.status) !== rank(b.status)) return rank(a.status) - rank(b.status);
    // Lower effective priority number = more important = first.
    return (a.effectivePriority || 99) - (b.effectivePriority || 99);
  });

  body.innerHTML = sorted.map(t => `
    <tr>
      <td>#${t.id}</td>
      <td>${t.customer}</td>
      <td>${t.issueType}</td>
      <td><span class="badge ${severityBadgeClass(t.severity)}">${t.severity}</span></td>
      <td>${tierLabel(t.queue)}</td>
      <td>${t.effectivePriority ?? t.priority ?? '—'}${(t.promotions > 0) ? ' <small>↑</small>' : ''}</td>
      <td><span class="badge ${statusBadgeClass(t.status)}">${t.status}</span></td>
      <td>
        ${t.status === 'WAITING' ? `<button class="btn btn-sm btn-outline assign-btn" data-id="${t.id}">Assign</button>` : ''}
        ${t.status === 'PROCESSING' ? `<button class="btn btn-sm btn-accent resolve-btn" data-id="${t.id}">Resolve</button>` : ''}
        ${t.status === 'RESOLVED' ? `<a class="btn btn-sm btn-outline" href="ticket-detail.html?id=${t.id}">View</a>` : ''}
      </td>
    </tr>
  `).join('');

  body.querySelectorAll('.resolve-btn').forEach(btn => {
    btn.addEventListener('click', async () => {
      btn.disabled = true;
      btn.textContent = '…';
      try {
        await api.put(`/tickets/${btn.dataset.id}/resolve`);
        await refreshAll();
      } catch (e) {
        btn.textContent = 'Error';
      }
    });
  });

  body.querySelectorAll('.assign-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      // Assignment happens automatically via /api/tickets/next (dequeue),
      // so guide the admin to use the Process Next action.
      btn.textContent = 'Use "Process Next" →';
      setTimeout(() => { btn.textContent = 'Assign'; }, 2000);
    });
  });
}

async function processNext() {
  const btn = document.getElementById('admin-process-next');
  btn.disabled = true;
  btn.textContent = 'Processing…';
  try {
    const result = await api.get('/tickets/next');
    const container = document.getElementById('last-processed');
    if (result && result.id) {
      container.innerHTML = `
        <div class="agent-row">
          <div>
            <div class="agent-name">#${result.id} — ${result.issueType}</div>
            <div class="agent-meta">Assigned to ${result.assignedAgent || 'N/A'} · Priority ${result.effectivePriority ?? result.priority ?? '—'} · ${tierLabel(result.queue)}</div>
          </div>
          <span class="badge ${statusBadgeClass(result.status)}">${result.status}</span>
        </div>
      `;
    } else {
      container.innerHTML = '<div class="empty-state">No waiting tickets in queue.</div>';
    }
    await refreshAll();
  } catch (e) {
    console.error(e);
  } finally {
    btn.disabled = false;
    btn.textContent = '▶ Process Next Ticket';
  }
}

async function refreshAll() {
  await Promise.all([loadAgents(), loadAdminTickets()]);
}

document.addEventListener('DOMContentLoaded', () => {
  loadAgents();
  loadWeights();
  loadAdminTickets();

  document.getElementById('admin-process-next').addEventListener('click', processNext);
  document.getElementById('admin-refresh').addEventListener('click', refreshAll);

  ehpsSocket.on('TICKET_PROCESSED', refreshAll);
  ehpsSocket.on('QUEUE_UPDATE', loadAdminTickets);
  ehpsSocket.on('DASHBOARD_REFRESH', loadAgents);

  setInterval(refreshAll, 15000);
});
