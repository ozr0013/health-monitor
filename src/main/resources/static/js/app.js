let stompClient = null;
let responseChart = null;
let services = [];

function initWebSocket() {
  const socket = new SockJS('/ws');
  stompClient = Stomp.over(socket);
  stompClient.debug = null; // suppress STOMP debug logs

  stompClient.connect({}, () => {
    document.getElementById('last-updated').textContent = 'Connected';

    stompClient.subscribe('/topic/monitor/status', (msg) => {
      const data = JSON.parse(msg.body);
      updateServices(data);
    });

    stompClient.subscribe('/topic/monitor/incidents', (msg) => {
      const data = JSON.parse(msg.body);
      updateIncidents(data);
    });

    // Load initial data
    loadServices();
    loadIncidents();
  }, (error) => {
    document.getElementById('last-updated').textContent = 'Disconnected - retrying...';
    setTimeout(initWebSocket, 5000);
  });
}

async function loadServices() {
  try {
    const res = await fetch('/api/services');
    const data = await res.json();
    updateServices(data);
  } catch (e) {
    console.error('Failed to load services', e);
  }
}

async function loadIncidents() {
  try {
    const res = await fetch('/api/incidents');
    const data = await res.json();
    renderIncidents(data);
  } catch (e) {
    console.error('Failed to load incidents', e);
  }
}

function updateServices(data) {
  services = data;
  renderServices(data);
  updateSummary(data);
  updateChart(data);
  document.getElementById('last-updated').textContent = 'Updated: ' + new Date().toLocaleTimeString();
}

function updateIncidents(data) {
  renderIncidents(data);
}

function renderServices(data) {
  const grid = document.getElementById('services-grid');
  if (!data.length) {
    grid.innerHTML = '<p class="empty-state">No services monitored. Add one above.</p>';
    return;
  }
  grid.innerHTML = data.map(s => {
    const statusClass = s.status.toLowerCase();
    const uptime = s.uptimePercent || 0;
    return `
      <div class="service-card ${statusClass}">
        <div class="service-name">${s.name}</div>
        <div class="service-url">${s.url}</div>
        <div class="service-status">
          <span class="status-badge ${statusClass}">${s.status}</span>
          <span class="response-time">Last: <span>${s.lastResponseTimeMs || 0}ms</span></span>
        </div>
        <div class="percentiles">
          <div class="percentile-item">p50: <span>${s.p50}ms</span></div>
          <div class="percentile-item">p95: <span>${s.p95}ms</span></div>
          <div class="percentile-item">p99: <span>${s.p99}ms</span></div>
        </div>
        <div class="service-meta">
          <span>${s.lastCheckedAt ? 'Checked: ' + new Date(s.lastCheckedAt).toLocaleTimeString() : 'Not checked yet'}</span>
          <span>${uptime.toFixed(1)}% uptime</span>
        </div>
        <div class="uptime-bar">
          <div class="uptime-fill" style="width:${uptime}%"></div>
        </div>
      </div>
    `;
  }).join('');
}

function updateSummary(data) {
  document.getElementById('total-count').textContent = data.length;
  document.getElementById('healthy-count').textContent = data.filter(s => s.status === 'HEALTHY').length;
  document.getElementById('degraded-count').textContent = data.filter(s => s.status === 'DEGRADED').length;
  document.getElementById('down-count').textContent = data.filter(s => s.status === 'DOWN').length;
}

function updateChart(data) {
  const labels = data.map(s => s.name);
  const p50 = data.map(s => s.p50);
  const p95 = data.map(s => s.p95);
  const p99 = data.map(s => s.p99);

  const ctx = document.getElementById('response-chart');
  if (!ctx) return;

  if (responseChart) {
    responseChart.data.labels = labels;
    responseChart.data.datasets[0].data = p50;
    responseChart.data.datasets[1].data = p95;
    responseChart.data.datasets[2].data = p99;
    responseChart.update();
    return;
  }

  responseChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels,
      datasets: [
        { label: 'p50', data: p50, backgroundColor: 'rgba(99,102,241,0.7)' },
        { label: 'p95', data: p95, backgroundColor: 'rgba(245,158,11,0.7)' },
        { label: 'p99', data: p99, backgroundColor: 'rgba(239,68,68,0.7)' }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { labels: { color: '#e2e2f0', font: { size: 10 } } } },
      scales: {
        x: { ticks: { color: '#6b7280', font: { size: 9 } }, grid: { color: '#2a2a3a' } },
        y: { ticks: { color: '#6b7280', font: { size: 9 } }, grid: { color: '#2a2a3a' } }
      }
    }
  });
}

function renderIncidents(incidents) {
  const container = document.getElementById('incidents-list');
  if (!incidents.length) {
    container.innerHTML = '<div class="empty-state">No incidents</div>';
    return;
  }
  container.innerHTML = incidents.slice(0, 10).map(i => `
    <div class="incident-item ${i.status.toLowerCase()}">
      <div style="display:flex;justify-content:space-between;align-items:flex-start">
        <div class="incident-name">${i.title}</div>
        <span class="incident-status-badge ${i.status.toLowerCase()}">${i.status}</span>
      </div>
      <div class="incident-time">${i.startedAt ? new Date(i.startedAt).toLocaleString() : ''}</div>
    </div>
  `).join('');
}

async function triggerCheck() {
  try {
    const res = await fetch('/api/check', { method: 'POST' });
    const data = await res.json();
    updateServices(data);
  } catch (e) {
    console.error('Check failed', e);
  }
}

function showAddService() {
  document.getElementById('add-modal').style.display = 'flex';
}

function closeAddModal() {
  document.getElementById('add-modal').style.display = 'none';
}

async function addService(e) {
  e.preventDefault();
  const name = document.getElementById('svc-name').value;
  const url = document.getElementById('svc-url').value;
  const description = document.getElementById('svc-desc').value;

  try {
    const res = await fetch('/api/services', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name, url, description })
    });
    if (res.ok) {
      closeAddModal();
      document.getElementById('svc-name').value = '';
      document.getElementById('svc-url').value = '';
      document.getElementById('svc-desc').value = '';
      loadServices();
    } else {
      const err = await res.json();
      document.getElementById('add-error').textContent = JSON.stringify(err.errors || err.message);
    }
  } catch (e) {
    document.getElementById('add-error').textContent = 'Failed to add service';
  }
}

document.addEventListener('DOMContentLoaded', () => {
  initWebSocket();
});
