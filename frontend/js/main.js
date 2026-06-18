/* ============================================================
   EHPS - Core Shared JavaScript
   API configuration, helper utilities, particle background,
   WebSocket connection, and navbar behavior
   ============================================================ */

const API_BASE = 'http://localhost:8080/api';
const WS_URL = 'ws://localhost:8080/ws/queue';

/* ------------------------------------------------------------
   API Helper Functions
   ------------------------------------------------------------ */
const api = {
  async get(path) {
    const res = await fetch(`${API_BASE}${path}`);
    if (!res.ok) throw new Error(`GET ${path} failed: ${res.status}`);
    return res.json();
  },
  async post(path, body) {
    const res = await fetch(`${API_BASE}${path}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    if (!res.ok) throw new Error(`POST ${path} failed: ${res.status}`);
    return res.json();
  },
  async put(path, body) {
    const res = await fetch(`${API_BASE}${path}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body || {})
    });
    if (!res.ok) throw new Error(`PUT ${path} failed: ${res.status}`);
    return res.json();
  }
};

/* ------------------------------------------------------------
   Formatting Helpers
   ------------------------------------------------------------ */
function formatMs(ms) {
  if (ms == null || isNaN(ms)) return '0ms';
  if (ms < 1000) return `${Math.round(ms)}ms`;
  if (ms < 60000) return `${(ms / 1000).toFixed(1)}s`;
  if (ms < 3600000) return `${Math.floor(ms / 60000)}m ${Math.floor((ms % 60000) / 1000)}s`;
  return `${Math.floor(ms / 3600000)}h ${Math.floor((ms % 3600000) / 60000)}m`;
}

function formatDuration(ms) {
  return formatMs(ms);
}

function severityBadgeClass(sev) {
  switch ((sev || '').toUpperCase()) {
    case 'CRITICAL': return 'badge-critical';
    case 'HIGH': return 'badge-high';
    case 'MEDIUM': return 'badge-medium';
    case 'LOW': return 'badge-low';
    default: return 'badge-low';
  }
}

function statusBadgeClass(status) {
  switch ((status || '').toUpperCase()) {
    case 'WAITING': return 'badge-waiting';
    case 'PROCESSING': return 'badge-processing';
    case 'RESOLVED': return 'badge-resolved';
    default: return 'badge-waiting';
  }
}

function tierLabel(tier) {
  switch (tier) {
    case 'Tier1': return 'Critical';
    case 'Tier2': return 'High';
    case 'Tier3': return 'Medium';
    case 'Tier4': return 'Low';
    default: return tier;
  }
}

function timeAgo(timestamp) {
  if (!timestamp) return '—';
  const diff = Date.now() - timestamp;
  return formatMs(diff) + ' ago';
}

/* ------------------------------------------------------------
   Particle Background Animation
   Lightweight canvas particle field for the "cyber" aesthetic
   ------------------------------------------------------------ */
function initParticles() {
  const canvas = document.getElementById('particles-canvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');

  let width, height, particles;
  const COLORS = ['rgba(0,229,255,', 'rgba(123,97,255,', 'rgba(0,255,163,'];

  function resize() {
    width = canvas.width = window.innerWidth;
    height = canvas.height = window.innerHeight;
  }

  function createParticles() {
    const count = Math.min(70, Math.floor((width * height) / 18000));
    particles = Array.from({ length: count }, () => ({
      x: Math.random() * width,
      y: Math.random() * height,
      r: Math.random() * 1.8 + 0.4,
      vx: (Math.random() - 0.5) * 0.25,
      vy: (Math.random() - 0.5) * 0.25,
      color: COLORS[Math.floor(Math.random() * COLORS.length)],
      alpha: Math.random() * 0.5 + 0.1
    }));
  }

  function tick() {
    ctx.clearRect(0, 0, width, height);
    for (const p of particles) {
      p.x += p.vx;
      p.y += p.vy;
      if (p.x < 0) p.x = width;
      if (p.x > width) p.x = 0;
      if (p.y < 0) p.y = height;
      if (p.y > height) p.y = 0;

      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
      ctx.fillStyle = p.color + p.alpha + ')';
      ctx.fill();
    }
    requestAnimationFrame(tick);
  }

  resize();
  createParticles();
  tick();

  window.addEventListener('resize', () => {
    resize();
    createParticles();
  });
}

