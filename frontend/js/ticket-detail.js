/* ============================================================
   Ticket Detail Page JavaScript
   Loads a single ticket by ID (from URL query param) and renders
   timeline, history, escalation status, and EHPS score breakdown.
   ============================================================ */

function getTicketIdFromUrl() {
  const params = new URLSearchParams(window.location.search);
  return params.get('id');
}

async function loadTicketDetail() {
  const id = getTicketIdFromUrl();
  if (!id) {
    renderError('No ticket ID provided. Navigate here from the Dashboard or Queues page.');
    return;
  }

  try {
    const ticket = await api.get(`/tickets/${id}`);
    renderTicket(ticket);
  } catch (e) {
    renderError(`Ticket #${id} not found, or backend at ${API_BASE} is unreachable.`);
  }
}

function renderError(message) {
  document.getElementById('ticket-title').textContent = 'Ticket Not Found';
  document.getElementById('ticket-content').innerHTML = `<div class="empty-state">${message}</div>`;
}

function fmtU(v) {
  if (v == null || isNaN(v)) return '—';
  return Math.round(v);
}

function renderTicket(t) {
  document.getElementById('ticket-title').textContent = `#${t.id} — ${t.issueType}`;

  const isResolved = t.status === 'RESOLVED';
  const isProcessing = t.status === 'PROCESSING';
  const isWaiting = t.status === 'WAITING';

  const aged = (t.promotions || 0) > 0;
  const effPriority = t.effectivePriority ?? t.priority;

  const content = document.getElementById('ticket-content');
  content.innerHTML = `
    <div class="detail-grid">
      <div>
        <!-- Overview -->
        <div class="glass-card detail-section reveal">
          <div class="flex justify-between items-center mb-md">
            <h3>Overview</h3>
            <span class="badge ${statusBadgeClass(t.status)}">${t.status}</span>
          </div>
          <div class="score-panel-row"><span>Customer</span><span>${t.customer}</span></div>
          <div class="score-panel-row"><span>Severity</span><span><span class="badge ${severityBadgeClass(t.severity)}">${t.severity}</span></span></div>
          <div class="score-panel-row"><span>Original Priority</span><span>${t.priority} <small>(lower = higher)</small></span></div>
          <div class="score-panel-row"><span>Effective Priority</span><span>${effPriority}${aged ? ` <small>↑ aged from ${t.priority}</small>` : ''}</span></div>
          <div class="score-panel-row"><span>Current Tier</span><span>${tierLabel(t.queue)} (${t.queue})</span></div>
          <div class="score-panel-row"><span>Assigned Agent</span><span>${t.assignedAgent || '—'}</span></div>
        </div>

        <!-- Process Attributes -->
        <div class="glass-card detail-section reveal">
          <h3>Process Attributes</h3>
          <div class="score-panel-row"><span>PID</span><span>${t.id}</span></div>
          <div class="score-panel-row"><span>Arrival Time (AT)</span><span>${fmtU(t.arrivalTime)}</span></div>
          <div class="score-panel-row"><span>Burst Time (BT)</span><span>${fmtU(t.burstTime)}</span></div>
          <div class="score-panel-row"><span>Priority</span><span>${t.priority}</span></div>
          <div class="score-panel-row"><span>Remaining Time (RT)</span><span>${fmtU(t.remainingTime)}</span></div>
        </div>

        <!-- Description -->
        <div class="glass-card detail-section reveal">
          <h3>Description</h3>
          <div class="detail-description mt-sm">${escapeHtml(t.description || 'No description provided.')}</div>
        </div>

        <!-- Timeline -->
        <div class="glass-card detail-section reveal">
          <h3>Timeline</h3>
          <div class="timeline mt-md">
            <div class="timeline-item done">
              <div class="timeline-dot"></div>
              <div class="timeline-title">Process Arrived</div>
              <div class="timeline-time">t = ${fmtU(t.arrivalTime)}</div>
              <div class="timeline-desc">Entered the ready queue at ${tierLabel(t.queue)} (priority ${t.priority}).</div>
            </div>
            <div class="timeline-item done">
              <div class="timeline-dot"></div>
              <div class="timeline-title">First Started (ST)</div>
              <div class="timeline-time">t = ${fmtU(t.startingTime)}</div>
              <div class="timeline-desc">First CPU dispatch. Response time = ST − AT = ${fmtU(t.responseTime)}.</div>
            </div>
            <div class="timeline-item ${isResolved ? 'done' : 'pending'}">
              <div class="timeline-dot"></div>
              <div class="timeline-title">Completed (CT)</div>
              <div class="timeline-time">t = ${fmtU(t.completionTime)}</div>
              <div class="timeline-desc">Turnaround = WT + BT = ${fmtU(t.turnaroundTime)}.</div>
            </div>
          </div>
        </div>
      </div>

      <div>
        <!-- Schedule Metrics -->
        <div class="glass-card detail-section reveal">
          <div class="big-score">
            <div class="big-score-value">${fmtU(t.turnaroundTime)}</div>
            <div class="big-score-label">Turnaround Time (TAT)</div>
          </div>
          <div class="score-panel-row"><span>Starting Time (ST)</span><span>${fmtU(t.startingTime)}</span></div>
          <div class="score-panel-row"><span>Completion Time (CT)</span><span>${fmtU(t.completionTime)} <small>= ST + BT</small></span></div>
          <div class="score-panel-row"><span>Waiting Time (WT)</span><span>${fmtU(t.waitingTime)} <small>= ST − AT</small></span></div>
          <div class="score-panel-row"><span>Turnaround Time (TAT)</span><span>${fmtU(t.turnaroundTime)} <small>= WT + BT</small></span></div>
          <div class="score-panel-row"><span>Response Time</span><span>${fmtU(t.responseTime)}</span></div>
        </div>

        <!-- Aging / Starvation -->
        <div class="glass-card detail-section reveal">
          <h3>Aging</h3>
          ${aged ? `
            <div class="escalation-banner">
              ⚠ This process received <strong>${t.promotions}</strong> aging boost(s): its effective priority improved from <strong>${t.priority}</strong> to <strong>${effPriority}</strong>, preventing starvation.
            </div>
          ` : `
            <div class="escalation-banner none">
              No aging applied yet — this process is being scheduled within its expected window.
            </div>
          `}
        </div>

        <!-- Status / actions -->
        <div class="glass-card detail-section reveal">
          <h3>Status</h3>
          <div class="score-panel-row"><span>Status</span><span>${t.status}</span></div>
          <div class="action-row">
            ${isProcessing ? `<button class="btn btn-accent w-full" id="resolve-btn">Mark Resolved</button>` : ''}
            ${isWaiting ? `<a href="dashboard.html" class="btn btn-outline w-full">Process from Dashboard</a>` : ''}
            ${isResolved ? `<a href="queues.html" class="btn btn-outline w-full">Back to Queues</a>` : ''}
          </div>
        </div>
      </div>
    </div>
  `;

  // The cards are injected after main.js's initRevealAnimations() has already
  // run, so nothing is observing them — mark them visible directly, otherwise
  // they stay at opacity:0 and the page looks blank.
  content.querySelectorAll('.reveal').forEach(el => el.classList.add('visible'));

  const resolveBtn = document.getElementById('resolve-btn');
  if (resolveBtn) {
    resolveBtn.addEventListener('click', async () => {
      resolveBtn.disabled = true;
      resolveBtn.textContent = 'Resolving…';
      try {
        await api.put(`/tickets/${t.id}/resolve`);
        await loadTicketDetail();
      } catch (e) {
        resolveBtn.textContent = 'Error';
        resolveBtn.disabled = false;
      }
    });
  }
}

function escapeHtml(str) {
  const div = document.createElement('div');
  div.textContent = str;
  return div.innerHTML;
}

document.addEventListener('DOMContentLoaded', () => {
  loadTicketDetail();

  ehpsSocket.on('TICKET_PROCESSED', (data) => {
    const id = getTicketIdFromUrl();
    if (data && String(data.id) === String(id)) {
      loadTicketDetail();
    }
  });
});
