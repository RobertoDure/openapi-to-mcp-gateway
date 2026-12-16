/* Admin console for the OpenAPI → MCP gateway.
   No build step, no third-party runtime. All dynamic values are escaped. */

const STORAGE = {
  token: 'mcpgw.adminToken',
  tenant: 'mcpgw.tenant',
  theme: 'mcpgw.theme',
};

const state = {
  token: localStorage.getItem(STORAGE.token) || '',
  tenant: localStorage.getItem(STORAGE.tenant) || '',
  view: 'overview',
  gateways: [],
  gatewayTotal: 0,
  gatewayPage: 0,
  gatewayPageSize: 10,
  gatewayQuery: '',
  audit: { entries: [], total: 0, page: 0, size: 20 },
  auditFilters: { gatewayId: '', agentId: '', from: '', to: '' },
  connected: false,
  health: 'unknown',
  createSource: 'url',
  tools: [],
  toolsGateway: null,
  schemaJson: '',
  confirm: null,
  busy: new Set(),
};

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

const esc = (value) =>
  String(value ?? '').replace(/[&<>"']/g, (char) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  }[char]));

const icon = (name, cls = '') =>
  `<svg class="${cls}" aria-hidden="true"><use href="#i-${name}"/></svg>`;

const el = (tag, attrs = {}, children = []) => {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value == null || value === false) continue;
    if (key === 'class') node.className = value;
    else if (key === 'text') node.textContent = value;
    else if (key === 'html') node.innerHTML = value;
    else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2), value);
    else node.setAttribute(key, value === true ? '' : value);
  }
  for (const child of [].concat(children)) {
    if (child == null) continue;
    node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
  return node;
};

const fmtNumber = (value) => new Intl.NumberFormat().format(Number(value || 0));

const fmtDate = (value) => {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';
  return new Intl.DateTimeFormat(undefined, {
    month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit',
  }).format(date);
};

const fmtRelative = (value) => {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  const diff = date.getTime() - Date.now();
  const units = [['year', 31536000000], ['month', 2592000000], ['day', 86400000],
    ['hour', 3600000], ['minute', 60000]];
  for (const [unit, ms] of units) {
    if (Math.abs(diff) >= ms) {
      return new Intl.RelativeTimeFormat(undefined, { numeric: 'auto' })
        .format(Math.round(diff / ms), unit);
    }
  }
  return 'just now';
};

const shortId = (value) => (value ? String(value).slice(0, 8) : '—');

const statusBadge = (status) => {
  const map = {
    READY: ['badge-success', 'Ready'],
    IMPORTING: ['badge-info', 'Importing'],
    FAILED: ['badge-danger', 'Failed'],
  };
  const [cls, label] = map[status] || ['badge', status || 'Unknown'];
  return `<span class="badge ${cls}"><span class="dot"></span>${esc(label)}</span>`;
};

const outcomeBadge = (outcome) => {
  const map = {
    SUCCESS: 'badge-success',
    THROTTLED: 'badge-warn',
    INVALID_ARGUMENTS: 'badge-warn',
    SCOPE_DENIED: 'badge-danger',
    NOT_FOUND: 'badge-danger',
    UPSTREAM_ERROR: 'badge-danger',
    UPSTREAM_UNAVAILABLE: 'badge-danger',
  };
  return `<span class="badge ${map[outcome] || 'badge'}">${esc(outcome || 'UNKNOWN')}</span>`;
};

/* ---------------- API ---------------- */

class ApiError extends Error {
  constructor(status, body) {
    const detail = body && typeof body === 'object'
      ? body.detail || body.title || body.message
      : (typeof body === 'string' && body ? body : null);
    super(detail || `Request failed with status ${status}`);
    this.name = 'ApiError';
    this.status = status;
    this.body = body;
    this.code = body && typeof body === 'object' ? body.code : null;
  }
}

async function api(path, options = {}) {
  if (!state.tenant) throw new ApiError(0, 'Set a tenant before calling the admin API.');
  const headers = { Accept: 'application/json', ...(options.headers || {}) };
  if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json';
  if (state.token) headers.Authorization = `Bearer ${state.token}`;
  headers['X-Tenant-Id'] = state.tenant;

  let response;
  try {
    response = await fetch(path, { ...options, headers });
  } catch (error) {
    throw new ApiError(0, 'The gateway is unreachable. Check that it is running.');
  }

  const type = response.headers.get('content-type') || '';
  let body = null;
  if (response.status !== 204) {
    const text = await response.text();
    if (text) {
      if (type.includes('json')) {
        try { body = JSON.parse(text); } catch { body = text; }
      } else body = text;
    }
  }
  if (!response.ok) throw new ApiError(response.status, body);
  return body;
}

/* ---------------- Toasts & dialogs ---------------- */

