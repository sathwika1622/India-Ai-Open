/* Admin Control Centre JS */
async function kbAdminLoadAnalytics() {
  const wrap = document.getElementById('kbAdminKpis');
  if (!wrap) return;
  try {
    const a = await kbFetch('/api/admin/analytics');
    const items = [
      ['Total Users', a.totalUsers],
      ['Matches', a.totalMatches],
      ['Balls Stored', a.totalBalls],
      ['Predictions', a.totalPredictions],
      ['Chat Messages', a.totalChatMessages],
      ['Teams', a.totalTeams],
      ['Players', a.totalPlayers],
      ['Live WS Clients', (a.liveMatchSockets || 0) + (a.chatSockets || 0)],
      ['Gemini AI', a.geminiConfigured ? 'ON' : 'Fallback']
    ];
    wrap.innerHTML = items.map(([label, val]) => `
      <div class="kb-card kb-admin-accent">
        <div class="kb-stat-label">${kbEsc(label)}</div>
        <div class="kb-stat-value mt-1">${kbEsc(val)}</div>
      </div>`).join('');

    const bars = document.getElementById('kbAnalyticsBars');
    if (bars) {
      const maxVal = Math.max(1, a.totalBalls || 0, a.totalPredictions || 0, a.totalChatMessages || 0, a.totalUsers || 0);
      bars.innerHTML = [
        ['Balls Generated', a.totalBalls || 0],
        ['Predictions Submitted', a.totalPredictions || 0],
        ['Chat Messages', a.totalChatMessages || 0],
        ['Registered Users', a.totalUsers || 0]
      ].map(([label, v]) => {
        const pct = Math.round((v / maxVal) * 100);
        return `<div class="mb-3">
          <div class="d-flex justify-content-between small mb-1"><span>${kbEsc(label)}</span><span class="fw-bold">${v}</span></div>
          <div class="kb-bar-track"><div class="kb-bar-fill" style="width:${pct}%"></div></div>
        </div>`;
      }).join('');
    }
  } catch (err) {
    kbShowAlert('adminAlert', err.message, 'danger');
  }
}

async function kbAdminLoadMatches() {
  const tbody = document.getElementById('adminMatchesBody');
  if (!tbody) return;
  try {
    const res = await kbFetch('/api/admin/matches');
    tbody.innerHTML = (res.matches || []).map(m => {
      const s = m.scoreSummary;
      return `<tr>
        <td class="small text-secondary">${kbEsc(m.id)}</td>
        <td class="fw-semibold">${kbEsc(m.title)}</td>
        <td>${kbEsc(m.venue)}</td>
        <td><span class="kb-badge-muted">${kbEsc(m.status)}</span></td>
        <td>${s ? `${s.totalRuns}/${s.wickets} (${s.overs})` : '—'}</td>
        <td class="d-flex gap-1">
          <button class="btn btn-sm kb-btn-outline" onclick="kbAdminSetStatus('${kbEsc(m.id)}','LIVE')">Live</button>
          <button class="btn btn-sm kb-btn-outline" onclick="kbAdminSetStatus('${kbEsc(m.id)}','COMPLETED')">End</button>
          ${m.id !== 'demo' ? `<button class="btn btn-sm btn-outline-danger" onclick="kbAdminDeleteMatch('${kbEsc(m.id)}')">Delete</button>` : ''}
        </td>
      </tr>`;
    }).join('');
  } catch (err) {
    kbShowAlert('adminAlert', err.message, 'danger');
  }
}

async function kbAdminSetStatus(id, status) {
  try {
    await kbFetch(`/api/admin/matches/${encodeURIComponent(id)}/status`, { method: 'PUT', body: JSON.stringify({ status }) });
    kbAdminLoadMatches();
  } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
}
async function kbAdminDeleteMatch(id) {
  if (!confirm(`Delete match "${id}"?`)) return;
  try {
    await kbFetch(`/api/admin/matches/${encodeURIComponent(id)}`, { method: 'DELETE' });
    kbAdminLoadMatches();
  } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
}

