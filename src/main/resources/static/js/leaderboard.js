/* Real-Time Prediction Leaderboard */
(function () {
  const root = document.getElementById('kbLeaderboardRoot');
  if (!root) return;
  const matchId = root.dataset.matchId || 'demo';

  function render(rows) {
    const tbody = document.getElementById('leaderboardBody');
    if (!rows || !rows.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="text-center text-secondary py-4">No scored predictions yet. Make a prediction to appear on the board!</td></tr>';
      return;
    }
    tbody.innerHTML = rows.map(r => `
      <tr>
        <td class="fw-bold ${r.rank === 1 ? 'text-warning' : ''}">#${r.rank}</td>
        <td class="fw-semibold">${kbEsc(r.userName)}</td>
        <td class="fw-bold text-success fs-5">${r.totalPoints}</td>
        <td>${r.exactHits}</td>
        <td>${r.adjacentHits}</td>
        <td>${r.totalPredictions}</td>
      </tr>`).join('');
  }

  async function load() {
    try {
      const res = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/leaderboard`);
      render(res.leaderboard || []);
    } catch (err) {
      kbShowAlert('leaderboardAlert', err.message, 'danger');
    }
  }

  load();
  kbConnectMatchSocket(matchId, () => 0, (msg) => {
    if (msg && msg.type === 'LEADERBOARD_UPDATE') render(msg.payload || []);
  });
})();