function toast(type, title, message = '') {
  const iconName = type === 'success' ? 'check' : type === 'error' ? 'alert' : 'spark';
  const node = el('div', { class: `toast ${type}`, html: `${icon(iconName)}<div><strong>${esc(title)}</strong>${message ? `<span>${esc(message)}</span>` : ''}</div>` });
  $('#toasts').append(node);
  setTimeout(() => {
    node.style.opacity = '0';
    node.style.transform = 'translateY(6px)';
    setTimeout(() => node.remove(), 180);
  }, 4800);
}

function openModal(id) {
  const overlay = document.getElementById(id);
  if (!overlay) return;
  overlay.hidden = false;
  document.body.style.overflow = 'hidden';
  const focusable = overlay.querySelector('input, textarea, select, button');
  if (focusable) setTimeout(() => focusable.focus(), 40);
}

function closeModal(id) {
  const overlay = document.getElementById(id);
  if (!overlay) return;
  overlay.hidden = true;
  if (!$$('.overlay:not([hidden])').length) document.body.style.overflow = '';
}

function setBusy(button, busy, label) {
  if (!button) return;
  if (button.classList.contains('icon-btn')) {
    button.disabled = busy;
    button.classList.toggle('is-busy', busy);
    button.setAttribute('aria-busy', String(busy));
    return;
  }
  if (busy) {
    button.dataset.original = button.innerHTML;
    button.disabled = true;
    button.innerHTML = `<span class="spinner"></span><span>${esc(label || 'Working…')}</span>`;
  } else {
    button.disabled = false;
    if (button.dataset.original) button.innerHTML = button.dataset.original;
  }
}

async function copyText(value, label = 'Copied') {
  try {
    await navigator.clipboard.writeText(value);
    toast('success', label);
  } catch {
    const area = document.createElement('textarea');
    area.value = value;
    area.setAttribute('readonly', '');
    area.style.position = 'fixed';
    area.style.opacity = '0';
    document.body.append(area);
    area.select();
    document.execCommand('copy');
    area.remove();
    toast('success', label);
  }
}

/* ---------------- Connection ---------------- */

function loadStoredConnection() {
  const form = $('#connectionForm');
  form.elements.token.value = state.token;
  form.elements.tenant.value = state.tenant;
  updateConnectionChrome();
}

function updateConnectionChrome() {
  const tenantPill = $('#tenantPill');
  tenantPill.textContent = state.tenant
    ? (state.tenant.length > 14 ? `Tenant …${state.tenant.slice(-6)}` : `Tenant ${state.tenant}`)
    : 'No tenant';
  tenantPill.title = state.tenant || 'No tenant selected';
  tenantPill.classList.toggle('ok', Boolean(state.tenant));

  const pill = $('#connPill');
  const label = pill.querySelector('span:last-child');
  const dot = pill.querySelector('.dot');
  dot.className = 'dot';
  if (!state.tenant) {
    label.textContent = 'Not configured';
    dot.classList.add('warn');
  } else if (state.connected) {
    label.textContent = 'Connected';
    dot.classList.add('ok');
  } else {
    label.textContent = 'Disconnected';
    dot.classList.add('bad');
  }
}

async function checkHealth() {
  const dot = $('#healthDot');
  const text = $('#healthText');
  try {
    const response = await fetch('/actuator/health', { headers: { Accept: 'application/json' } });
    const body = await response.json().catch(() => ({}));
    const status = String(body.status || '').toUpperCase();
    state.health = status === 'UP' ? 'up' : status || 'unknown';
    dot.className = `dot ${state.health === 'up' ? 'ok' : 'bad'}`;
    text.textContent = state.health === 'up' ? 'Platform healthy' : `Platform ${state.health.toLowerCase()}`;
    $('#statHealth').textContent = state.health === 'up' ? 'Healthy' : state.health === 'unknown' ? 'Unknown' : 'Degraded';
    $('#statHealthNote').textContent = 'actuator health';
  } catch {
    state.health = 'down';
    dot.className = 'dot bad';
    text.textContent = 'Health unavailable';
    $('#statHealth').textContent = 'Unavailable';
  }
}

async function testConnection({ quiet = false } = {}) {
  if (!state.tenant) {
    if (!quiet) toast('error', 'Tenant required', 'Set the tenant ID before connecting.');
    return false;
  }
  updateConnectionChrome();
  const status = $('#connectionStatus');
  if (status) {
    status.className = 'connection-status';
    status.querySelector('span:last-child').textContent = 'Testing…';
  }
  try {
    await api('/api/v1/gateways?page=0&size=1');
    state.connected = true;
    updateConnectionChrome();
    if (status) {
      status.className = 'connection-status ok';
      status.querySelector('span:last-child').textContent = 'Admin API reachable with this tenant.';
    }
    return true;
  } catch (error) {
    state.connected = false;
    updateConnectionChrome();
    if (status) {
      status.className = 'connection-status bad';
      status.querySelector('span:last-child').textContent = error.status === 401
        ? 'Rejected: the JWT is missing, expired, or signed with another secret.'
        : error.message;
    }
    if (!quiet) toast('error', 'Connection failed', error.message);
    return false;
  }
}