async function kbAdminLoadSimulator() {
  const tbody = document.getElementById('adminSimBody');
  if (!tbody) return;
  const res = await kbFetch('/api/admin/matches');
  tbody.innerHTML = (res.matches || []).map(m => `
    <tr>
      <td class="fw-semibold">${kbEsc(m.title)} <small class="text-secondary">(${kbEsc(m.id)})</small></td>
      <td>${m.simulatorRunning ? '<span class="kb-badge-live">RUNNING</span>' : '<span class="kb-badge-muted">PAUSED</span>'}</td>
      <td>${m.scoreSummary ? `${m.scoreSummary.totalRuns}/${m.scoreSummary.wickets} (${m.scoreSummary.overs})` : '0/0 (0.0)'}</td>
      <td class="d-flex gap-2">
        <button class="btn btn-sm kb-btn-primary" onclick="kbAdminSimAction('${kbEsc(m.id)}',{running:true})">Start</button>
        <button class="btn btn-sm kb-btn-outline" onclick="kbAdminSimAction('${kbEsc(m.id)}',{running:false})">Pause</button>
        <button class="btn btn-sm kb-btn-outline" onclick="kbAdminSimAction('${kbEsc(m.id)}',{step:true})">Bowls +1</button>
      </td>
    </tr>`).join('');
}
async function kbAdminSimAction(id, payload) {
  kbClearAlert('adminAlert');
  try {
    await kbFetch(`/api/admin/matches/${encodeURIComponent(id)}/simulator`, { method: 'POST', body: JSON.stringify(payload) });
    kbShowAlert('adminAlert', `Simulator updated for ${id}.`, 'success');
    kbAdminLoadSimulator();
  } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
}

async function kbAdminLoadTeams() {
  const tbody = document.getElementById('adminTeamsBody');
  if (!tbody) return;
  const list = await kbFetch('/api/admin/teams');
  tbody.innerHTML = list.map(t => `<tr>
    <td class="fw-semibold">${kbEsc(t.name)}</td>
    <td><span class="kb-badge-muted">${kbEsc(t.shortCode)}</span></td>
    <td>${kbEsc(t.country || '—')}</td>
    <td>${kbEsc(t.coach || '—')}</td>
    <td><button class="btn btn-sm btn-outline-danger" onclick="kbAdminDeleteTeam(${t.id})">Delete</button></td>
  </tr>`).join('');
}
async function kbAdminDeleteTeam(id) {
  await kbFetch(`/api/admin/teams/${id}`, { method: 'DELETE' });
  kbAdminLoadTeams();
}

async function kbAdminLoadPlayers() {
  const tbody = document.getElementById('adminPlayersBody');
  if (!tbody) return;
  const list = await kbFetch('/api/admin/players');
  tbody.innerHTML = list.map(p => `<tr>
    <td class="fw-semibold">${kbEsc(p.name)}</td>
    <td>${kbEsc(p.teamName)}</td>
    <td>${kbEsc(p.playerRole)}</td>
    <td>${kbEsc(p.battingStyle || '—')}</td>
    <td>#${p.jerseyNumber != null ? p.jerseyNumber : '—'}</td>
    <td><button class="btn btn-sm btn-outline-danger" onclick="kbAdminDeletePlayer(${p.id})">Delete</button></td>
  </tr>`).join('');
}
async function kbAdminDeletePlayer(id) {
  await kbFetch(`/api/admin/players/${id}`, { method: 'DELETE' });
  kbAdminLoadPlayers();
}

async function kbAdminLoadUsers() {
  const tbody = document.getElementById('adminUsersBody');
  if (!tbody) return;
  const list = await kbFetch('/api/admin/users');
  tbody.innerHTML = list.map(u => `<tr>
    <td class="fw-semibold">${kbEsc(u.name)}</td>
    <td>${kbEsc(u.email)}</td>
    <td><span class="${u.role === 'ADMIN' ? 'kb-admin-badge' : 'kb-badge-muted'}">${kbEsc(u.role)}</span></td>
    <td>${u.active ? '<span class="text-success small fw-bold">Active</span>' : '<span class="text-danger small fw-bold">Disabled</span>'}</td>
    <td class="d-flex gap-1">
      <button class="btn btn-sm kb-btn-outline" onclick="kbAdminToggleRole(${u.id},'${u.role === 'ADMIN' ? 'FAN' : 'ADMIN'}')">Toggle Role</button>
      <button class="btn btn-sm btn-outline-warning" onclick="kbAdminToggleActive(${u.id},${!u.active})">${u.active ? 'Disable' : 'Enable'}</button>
    </td>
  </tr>`).join('');
}
async function kbAdminToggleRole(id, role) {
  await kbFetch(`/api/admin/users/${id}/role`, { method: 'PUT', body: JSON.stringify({ role }) });
  kbAdminLoadUsers();
}
async function kbAdminToggleActive(id, active) {
  await kbFetch(`/api/admin/users/${id}/active`, { method: 'PUT', body: JSON.stringify({ active }) });
  kbAdminLoadUsers();
}

