/* ============================================================
   Analytics Page JavaScript
   Fetches /api/metrics and /api/queues, renders all charts
   ============================================================ */

let lastMetrics = null;
let lastQueues = null;

async function loadAnalytics() {
  try {
    const [metrics, queues] = await Promise.all([
      api.get('/metrics'),
      api.get('/queues')
    ]);
    lastMetrics = metrics;
    lastQueues = queues;
    renderAll();
  } catch (e) {
    document.querySelector('.container').innerHTML += `
      <div class="empty-state">Could not connect to backend at ${API_BASE}. Make sure the Spring Boot server is running on port 8080.</div>`;
  }
}

function renderAll() {
  if (!lastMetrics) return;
  renderTimesChart(lastMetrics);
  renderCpuChart(lastMetrics);
  renderDistributionChart(lastQueues);
  renderComparisonChart(lastMetrics);
  renderSummaryTable(lastMetrics);
}

function renderTimesChart(m) {
  const canvas = document.getElementById('chart-times');
  drawGroupedBarChart(canvas, [
    { label: 'No Aging', values: [
      { value: m.mqapsTurnaround, color: ChartColors.muted },
      { value: m.mqapsWaiting, color: ChartColors.secondary }
    ]},
    { label: 'EPS', values: [
      { value: m.avgTurnaroundTime, color: ChartColors.primary },
      { value: m.avgWaitingTime, color: ChartColors.accent }
    ]}
  ]);
}

function renderCpuChart(m) {
  const canvas = document.getElementById('chart-cpu');
  drawDonutChart(canvas, [
    { label: 'Utilized', value: m.cpuUtilization, color: ChartColors.accent },
    { label: 'Idle', value: Math.max(0, 100 - m.cpuUtilization), color: 'rgba(255,255,255,0.06)' }
  ]);
}

function renderDistributionChart(queues) {
  const canvas = document.getElementById('chart-distribution');
  if (!queues) {
    canvas.getContext('2d').fillText('No data', 10, 20);
    return;
  }
  const colors = { Tier1: ChartColors.danger, Tier2: ChartColors.warning, Tier3: ChartColors.primary, Tier4: ChartColors.accent };
  drawDonutChart(canvas, queues.map(q => ({
    label: q.label,
    value: q.tickets.length,
    color: colors[q.tierName] || ChartColors.muted
  })));
}

function renderComparisonChart(m) {
  const canvas = document.getElementById('chart-comparison');
  drawComparisonChart(canvas, [
    { label: 'Turnaround', mqaps: m.mqapsTurnaround, ehps: m.avgTurnaroundTime, unit: '' },
    { label: 'Waiting', mqaps: m.mqapsWaiting, ehps: m.avgWaitingTime, unit: '' },
    { label: 'Ctx Switches', mqaps: m.mqapsContextSwitches, ehps: m.contextSwitches, unit: '' },
    { label: 'CPU Util.', mqaps: m.mqapsCpuUtilization, ehps: m.cpuUtilization, unit: '%' }
  ]);
}

function renderSummaryTable(m) {
  const rows = [
    { name: 'Avg Turnaround Time', mqaps: `${m.mqapsTurnaround}`, ehps: `${m.avgTurnaroundTime.toFixed(2)}`,
      improvement: pctChange(m.mqapsTurnaround, m.avgTurnaroundTime, true) },
    { name: 'Avg Waiting Time', mqaps: `${m.mqapsWaiting}`, ehps: `${m.avgWaitingTime.toFixed(2)}`,
      improvement: pctChange(m.mqapsWaiting, m.avgWaitingTime, true) },
    { name: 'Context Switches', mqaps: `${m.mqapsContextSwitches}`, ehps: `${m.contextSwitches}`,
      improvement: pctChange(m.mqapsContextSwitches, m.contextSwitches, true) },
    { name: 'Starvation Count', mqaps: `—`, ehps: `${m.starvationCount ?? 0}`,
      improvement: (m.starvationCount === 0 ? 'no starvation' : `${m.starvationCount} starved`) }
  ];

  document.getElementById('summary-table-body').innerHTML = rows.map(r => `
    <tr>
      <td>${r.name}</td>
      <td>${r.mqaps}</td>
      <td>${r.ehps}</td>
      <td class="improvement-positive">${r.improvement}</td>
    </tr>
  `).join('');
}

/**
 * For "lowerIsBetter" metrics (turnaround, waiting, context switches),
 * a decrease is an improvement. For others (CPU utilization), an
 * increase is an improvement.
 */
function pctChange(oldVal, newVal, lowerIsBetter) {
  if (oldVal === 0) return '—';
  const change = ((newVal - oldVal) / oldVal) * 100;
  const improved = lowerIsBetter ? change < 0 : change > 0;
  const arrow = change < 0 ? '↓' : '↑';
  return `${arrow} ${Math.abs(change).toFixed(1)}% ${improved ? 'better' : 'worse'}`;
}

document.addEventListener('DOMContentLoaded', () => {
  loadAnalytics();

  ehpsSocket.on('DASHBOARD_REFRESH', (data) => {
    if (data) {
      lastMetrics = { ...lastMetrics, ...data };
      renderAll();
    }
  });

  ehpsSocket.on('QUEUE_UPDATE', () => loadAnalytics());

  // Re-render on resize for responsive canvas
  window.addEventListener('resize', () => {
    clearTimeout(window._analyticsResizeTimer);
    window._analyticsResizeTimer = setTimeout(renderAll, 200);
  });

  setInterval(loadAnalytics, 15000);
});