/* ---------------- Navigation ---------------- */

const VIEW_META = {
  overview: ['Overview', 'Control plane for your OpenAPI-derived MCP surfaces.'],
  gateways: ['Gateways', 'Register, refresh, inspect, or remove an OpenAPI-derived surface.'],
  agents: ['Agents', 'Issue scoped keys for the callers that use your MCP surfaces.'],
  audit: ['Audit', 'Every tool call, with outcome and a request fingerprint.'],
};

function setView(view) {
  state.view = view;
  $$('.nav-item').forEach((button) => button.classList.toggle('is-active', button.dataset.view === view));
  $$('.view').forEach((section) => section.classList.toggle('is-active', section.id === `view-${view}`));
  const [title, subtitle] = VIEW_META[view] || VIEW_META.overview;
  $('#pageTitle').textContent = title;
  $('#pageSubtitle').textContent = subtitle;
  $('#sidebar').classList.remove('is-open');
  window.scrollTo({ top: 0, behavior: 'smooth' });

  if (view === 'overview') loadOverview();
  if (view === 'gateways') loadGateways();
  if (view === 'audit') {
    loadGateways({ quiet: true }).finally(() => {
      populateGatewaySelect();
      loadAudit();
    });
  }
}

/* ---------------- Gateways ---------------- */

async function loadGateways({ quiet = false } = {}) {
  if (!state.tenant) return;
  try {
    const page = await api('/api/v1/gateways?page=0&size=200');
    state.gateways = page.items || [];
    state.gatewayTotal = page.total || state.gateways.length;
    state.gatewayTotalCount = state.gatewayTotal;
    $('#navGatewayCount').textContent = state.gatewayTotal;
    renderGateways();
    populateGatewaySelect();
    if (state.view === 'overview') renderOverview();
  } catch (error) {
    if (!quiet) handleApiError(error, 'Could not load gateways');
  }
}

function filteredGateways() {
  const query = state.gatewayQuery.trim().toLowerCase();
  if (!query) return state.gateways;
  return state.gateways.filter((gateway) =>
    [gateway.name, gateway.baseUrl, gateway.specUrl, gateway.status, gateway.gatewayId]
      .some((field) => String(field || '').toLowerCase().includes(query)));
}

function renderGateways() {
  const rows = $('#gatewayRows');
  const empty = $('#gatewayEmpty');
  const items = filteredGateways();
  const pageCount = Math.max(1, Math.ceil(items.length / state.gatewayPageSize));
  if (state.gatewayPage >= pageCount) state.gatewayPage = pageCount - 1;
  const start = state.gatewayPage * state.gatewayPageSize;
  const pageItems = items.slice(start, start + state.gatewayPageSize);

  $('#gatewaySummary').textContent = state.gatewayTotal
    ? `${fmtNumber(state.gatewayTotal)} gateway${state.gatewayTotal === 1 ? '' : 's'}`
    : '';
  $('#gatewayRange').textContent = items.length
    ? `Showing ${start + 1}–${Math.min(start + state.gatewayPageSize, items.length)} of ${items.length}`
    : '';
  $('#gatewayPage').textContent = `${state.gatewayPage + 1} / ${pageCount}`;
  $('#gatewayPrev').disabled = state.gatewayPage === 0;
  $('#gatewayNext').disabled = state.gatewayPage >= pageCount - 1;

  if (!pageItems.length) {
    rows.innerHTML = '';
    empty.hidden = false;
    empty.querySelector('h4').textContent = state.gatewayQuery ? 'No matches' : 'No gateways yet';
    empty.querySelector('p').textContent = state.gatewayQuery
      ? 'Try a different name, URL, or status.'
      : 'Register an OpenAPI document to derive your first MCP tool surface.';
    empty.querySelector('[data-action="new-gateway"]').hidden = Boolean(state.gatewayQuery);
    return;
  }
  empty.hidden = true;
  rows.innerHTML = pageItems.map((gateway) => `
    <tr>
      <td>
        <div class="cell-title">
          <strong>${esc(gateway.name)}</strong>
          <small>${esc(shortId(gateway.gatewayId))}</small>
        </div>
      </td>
      <td>${statusBadge(gateway.status)}</td>
      <td class="nowrap">${fmtNumber(gateway.toolCount)}</td>
      <td><span class="mono-cell" title="${esc(gateway.baseUrl)}">${esc(gateway.baseUrl)}</span></td>
      <td class="nowrap">
        <div class="cell-title"><span>${esc(fmtDate(gateway.updatedAt))}</span><small>${esc(fmtRelative(gateway.updatedAt))}</small></div>
      </td>
      <td>
        <div class="actions">
          <button class="icon-btn" data-tools="${esc(gateway.gatewayId)}" title="Inspect tools" aria-label="Inspect tools">${icon('eye')}</button>
          <button class="icon-btn" data-refresh="${esc(gateway.gatewayId)}" title="Refresh from spec" aria-label="Refresh gateway">${icon('refresh')}</button>
          <button class="icon-btn" data-delete="${esc(gateway.gatewayId)}" title="Delete gateway" aria-label="Delete gateway">${icon('trash')}</button>
        </div>
      </td>
    </tr>
  `).join('');
}