async function kbAdminLoadChat() {
  const tbody = document.getElementById('adminChatBody');
  if (!tbody) return;
  const res = await kbFetch('/api/admin/chat');
  const list = res.messages || [];
  tbody.innerHTML = list.length ? list.map(m => `<tr>
    <td class="small text-secondary">${kbEsc(m.matchId)}</td>
    <td class="fw-semibold">${kbEsc(m.userName)}</td>
    <td>${kbEsc(m.message)}</td>
    <td><span class="kb-badge-muted">${kbEsc(m.moderationStatus)}</span></td>
    <td><button class="btn btn-sm btn-outline-danger" onclick="kbAdminDeleteChat(${m.id})">Delete</button></td>
  </tr>`).join('') : '<tr><td colspan="5" class="text-center text-secondary py-4">No chat messages.</td></tr>';
}
async function kbAdminDeleteChat(id) {
  await kbFetch(`/api/admin/chat/${id}`, { method: 'DELETE' });
  kbAdminLoadChat();
}

async function kbAdminLoadPredictions() {
  const tbody = document.getElementById('adminPredBody');
  if (!tbody) return;
  const res = await kbFetch('/api/admin/predictions');
  const list = res.predictions || [];
  tbody.innerHTML = list.length ? list.map(p => `<tr>
    <td>${kbEsc(p.matchId)}</td>
    <td class="fw-semibold">${kbEsc(p.userName)}</td>
    <td>Inn ${p.inningsNumber} / Ov ${p.overNumber}</td>
    <td><span class="kb-badge-muted">${kbEsc(p.bucket)}</span></td>
    <td>${p.actualRuns != null ? p.actualRuns : '—'}</td>
    <td class="fw-bold text-success">${p.points != null ? p.points : '—'}</td>
    <td>${kbEsc(p.status)}</td>
  </tr>`).join('') : '<tr><td colspan="7" class="text-center text-secondary py-4">No predictions submitted yet.</td></tr>';
}

document.addEventListener('DOMContentLoaded', () => {
  kbAdminLoadAnalytics();
  kbAdminLoadMatches();
  kbAdminLoadSimulator();
  kbAdminLoadTeams();
  kbAdminLoadPlayers();
  kbAdminLoadUsers();
  kbAdminLoadChat();
  kbAdminLoadPredictions();

  const createMatchForm = document.getElementById('adminCreateMatchForm');
  if (createMatchForm) {
    createMatchForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await kbFetch('/api/admin/matches', {
          method: 'POST',
          body: JSON.stringify({
            id: document.getElementById('mId').value.trim(),
            teamA: document.getElementById('mTeamA').value.trim(),
            teamB: document.getElementById('mTeamB').value.trim(),
            venue: document.getElementById('mVenue').value.trim(),
            format: document.getElementById('mFormat').value,
            totalOvers: Number(document.getElementById('mOvers').value || 20)
          })
        });
        createMatchForm.reset();
        kbShowAlert('adminAlert', 'Match created.', 'success');
        kbAdminLoadMatches();
      } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
    });
  }

  const createTeamForm = document.getElementById('adminCreateTeamForm');
  if (createTeamForm) {
    createTeamForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await kbFetch('/api/admin/teams', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('tName').value.trim(),
            shortCode: document.getElementById('tCode').value.trim(),
            country: document.getElementById('tCountry').value.trim(),
            coach: document.getElementById('tCoach').value.trim()
          })
        });
        createTeamForm.reset();
        kbShowAlert('adminAlert', 'Team added.', 'success');
        kbAdminLoadTeams();
      } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
    });
  }

  const createPlayerForm = document.getElementById('adminCreatePlayerForm');
  if (createPlayerForm) {
    createPlayerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await kbFetch('/api/admin/players', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('pName').value.trim(),
            teamName: document.getElementById('pTeam').value.trim(),
            playerRole: document.getElementById('pRole').value,
            battingStyle: document.getElementById('pBat').value.trim(),
            jerseyNumber: Number(document.getElementById('pJersey').value || 0)
          })
        });
        createPlayerForm.reset();
        kbShowAlert('adminAlert', 'Player added.', 'success');
        kbAdminLoadPlayers();
      } catch (err) { kbShowAlert('adminAlert', err.message, 'danger'); }
    });
  }
});