/* ------------------------------------------------------------
   WebSocket Connection Manager
   Handles real-time updates from the EHPS scheduler backend
   ------------------------------------------------------------ */
class EHPSSocket {
  constructor() {
    this.ws = null;
    this.listeners = {};
    this.connected = false;
    this.reconnectDelay = 4000;
    this.reconnectTimer = null;
    this.lastStatus = null; // avoid redundant DOM writes
    this.maxAttempts = 5;
    this.attempts = 0;
  }

  connect() {
    // Prevent overlapping connection attempts
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return;
    }

    try {
      this.ws = new WebSocket(WS_URL);

      this.ws.onopen = () => {
        this.connected = true;
        this.attempts = 0;
        this.updateStatusUI(true);
      };

      this.ws.onclose = () => {
        this.connected = false;
        this.updateStatusUI(false);
        this.scheduleReconnect();
      };

      this.ws.onerror = () => {
        this.connected = false;
        this.updateStatusUI(false);
        // onclose will also fire after onerror; don't double-schedule
      };

      this.ws.onmessage = (event) => {
        try {
          const message = JSON.parse(event.data);
          const handlers = this.listeners[message.type] || [];
          handlers.forEach(fn => fn(message.data, message));
        } catch (e) {
          console.warn('WS parse error', e);
        }
      };
    } catch (e) {
      this.updateStatusUI(false);
      this.scheduleReconnect();
    }
  }

  scheduleReconnect() {
    if (this.reconnectTimer) return; // already scheduled
    this.attempts++;
    if (this.attempts > this.maxAttempts) {
      // Stop trying — fall back to API polling only, avoid endless loop
      return;
    }
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      this.connect();
    }, this.reconnectDelay);
  }

  on(eventType, callback) {
    if (!this.listeners[eventType]) this.listeners[eventType] = [];
    this.listeners[eventType].push(callback);
  }

  updateStatusUI(isConnected) {
    const el = document.getElementById('conn-status');
    if (!el) return;
    // Only touch the DOM if the status actually changed - prevents flicker
    if (this.lastStatus === isConnected) return;
    this.lastStatus = isConnected;

    if (isConnected) {
      el.innerHTML = `<span class="dot dot-pulse" style="background:var(--accent); color:var(--accent);"></span> Live`;
      el.style.color = 'var(--accent)';
    } else {
      el.innerHTML = `<span class="dot" style="background:var(--text-muted);"></span> Offline (using API only)`;
      el.style.color = '';
    }
  }
}

const ehpsSocket = new EHPSSocket();

/* ------------------------------------------------------------
   Navbar mobile toggle + active link highlighting
   ------------------------------------------------------------ */
function initNavbar() {
  const toggle = document.querySelector('.nav-toggle');
  const links = document.querySelector('.nav-links');
  if (toggle && links) {
    toggle.addEventListener('click', () => links.classList.toggle('open'));
  }

  // Highlight current page link
  const current = window.location.pathname.split('/').pop() || 'index.html';
  document.querySelectorAll('.nav-links a').forEach(a => {
    const href = a.getAttribute('href');
    if (href === current) a.classList.add('active');
  });
}

/* ------------------------------------------------------------
   Scroll reveal animations
   ------------------------------------------------------------ */
function initRevealAnimations() {
  const elements = document.querySelectorAll('.reveal');
  if (!elements.length) return;

  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        observer.unobserve(entry.target);
      }
    });
  }, { threshold: 0.15 });

  elements.forEach(el => observer.observe(el));
}

/* ------------------------------------------------------------
   Initialize shared components on every page
   ------------------------------------------------------------ */
document.addEventListener('DOMContentLoaded', () => {
  initParticles();
  initNavbar();
  initRevealAnimations();
  ehpsSocket.connect();
});