function renderOverview() {
  $('#statGateways').textContent = fmtNumber(state.gatewayTotal);
  $('#statGatewaysNote').textContent = `across ${state.tenant ? 'this tenant' : 'no tenant'}`;
  const tools = state.gateways.reduce((sum, gateway) => sum + Number(gateway.toolCount || 0), 0);
  $('#statTools').textContent = fmtNumber(tools);
  $('#navGatewayCount').textContent = state.gatewayTotal;

  const recent = state.gateways.slice(0, 5);
  const gatewayBox = $('#overviewGateways');
  if (!recent.length) {
    gatewayBox.innerHTML = `<div class="empty" style="padding:34px 20px"><span class="empty-icon">${icon('server')}</span><h4>No gateways yet</h4><p>Register an OpenAPI document to get started.</p></div>`;
  } else {
    gatewayBox.innerHTML = recent.map((gateway) => `
      <div class="mini-row">
        <span class="stat-icon tone-teal">${icon('server')}</span>
        <div class="mini-main"><strong>${esc(gateway.name)}</strong><small>${esc(gateway.baseUrl)}</small></div>
        <div class="mini-meta"><span class="badge badge-brand">${fmtNumber(gateway.toolCount)} tools</span></div>
        <button class="icon-btn" data-tools="${esc(gateway.gatewayId)}" aria-label="Inspect ${esc(gateway.name)}">${icon('eye')}</button>
      </div>
    `).join('');
  }

  const auditBox = $('#overviewAudit');
  if (!state.overviewAudit) {
    auditBox.innerHTML = `<div class="empty" style="padding:34px 20px"><span class="empty-icon">${icon('activity')}</span><h4>No activity yet</h4><p>Tool calls will appear here.</p></div>`;
  } else if (!state.overviewAudit.length) {
    auditBox.innerHTML = `<div class="empty" style="padding:34px 20px"><span class="empty-icon">${icon('activity')}</span><h4>No audit events</h4><p>Call a tool through MCP to see it here.</p></div>`;
  } else {
    auditBox.innerHTML = state.overviewAudit.map((entry) => `
      <div class="mini-row">
        <div class="mini-main"><strong>${esc(entry.toolName)}</strong><small>${esc(fmtDate(entry.occurredAt))} · ${esc(shortId(entry.gatewayId))}</small></div>
        <div class="mini-meta">${outcomeBadge(entry.outcome)}<span>${fmtNumber(entry.latencyMillis)} ms</span></div>
      </div>
    `).join('');
  }
}

async function loadOverview() {
  try {
    const [gateways, audit] = await Promise.all([
      api('/api/v1/gateways?page=0&size=200'),
      api('/api/v1/audit?page=0&size=5'),
    ]);
    state.gateways = gateways.items || [];
    state.gatewayTotal = gateways.total || state.gateways.length;
    state.overviewAudit = audit.items || [];
    $('#statAudit').textContent = fmtNumber(audit.total);
    $('#statGateways').textContent = fmtNumber(state.gatewayTotal);
    $('#statTools').textContent = fmtNumber(state.gateways.reduce((sum, gateway) => sum + Number(gateway.toolCount || 0), 0));
    $('#navGatewayCount').textContent = state.gatewayTotal;
    renderOverview();
    populateGatewaySelect();
  } catch (error) {
    handleApiError(error, 'Could not load the overview');
  }
}

/* ---------------- Tools ---------------- */

