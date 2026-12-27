/* Over Predictions */
(function () {
  const root = document.getElementById('kbPredictionsRoot');
  if (!root) return;
  const matchId = root.dataset.matchId || 'demo';
  let selectedBucket = '6-10';

  document.querySelectorAll('.kb-bucket-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.kb-bucket-btn').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      selectedBucket = btn.dataset.bucket;
    });
  });

  async function loadPredictions() {
    const tbody = document.getElementById('predTableBody');
    try {
      const data = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/predictions`);
      document.getElementById('predInnings').value = data.currentInnings || 1;
      document.getElementById('predOver').value = data.minOpenOver || 1;
      document.getElementById('predOpenInfo').textContent = `Next open over: Innings ${data.currentInnings}, Over ${data.minOpenOver} (locks when the first ball is bowled).`;

      const list = data.predictions || [];
      if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="6" class="text-center text-secondary py-4">No predictions yet. Pick an over above!</td></tr>';
        return;
      }
      tbody.innerHTML = list.map(p => {
        const badge = p.status === 'SCORED'
          ? (p.points === 10 ? '<span class="badge bg-success">EXACT (+10)</span>'
            : p.points === 3 ? '<span class="badge bg-warning text-dark">ADJACENT (+3)</span>'
            : '<span class="badge bg-secondary">MISSED (0)</span>')
          : '<span class="badge bg-info text-dark">PENDING</span>';
        return `<tr>
          <td>Innings ${p.inningsNumber}</td>
          <td class="fw-semibold">Over ${p.overNumber}</td>
          <td><span class="kb-badge-muted">${kbEsc(p.bucket)}</span></td>
          <td>${p.actualRuns != null ? p.actualRuns : '—'}</td>
          <td class="fw-bold text-success">${p.points != null ? p.points : '—'}</td>
          <td>${badge}</td>
        </tr>`;
      }).join('');
    } catch (err) {
      kbShowAlert('predAlert', err.message, 'danger');
    }
  }

  document.getElementById('kbPredictionForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    kbClearAlert('predAlert');
    try {
      await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/predictions`, {
        method: 'POST',
        body: JSON.stringify({
          innings: Number(document.getElementById('predInnings').value),
          over: Number(document.getElementById('predOver').value),
          bucket: selectedBucket
        })
      });
      kbShowAlert('predAlert', 'Prediction locked in! Good luck.', 'success');
      loadPredictions();
    } catch (err) {
      kbShowAlert('predAlert', err.message, 'danger');
    }
  });

  loadPredictions();
  kbConnectMatchSocket(matchId, () => 0, (msg) => {
    if (msg && msg.type === 'LEADERBOARD_UPDATE') loadPredictions();
  });
})();
