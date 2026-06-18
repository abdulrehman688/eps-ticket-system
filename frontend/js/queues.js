/* ============================================================
   Queue Visualization Page JavaScript
   Renders 4 animated tier queues from /api/queues
   ============================================================ */

const TIER_CLASS = { Tier1: 'tier-1', Tier2: 'tier-2', Tier3: 'tier-3', Tier4: 'tier-4' };
const TIER_BADGE = { Tier1: 'badge-critical', Tier2: 'badge-high', Tier3: 'badge-medium', Tier4: 'badge-low' };
const TIER_FILL = { Tier1: 'fill-critical', Tier2: 'fill-high', Tier3: 'fill-medium', Tier4: 'fill-low' };

async function loadQueues() {
  try {
    const snapshots = await api.get('/queues');
    renderQueues(snapshots);
  } catch (e) {
    document.getElementById('queues-grid').innerHTML =
      `<div class="empty-state" style="grid-column: 1 / -1;">
        Could not connect to backend at ${API_BASE}.<br>Make sure the Spring Boot server is running on port 8080.
       </div>`;
  }
}

function renderQueues(snapshots) {
  const grid = document.getElementById('queues-grid');
  grid.innerHTML = '';

  snapshots.forEach(snapshot => {
    const tierClass = TIER_CLASS[snapshot.tierName] || 'tier-4';
    const badgeClass = TIER_BADGE[snapshot.tierName] || 'badge-low';
    const fillClass = TIER_FILL[snapshot.tierName] || 'fill-low';

    const column = document.createElement('div');
    column.className = 'queue-column';
    column.innerHTML = `
      <div class="queue-column-header ${tierClass}">
        <span class="badge ${badgeClass}">${snapshot.tierName}</span>
        <div class="queue-column-title">${snapshot.label}</div>
        <div class="queue-column-target">Target: ${formatMs(snapshot.targetTimeMs)}</div>
        <div class="queue-column-count">${snapshot.tickets.length}</div>
      </div>
      <div class="queue-cards" data-tier="${snapshot.tierName}"></div>
    `;
    grid.appendChild(column);

    const cardsContainer = column.querySelector('.queue-cards');
    if (!snapshot.tickets.length) {
      cardsContainer.innerHTML = '<div class="queue-empty">No tickets in this tier</div>';
      return;
    }

    snapshot.tickets.forEach((ticket, idx) => {
      const progress = Math.min(100, (ticket.waitingTime / snapshot.targetTimeMs) * 100);
      const card = document.createElement('a');
      card.href = `ticket-detail.html?id=${ticket.id}`;
      card.className = 'queue-ticket-card' + (ticket.boosted ? ' boosted' : '');
      card.style.textDecoration = 'none';
      card.style.color = 'inherit';
      card.innerHTML = `
        ${ticket.boosted ? '<span class="qt-aging-tag">↑ Aging Boost</span>' : ''}
        <div class="qt-header">
          <span class="qt-position">#${idx + 1}</span>
          <span class="qt-score ${ticket.boosted ? 'boost' : ''}">${ticket.priorityScore?.toFixed(1) ?? '—'}</span>
        </div>
        <div class="qt-title">#${ticket.id} ${ticket.issueType}</div>
        <div class="qt-meta">
          <span>${ticket.customer}</span>
          <span>${formatMs(ticket.waitingTime)}</span>
        </div>
        <div class="qt-progress">
          <div class="qt-progress-fill ${fillClass}" style="width:${progress.toFixed(0)}%"></div>
        </div>
      `;
      cardsContainer.appendChild(card);
    });
  });
}

document.addEventListener('DOMContentLoaded', () => {
  loadQueues();

  ehpsSocket.on('QUEUE_UPDATE', (data) => {
    if (!data) return;
    // data is a map of tierName -> [tickets]; transform to snapshot array
    const snapshots = Object.entries(data).map(([tierName, tickets]) => ({
      tierName,
      label: tierLabel(tierName),
      targetTimeMs: targetForTier(tierName),
      tickets
    }));
    renderQueues(snapshots);
  });

  ehpsSocket.on('TICKET_PROCESSED', () => loadQueues());

  setInterval(loadQueues, 10000);
});

function targetForTier(tier) {
  switch (tier) {
    case 'Tier1': return 15 * 60 * 1000;
    case 'Tier2': return 60 * 60 * 1000;
    case 'Tier3': return 4 * 60 * 60 * 1000;
    case 'Tier4': return 24 * 60 * 60 * 1000;
    default: return 24 * 60 * 60 * 1000;
  }
}