async function openTools(gatewayId) {
  const gateway = state.gateways.find((item) => item.gatewayId === gatewayId);
  state.toolsGateway = gateway || { gatewayId, name: shortId(gatewayId) };
  state.tools = [];
  $('#toolsTitle').textContent = gateway ? gateway.name : 'Tools';
  $('#toolsSubtitle').textContent = gateway ? gateway.baseUrl : gatewayId;
  $('#toolsBody').innerHTML = `
    <div class="skeleton skeleton-line" style="width:60%"></div>
    <div class="skeleton skeleton-line"></div>
    <div class="skeleton skeleton-line short"></div>
  `;
  openModal('toolsOverlay');
  try {
    const surface = await api(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/tools`);
    state.tools = surface.tools || [];
    renderTools(surface);
  } catch (error) {
    $('#toolsBody').innerHTML = `<div class="empty"><span class="empty-icon">${icon('alert')}</span><h4>Could not load tools</h4><p>${esc(error.message)}</p></div>`;
  }
}

function renderTools(surface) {
  const body = $('#toolsBody');
  const tools = surface.tools || [];
  const groups = surface.groups || [];
  if (!tools.length) {
    body.innerHTML = `<div class="empty"><span class="empty-icon">${icon('zap')}</span><h4>No tools exposed</h4><p>The imported document produced no operations.</p></div>`;
    return;
  }
  const groupNames = new Map(groups.map((group) => [group.name, group]));
  const grouped = new Map();
  for (const tool of tools) {
    const key = tool.group || '';
    if (!grouped.has(key)) grouped.set(key, []);
    grouped.get(key).push(tool);
  }

  let html = `
    <div class="tools-summary">
      <span class="pill">${icon('grid')} ${esc(surface.mode || 'FLAT')} surface</span>
      <span class="pill">${icon('zap')} ${fmtNumber(surface.estimatedTokens)} est. tokens</span>
      <span class="pill">${icon('search')} search ${surface.searchEnabled ? 'enabled' : 'off'}</span>
    </div>
  `;

  if (!groups.length) {
    html += `<div class="tool-group"><div class="tool-group-head"><h4>Tools</h4><span>${tools.length} operation${tools.length === 1 ? '' : 's'}</span></div><div class="tool-grid">${tools.map(toolCard).join('')}</div></div>`;
  } else {
    for (const group of groups) {
      const members = tools.filter((tool) => tool.group === group.name);
      html += `
        <div class="tool-group">
          <div class="tool-group-head"><h4>${esc(group.name)}</h4><span>${members.length} tool${members.length === 1 ? '' : 's'}</span></div>
          <p class="muted" style="margin:0 0 8px">${esc(group.description || '')}</p>
          <div class="tool-grid">${members.map(toolCard).join('')}</div>
        </div>
      `;
    }
    const ungrouped = tools.filter((tool) => !tool.group);
    if (ungrouped.length) {
      html += `<div class="tool-group"><div class="tool-group-head"><h4>Search & utilities</h4><span>${ungrouped.length}</span></div><div class="tool-grid">${ungrouped.map(toolCard).join('')}</div></div>`;
    }
  }
  body.innerHTML = html;
}

function toolCard(tool) {
  const scopes = (tool.requiredScopes || []).map((scope) => `<span class="tag">${esc(scope)}</span>`).join('');
  const tags = (tool.tags || []).map((tag) => `<span class="tag">${esc(tag)}</span>`).join('');
  return `
    <div class="tool-card">
      <div class="tool-top">
        <code>${esc(tool.name)}</code>
        ${tool.mutating ? '<span class="badge badge-warn">mutating</span>' : ''}
        <span class="tool-actions"><button class="btn btn-quiet" data-schema="${esc(tool.name)}">Schema</button></span>
      </div>
      <p>${esc(tool.description || 'No description')}</p>
      <div class="tool-meta">${tags}${scopes}</div>
    </div>
  `;
}

function openSchema(toolName) {
  const tool = state.tools.find((item) => item.name === toolName);
  if (!tool) return;
  state.schemaJson = JSON.stringify(tool.inputSchema || {}, null, 2);
  $('#schemaTitle').textContent = tool.name;
  $('#schemaBody').textContent = state.schemaJson;
  openModal('schemaModal');
}

/* ---------------- Audit ---------------- */

function populateGatewaySelect() {
  const select = $('#auditGateway');
  if (!select) return;
  const current = select.value;
  select.innerHTML = `<option value="">All gateways</option>` + state.gateways
    .map((gateway) => `<option value="${esc(gateway.gatewayId)}">${esc(gateway.name)}</option>`)
    .join('');
  if ([...select.options].some((option) => option.value === current)) select.value = current;
}

async function loadAudit({ resetPage = false } = {}) {
  if (!state.tenant) return;
  if (resetPage) state.audit.page = 0;
  const filters = state.auditFilters;
  const params = new URLSearchParams({
    page: String(state.audit.page),
    size: String(state.audit.size),
  });
  if (filters.gatewayId) params.set('gatewayId', filters.gatewayId);
  if (filters.agentId) params.set('agentId', filters.agentId);
  if (filters.from) params.set('from', filters.from);
  if (filters.to) params.set('to', filters.to);

  try {
    const page = await api(`/api/v1/audit?${params}`);
    state.audit.entries = page.items || [];
    state.audit.total = page.total || 0;
    state.audit.page = page.page || 0;
    renderAudit();
    if (state.view === 'overview') {
      state.overviewAudit = state.audit.entries.slice(0, 5);
      $('#statAudit').textContent = fmtNumber(state.audit.total);
      renderOverview();
    }
  } catch (error) {
    handleApiError(error, 'Could not load audit');
  }
}

function renderAudit() {
  const rows = $('#auditRows');
  const empty = $('#auditEmpty');
  const { entries, total, page, size } = state.audit;
  const pageCount = Math.max(1, Math.ceil(total / size));
  $('#auditPage').textContent = `${page + 1} / ${pageCount}`;
  $('#auditPrev').disabled = page === 0;
  $('#auditNext').disabled = page + 1 >= pageCount;
  $('#auditRange').textContent = total
    ? `Showing ${page * size + 1}–${Math.min(page * size + size, total)} of ${fmtNumber(total)}`
    : '';

  if (!entries.length) {
    rows.innerHTML = '';
    empty.hidden = false;
    return;
  }
  empty.hidden = true;
  rows.innerHTML = entries.map((entry) => `
    <tr>
      <td class="nowrap"><div class="cell-title"><span>${esc(fmtDate(entry.occurredAt))}</span><small>${esc(fmtRelative(entry.occurredAt))}</small></div></td>
      <td><div class="cell-title"><strong>${esc(entry.toolName)}</strong><small>${esc(shortId(entry.gatewayId))}</small></div></td>
      <td>${outcomeBadge(entry.outcome)}</td>
      <td class="nowrap">${fmtNumber(entry.latencyMillis)} ms</td>
      <td class="nowrap"><span class="mono-cell" title="${esc(entry.agentId || 'anonymous')}">${esc(shortId(entry.agentId))}</span></td>
      <td>
        <div class="actions" style="justify-content:flex-start;gap:6px">
          <code class="mono-cell" title="${esc(entry.requestFingerprint)}">${esc(String(entry.requestFingerprint).slice(0, 14))}…</code>
          <button class="icon-btn" data-copy="${esc(entry.requestFingerprint)}" title="Copy fingerprint" aria-label="Copy fingerprint">${icon('copy')}</button>
        </div>
      </td>
    </tr>
  `).join('');
}

/* ---------------- Actions ---------------- */

async function refreshGateway(gatewayId, button) {
  setBusy(button, true, 'Refreshing');
  try {
    const report = await api(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/refresh`, { method: 'POST' });
    toast('success', 'Gateway refreshed',
      `+${report.added.length} added, −${report.removed.length} removed, ${report.unchanged} unchanged`);
    await loadGateways({ quiet: true });
    if (state.toolsGateway && state.toolsGateway.gatewayId === gatewayId) openTools(gatewayId);
  } catch (error) {
    handleApiError(error, 'Refresh failed');
  } finally {
    setBusy(button, false);
  }
}

