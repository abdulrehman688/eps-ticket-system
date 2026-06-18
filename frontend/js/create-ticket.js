/* ============================================================
   Create Ticket Page JavaScript
   EPS process preview (priority/tier from severity) + submit
   ============================================================ */

const PRIORITY_MAP = { CRITICAL: 1, HIGH: 2, MEDIUM: 3, LOW: 4 };
const TIER_NAME_MAP = {
  CRITICAL: 'Tier 1 (Critical)',
  HIGH: 'Tier 2 (High)',
  MEDIUM: 'Tier 3 (Medium)',
  LOW: 'Tier 4 (Low)'
};
const SEVERITY_LABEL = { CRITICAL: 'Critical', HIGH: 'High', MEDIUM: 'Medium', LOW: 'Low' };

const RING_CIRCUMFERENCE = 264; // 2 * PI * 42

function currentSeverity() {
  const sev = document.querySelector('input[name="severity"]:checked');
  return sev ? sev.value : 'MEDIUM';
}

function updatePreview() {
  const severity = currentSeverity();
  const priority = PRIORITY_MAP[severity];
  const atInput = document.getElementById('arrivalTime').value;
  const btInput = document.getElementById('burstTime').value;

  document.getElementById('bd-severity').textContent = SEVERITY_LABEL[severity];
  document.getElementById('bd-priority').textContent = priority;
  document.getElementById('bd-arrival').textContent = atInput === '' ? 'auto' : parseInt(atInput, 10);
  document.getElementById('bd-burst').textContent = btInput === '' ? '4 (default)' : parseInt(btInput, 10);
  document.getElementById('bd-tier').textContent = `Tier ${priority}`;

  document.getElementById('score-value').textContent = priority;
  document.getElementById('predicted-tier').innerHTML = `Will enter <strong>${TIER_NAME_MAP[severity]}</strong>`;

  // Ring fill: more urgent (lower priority number) = fuller ring.
  const urgency = (5 - priority) / 4; // priority 1 -> 1.0, priority 4 -> 0.25
  const ring = document.getElementById('score-ring-fill');
  ring.style.strokeDashoffset = RING_CIRCUMFERENCE - urgency * RING_CIRCUMFERENCE;

  let color = 'var(--accent)';
  if (priority === 1) color = 'var(--danger)';
  else if (priority === 2) color = 'var(--warning)';
  else if (priority === 3) color = 'var(--primary)';
  ring.style.stroke = color;
}

async function submitTicket(e) {
  e.preventDefault();
  const submitBtn = document.getElementById('submit-btn');
  submitBtn.disabled = true;
  submitBtn.textContent = 'Submitting…';

  const form = e.target;
  const severity = currentSeverity();

  const payload = {
    customer: form.customer.value.trim(),
    customerValue: parseInt(form.customerValue.value, 10),
    issueType: form.issueType.value,
    description: form.description.value.trim(),
    severity: severity,
    arrivalTime: form.arrivalTime.value === '' ? 0 : parseInt(form.arrivalTime.value, 10),
    burstTime: form.burstTime.value === '' ? 0 : parseInt(form.burstTime.value, 10)
  };

  try {
    const ticket = await api.post('/tickets/create', payload);
    showResult(ticket);
    form.reset();
    document.getElementById('customerValue-display').textContent = '5';
    document.getElementById('customerValue').value = 5;
    updatePreview();
  } catch (err) {
    alert(`Failed to create ticket. Make sure the backend is running at ${API_BASE}.\n\n${err.message}`);
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = 'Submit Ticket & Schedule';
  }
}

function showResult(ticket) {
  const card = document.getElementById('result-card');
  const content = document.getElementById('result-content');

  content.innerHTML = `
    <div class="breakdown-row">
      <span>Process ID</span>
      <span>#${ticket.id}</span>
    </div>
    <div class="breakdown-row">
      <span>Priority</span>
      <span>${ticket.priority} <small>(1 = highest)</small></span>
    </div>
    <div class="breakdown-row">
      <span>Arrival Time (AT)</span>
      <span>${ticket.arrivalTime}</span>
    </div>
    <div class="breakdown-row">
      <span>Burst Time (BT)</span>
      <span>${ticket.burstTime}</span>
    </div>
    <div class="breakdown-row">
      <span>Assigned Tier</span>
      <span>${tierLabel(ticket.queue)} (${ticket.queue})</span>
    </div>
    <div class="breakdown-row">
      <span>Status</span>
      <span>${ticket.status}</span>
    </div>
  `;
  card.style.display = 'block';
  card.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

document.addEventListener('DOMContentLoaded', () => {
  const rangeInput = document.getElementById('customerValue');
  rangeInput.addEventListener('input', () => {
    document.getElementById('customerValue-display').textContent = rangeInput.value;
  });

  document.querySelectorAll('input[name="severity"]').forEach(input => {
    input.addEventListener('change', updatePreview);
  });
  document.getElementById('arrivalTime').addEventListener('input', updatePreview);
  document.getElementById('burstTime').addEventListener('input', updatePreview);

  document.getElementById('ticket-form').addEventListener('submit', submitTicket);

  updatePreview();
});
