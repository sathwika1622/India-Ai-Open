/* Fan Dashboard, Profile & Match History */
async function kbLoadUserDashboard() {
  const matchesWrap = document.getElementById('kbMatchesList');
  const statsWrap = document.getElementById('kbUserStats');
  if (!matchesWrap && !statsWrap) return;

  try {
    const [me, matchRes] = await Promise.all([
      kbFetch('/api/auth/me'),
      kbFetch('/api/matches')
    ]);
    if (statsWrap && me.stats) {
      document.getElementById('statPoints').textContent = me.stats.totalPoints ?? 0;
      document.getElementById('statPredictions').textContent = me.stats.predictionCount ?? 0;
      document.getElementById('statExact').textContent = me.stats.exactHits ?? 0;
      document.getElementById('statScored').textContent = me.stats.scoredCount ?? 0;
    }
    if (matchesWrap) {
      const list = matchRes.matches || [];
      if (list.length === 0) {
        matchesWrap.innerHTML = '<div class="kb-empty">No matches scheduled yet.</div>';
        return;
      }
      matchesWrap.innerHTML = list.map(m => {
        const s = m.scoreSummary;
        const score = s ? `${s.totalRuns}/${s.wickets} (${s.overs} ov)` : 'Not started';
        const badge = m.status === 'LIVE'
          ? '<span class="kb-badge-live"><span class="kb-live-dot me-1"></span>LIVE</span>'
          : `<span class="kb-badge-muted">${kbEsc(m.status)}</span>`;
        return `
          <div class="col-md-6">
            <div class="kb-card h-100 d-flex flex-column justify-content-between">
              <div>
                <div class="d-flex justify-content-between align-items-center mb-2">
                  <small class="text-secondary">${kbEsc(m.series)} &bull; ${kbEsc(m.format)}</small>
                  ${badge}
                </div>
                <h5 class="fw-bold mb-1">${kbEsc(m.title)}</h5>
                <p class="small text-secondary mb-3"><i class="bi bi-geo-alt me-1"></i>${kbEsc(m.venue)}</p>
                <div class="kb-card-subtle mb-3">
                  <div class="d-flex justify-content-between align-items-center">
                    <span class="fw-semibold">${kbEsc(s ? s.battingTeam : m.teamA)}</span>
                    <span class="fs-5 fw-bold text-success">${kbEsc(score)}</span>
                  </div>
                  ${s ? `<div class="small text-secondary mt-1">Run Rate: ${s.runRate} &bull; Extras: ${s.extras}</div>` : ''}
                </div>
              </div>
              <div class="d-flex gap-2">
                <a href="/user/live-match?matchId=${encodeURIComponent(m.id)}" class="btn btn-sm kb-btn-primary flex-grow-1">Open Match Centre</a>
                <a href="/user/predictions?matchId=${encodeURIComponent(m.id)}" class="btn btn-sm kb-btn-outline">Predict</a>
              </div>
            </div>
          </div>`;
      }).join('');
    }
  } catch (err) {
    if (matchesWrap) kbShowAlert(matchesWrap, err.message, 'danger');
  }
}

async function kbLoadProfile() {
  const form = document.getElementById('kbProfileForm');
  if (!form) return;
  try {
    const res = await kbFetch('/api/user/profile');
    const u = res.user;
    document.getElementById('profName').value = u.name || '';
    document.getElementById('profEmail').value = u.email || '';
    document.getElementById('profTeam').value = u.favoriteTeam || 'India';
    document.getElementById('profBio').value = u.bio || '';
    document.getElementById('profRole').textContent = u.role || '';
    const stats = res.stats || {};
    if (document.getElementById('profPoints')) document.getElementById('profPoints').textContent = stats.totalPoints ?? 0;
    if (document.getElementById('profPreds')) document.getElementById('profPreds').textContent = stats.predictionCount ?? 0;
    if (document.getElementById('profExact')) document.getElementById('profExact').textContent = stats.exactHits ?? 0;
  } catch (err) {
    kbShowAlert('kbProfileAlert', err.message, 'danger');
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    kbClearAlert('kbProfileAlert');
    try {
      await kbFetch('/api/user/profile', {
        method: 'PUT',
        body: JSON.stringify({
          name: document.getElementById('profName').value.trim(),
          favoriteTeam: document.getElementById('profTeam').value.trim(),
          bio: document.getElementById('profBio').value.trim()
        })
      });
      kbShowAlert('kbProfileAlert', 'Profile updated successfully.', 'success');
    } catch (err) {
      kbShowAlert('kbProfileAlert', err.message, 'danger');
    }
  });
}

async function kbLoadMatchHistory() {
  const body = document.getElementById('kbHistoryBody');
  if (!body) return;
  try {
    const res = await kbFetch('/api/matches');
    const list = res.matches || [];
    if (!list.length) {
      body.innerHTML = '<tr><td colspan="6" class="text-center text-secondary py-4">No matches recorded.</td></tr>';
      return;
    }
    body.innerHTML = list.map(m => {
      const s = m.scoreSummary;
      return `<tr>
        <td class="fw-semibold">${kbEsc(m.title)}</td>
        <td>${kbEsc(m.format)}</td>
        <td>${kbEsc(m.venue)}</td>
        <td><span class="kb-badge-muted">${kbEsc(m.status)}</span></td>
        <td>${s ? kbEsc(`${s.battingTeam} ${s.totalRuns}/${s.wickets} (${s.overs})`) : '—'}</td>
        <td><a href="/user/live-match?matchId=${encodeURIComponent(m.id)}" class="btn btn-sm kb-btn-outline">View</a></td>
      </tr>`;
    }).join('');
  } catch (err) {
    body.innerHTML = `<tr><td colspan="6" class="text-danger">${kbEsc(err.message)}</td></tr>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  kbLoadUserDashboard();
  kbLoadProfile();
  kbLoadMatchHistory();
});