function confirmDelete(gatewayId) {
  const gateway = state.gateways.find((item) => item.gatewayId === gatewayId);
  state.confirm = { type: 'delete', gatewayId };
  $('#confirmTitle').textContent = `Delete ${gateway ? gateway.name : 'gateway'}?`;
  $('#confirmText').textContent = 'The gateway and every operation derived from its specification will be removed. Audit history is retained.';
  $('#confirmAction').textContent = 'Delete gateway';
  $('#confirmAction').className = 'btn btn-danger';
  openModal('confirmModal');
}

async function deleteGateway(gatewayId) {
  const button = $('#confirmAction');
  setBusy(button, true, 'Deleting');
  try {
    await api(`/api/v1/gateways/${encodeURIComponent(gatewayId)}`, { method: 'DELETE' });
    closeModal('confirmModal');
    toast('success', 'Gateway deleted');
    await loadGateways({ quiet: true });
    if (state.toolsGateway && state.toolsGateway.gatewayId === gatewayId) closeModal('toolsOverlay');
  } catch (error) {
    handleApiError(error, 'Delete failed');
  } finally {
    setBusy(button, false);
    state.confirm = null;
  }
}

async function createGateway(form) {
  const data = new FormData(form);
  const name = String(data.get('name') || '').trim();
  const payload = { name };
  if (state.createSource === 'url') {
    const specUrl = String(data.get('specUrl') || '').trim();
    if (!specUrl) throw new ApiError(0, 'Enter a specification URL.');
    payload.specUrl = specUrl;
  } else {
    const specDocument = String(data.get('specDocument') || '').trim();
    if (!specDocument) throw new ApiError(0, 'Paste or upload an OpenAPI document.');
    payload.specDocument = specDocument;
  }
  return api('/api/v1/gateways', { method: 'POST', body: JSON.stringify(payload) });
}

async function provisionAgent(form) {
  const data = new FormData(form);
  const name = String(data.get('name') || '').trim();
  const scopes = String(data.get('scopes') || '')
    .split(',').map((scope) => scope.trim()).filter(Boolean);
  return api('/api/v1/agents', { method: 'POST', body: JSON.stringify({ name, scopes }) });
}

