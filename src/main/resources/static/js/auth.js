/* Shared Auth, Fetch, WebSocket & Utility helpers for Krikbuzz Live */
window.KB = window.KB || {};

function kbGetToken() {
  try { return localStorage.getItem('kb_token') || ''; } catch (_) { return ''; }
}
function kbSetToken(token) {
  try { if (token) localStorage.setItem('kb_token', token); } catch (_) {}
}
function kbClearToken() {
  try { localStorage.removeItem('kb_token'); localStorage.removeItem('kb_user'); } catch (_) {}
}
function kbEsc(val) {
  return String(val == null ? '' : val)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}
function kbBallClass(label) {
  if (label === '4') return 'kb-ball-chip kb-ball-4';
  if (label === '6') return 'kb-ball-chip kb-ball-6';
  if (label === 'W') return 'kb-ball-chip kb-ball-W';
  if (String(label).startsWith('WD') || String(label).startsWith('NB')) return 'kb-ball-chip kb-ball-EX';
  return 'kb-ball-chip';
}
function kbShowAlert(elOrId, msg, type = 'danger') {
  const el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
  if (!el) return;
  el.innerHTML = `<div class="alert alert-${type} py-2 px-3 small mb-0">${kbEsc(msg)}</div>`;
}
function kbClearAlert(elOrId) {
  const el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
  if (el) el.innerHTML = '';
}
function kbFormatTime(iso) {
  if (!iso) return '';
  try { return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }); }
  catch (_) { return ''; }
}

async function kbFetch(url, options = {}) {
  const headers = Object.assign({ 'Accept': 'application/json' }, options.headers || {});
  if (options.body && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }
  const token = kbGetToken();
  if (token && !headers['Authorization']) {
    headers['Authorization'] = 'Bearer ' + token;
  }
  const res = await fetch(url, Object.assign({}, options, {
    credentials: 'include',
    headers
  }));
  let data = null;
  try { data = await res.json(); } catch (_) { data = {}; }
  if (!res.ok) {
    const err = new Error(data.error || data.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.data = data;
    throw err;
  }
  return data;
}

function kbSetWsStatus(state) {
  const el = document.getElementById('kbWsIndicator');
  if (!el) return;
  if (state === 'open') {
    el.className = 'kb-badge-live d-none d-sm-inline-flex align-items-center gap-2';
    el.innerHTML = '<span class="kb-live-dot"></span> LIVE';
  } else if (state === 'connecting') {
    el.className = 'kb-badge-muted d-none d-sm-inline-flex align-items-center gap-2';
    el.textContent = 'RECONNECTING...';
  } else {
    el.className = 'kb-badge-muted d-none d-sm-inline-flex align-items-center gap-2';
    el.textContent = 'OFFLINE';
  }
}

/**
 * Connects to the required native WebSocket contract: /ws?matchId={matchId}&since={seq}
 */
function kbConnectMatchSocket(matchId, getSince, onMessage) {
  const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
  let ws = null;
  let stopped = false;
  let retryMs = 1500;

  function open() {
    if (stopped) return;
    const since = Math.max(0, Number(getSince() || 0));
    kbSetWsStatus('connecting');
    ws = new WebSocket(`${proto}//${location.host}/ws?matchId=${encodeURIComponent(matchId)}&since=${since}`);
    ws.onopen = () => { retryMs = 1500; kbSetWsStatus('open'); };
    ws.onmessage = (ev) => {
      try { onMessage(JSON.parse(ev.data)); } catch (_) {}
    };
    ws.onclose = () => {
      kbSetWsStatus('closed');
      if (!stopped) {
        setTimeout(open, retryMs);
        retryMs = Math.min(retryMs * 1.5, 10000);
      }
    };
    ws.onerror = () => { try { ws.close(); } catch (_) {} };
  }
  open();
  return { close() { stopped = true; if (ws) ws.close(); } };
}

/* Bind login & register forms if present */
document.addEventListener('DOMContentLoaded', () => {
  const loginForm = document.getElementById('kbLoginForm');
  if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      kbClearAlert('kbAuthAlert');
      const btn = loginForm.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const res = await kbFetch('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({
            email: document.getElementById('loginEmail').value.trim(),
            password: document.getElementById('loginPassword').value
          })
        });
        kbSetToken(res.token);
        try { localStorage.setItem('kb_user', JSON.stringify(res.user)); } catch (_) {}
        const role = res.user && res.user.role ? res.user.role : 'FAN';
        window.location.href = role === 'ADMIN' ? '/admin/dashboard' : '/user/dashboard';
      } catch (err) {
        kbShowAlert('kbAuthAlert', err.message, 'danger');
        btn.disabled = false;
      }
    });
  }

  const regForm = document.getElementById('kbRegisterForm');
  if (regForm) {
    regForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      kbClearAlert('kbAuthAlert');
      const btn = regForm.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const res = await kbFetch('/api/auth/signup', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('regName').value.trim(),
            email: document.getElementById('regEmail').value.trim(),
            password: document.getElementById('regPassword').value,
            favoriteTeam: document.getElementById('regTeam').value
          })
        });
        kbSetToken(res.token);
        try { localStorage.setItem('kb_user', JSON.stringify(res.user)); } catch (_) {}
        window.location.href = '/user/dashboard';
      } catch (err) {
        kbShowAlert('kbAuthAlert', err.message, 'danger');
        btn.disabled = false;
      }
    });
  }
});