function handleApiError(error, title) {
  if (error instanceof ApiError && error.status === 401) {
    state.connected = false;
    updateConnectionChrome();
    toast('error', 'Session rejected', 'Open Connection and paste a fresh admin JWT.');
    openConnection();
    return;
  }
  toast('error', title, error.message || 'Unexpected error');
}

/* ---------------- Wiring ---------------- */

function openConnection() {
  loadStoredConnection();
  openModal('connectionModal');
}

function initConnectionForm() {
  $('#connectionForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    state.token = String(form.elements.token.value || '').trim();
    state.tenant = String(form.elements.tenant.value || '').trim();
    localStorage.setItem(STORAGE.token, state.token);
    localStorage.setItem(STORAGE.tenant, state.tenant);
    updateConnectionChrome();
    const ok = await testConnection();
    if (ok) {
      closeModal('connectionModal');
      toast('success', 'Connected', 'Admin API is reachable.');
      loadOverview();
      if (state.view === 'gateways') loadGateways({ quiet: true });
      if (state.view === 'audit') loadAudit({ resetPage: true });
    }
  });

  $('#clearConnection').addEventListener('click', () => {
    state.token = '';
    state.tenant = '';
    state.connected = false;
    localStorage.removeItem(STORAGE.token);
    localStorage.removeItem(STORAGE.tenant);
    $('#connectionForm').elements.token.value = '';
    $('#connectionForm').elements.tenant.value = '';
    updateConnectionChrome();
    const status = $('#connectionStatus');
    status.className = 'connection-status';
    status.querySelector('span:last-child').textContent = 'Cleared. Set a tenant to reconnect.';
    $('#statGateways').textContent = '—';
    $('#statTools').textContent = '—';
    $('#statAudit').textContent = '—';
  });
}

function initGatewayForm() {
  const form = $('#gatewayForm');
  const panels = $$('[data-source-panel]');
  const setSource = (source) => {
    state.createSource = source;
    $$('.seg').forEach((button) => {
      const active = button.dataset.source === source;
      button.classList.toggle('is-active', active);
      button.setAttribute('aria-selected', String(active));
    });
    panels.forEach((panel) => { panel.hidden = panel.dataset.sourcePanel !== source; });
  };
  $$('.seg').forEach((button) => button.addEventListener('click', () => setSource(button.dataset.source)));

  const fileInput = $('#specFile');
  const drop = $('.file-drop');
  const readFile = (file) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => { form.elements.specDocument.value = String(reader.result || ''); setSource('inline'); toast('info', 'Document loaded', file.name); };
    reader.readAsText(file);
  };
  fileInput.addEventListener('change', () => readFile(fileInput.files[0]));
  ['dragenter', 'dragover'].forEach((type) => drop.addEventListener(type, (event) => { event.preventDefault(); drop.classList.add('is-drag'); }));
  ['dragleave', 'drop'].forEach((type) => drop.addEventListener(type, (event) => { event.preventDefault(); drop.classList.remove('is-drag'); }));
  drop.addEventListener('drop', (event) => readFile(event.dataTransfer.files[0]));

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const submit = form.querySelector('button[type="submit"]');
    const errorBox = form.querySelector('.form-error');
    if (errorBox) errorBox.remove();
    if (!String(form.elements.name.value || '').trim()) {
      toast('error', 'Name required');
      return;
    }
    setBusy(submit, true, 'Registering');
    try {
      const gateway = await createGateway(form);
      closeModal('gatewayModal');
      form.reset();
      setSource('url');
      toast('success', 'Gateway registered', `${gateway.name} exposes ${gateway.toolCount} tools.`);
      setView('gateways');
      await loadGateways({ quiet: true });
    } catch (error) {
      const box = document.createElement('p');
      box.className = 'form-error';
      box.textContent = error.message || 'Could not register the gateway.';
      form.querySelector('.dialog-foot').before(box);
      toast('error', 'Registration failed', error.message);
    } finally {
      setBusy(submit, false);
    }
  });
}

function initAgentForm() {
  const form = $('#agentForm');
  $$('[data-scopes]').forEach((button) => button.addEventListener('click', () => {
    form.elements.scopes.value = button.dataset.scopes;
    form.elements.scopes.focus();
  }));
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const submit = form.querySelector('button[type="submit"]');
    setBusy(submit, true, 'Creating');
    try {
      const agent = await provisionAgent(form);
      $('#agentResult').hidden = false;
      $('#agentResultName').textContent = `${agent.name} · ${agent.agentId}`;
      $('#agentKey').textContent = agent.apiKey;
      state.lastAgentKey = agent.apiKey;
      toast('success', 'Agent provisioned', 'Copy the key now; it is shown once.');
      form.reset();
      $('#agentResult').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    } catch (error) {
      handleApiError(error, 'Could not provision the agent');
    } finally {
      setBusy(submit, false);
    }
  });
  $('#copyAgentKey').addEventListener('click', () => copyText(state.lastAgentKey || '', 'Agent key copied'));
  $('#agentResult').querySelector('[data-close]').addEventListener('click', () => { $('#agentResult').hidden = true; });
}

function initAudit() {
  const apply = () => {
    state.auditFilters = {
      gatewayId: $('#auditGateway').value,
      agentId: $('#auditAgent').value.trim(),
      from: $('#auditFrom').value ? new Date($('#auditFrom').value).toISOString() : '',
      to: $('#auditTo').value ? new Date($('#auditTo').value).toISOString() : '',
    };
    loadAudit({ resetPage: true });
  };
  $('#applyAudit').addEventListener('click', apply);
  $('#resetAudit').addEventListener('click', () => {
    $('#auditGateway').value = '';
    $('#auditAgent').value = '';
    $('#auditFrom').value = '';
    $('#auditTo').value = '';
    state.auditFilters = { gatewayId: '', agentId: '', from: '', to: '' };
    loadAudit({ resetPage: true });
  });
  $('#auditPrev').addEventListener('click', () => { if (state.audit.page > 0) { state.audit.page -= 1; loadAudit(); } });
  $('#auditNext').addEventListener('click', () => { state.audit.page += 1; loadAudit(); });
  $('#refreshAudit').addEventListener('click', () => loadAudit());
}

function initGlobalActions() {
  $$('.nav-item').forEach((button) => button.addEventListener('click', () => setView(button.dataset.view)));
  $$('[data-view-link]').forEach((button) => button.addEventListener('click', () => setView(button.dataset.viewLink)));
  $$('[data-action="new-gateway"]').forEach((button) => button.addEventListener('click', () => {
    $('#gatewayForm').reset();
    openModal('gatewayModal');
  }));
  $('#connectionBtn').addEventListener('click', openConnection);
  $('#menuBtn').addEventListener('click', () => $('#sidebar').classList.toggle('is-open'));
  $('#refreshGateways').addEventListener('click', () => loadGateways());
  $('#gatewaySearch').addEventListener('input', (event) => {
    state.gatewayQuery = event.target.value;
    state.gatewayPage = 0;
    renderGateways();
  });
  $('#gatewayPrev').addEventListener('click', () => { if (state.gatewayPage > 0) { state.gatewayPage -= 1; renderGateways(); } });
  $('#gatewayNext').addEventListener('click', () => {
    const pageCount = Math.max(1, Math.ceil(filteredGateways().length / state.gatewayPageSize));
    if (state.gatewayPage < pageCount - 1) { state.gatewayPage += 1; renderGateways(); }
  });

  $$('[data-close]').forEach((button) => button.addEventListener('click', () => closeModal(button.dataset.close)));
  $$('.overlay').forEach((overlay) => overlay.addEventListener('click', (event) => {
    if (event.target === overlay) closeModal(overlay.id);
  }));
  $('#confirmAction').addEventListener('click', () => {
    if (state.confirm && state.confirm.type === 'delete') deleteGateway(state.confirm.gatewayId);
  });
  $('#copySchema').addEventListener('click', () => copyText(state.schemaJson, 'Schema copied'));

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      const open = $$('.overlay:not([hidden])').pop();
      if (open) closeModal(open.id);
    }
  });

  // Delegated actions for rows and tool cards.
  document.addEventListener('click', (event) => {
    const tools = event.target.closest('[data-tools]');
    if (tools) { openTools(tools.dataset.tools); return; }
    const refresh = event.target.closest('[data-refresh]');
    if (refresh) { refreshGateway(refresh.dataset.refresh, refresh); return; }
    const del = event.target.closest('[data-delete]');
    if (del) { confirmDelete(del.dataset.delete); return; }
    const schema = event.target.closest('[data-schema]');
    if (schema) { openSchema(schema.dataset.schema); return; }
    const copy = event.target.closest('[data-copy]');
    if (copy) { copyText(copy.dataset.copy, 'Copied'); return; }
  });
}

function initTheme() {
  const stored = localStorage.getItem(STORAGE.theme);
  const preferred = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  document.documentElement.dataset.theme = stored || preferred;
  $('#themeToggle').addEventListener('click', () => {
    const next = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
    document.documentElement.dataset.theme = next;
    localStorage.setItem(STORAGE.theme, next);
  });
}

async function init() {
  initTheme();
  loadStoredConnection();
  initConnectionForm();
  initGatewayForm();
  initAgentForm();
  initAudit();
  initGlobalActions();
  checkHealth();
  setInterval(checkHealth, 30000);

  if (!state.tenant) {
    openConnection();
    return;
  }
  const ok = await testConnection({ quiet: true });
  if (ok) loadOverview();
  else openConnection();
}

init();
