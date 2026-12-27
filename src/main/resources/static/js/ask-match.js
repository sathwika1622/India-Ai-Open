/* Grounded AI Ask the Match Assistant */
(function () {
  const root = document.getElementById('kbAskRoot');
  if (!root) return;
  const matchId = root.dataset.matchId || 'demo';
  const form = document.getElementById('kbAskForm');
  const input = document.getElementById('kbAskInput');
  const history = document.getElementById('kbAskHistory');

  async function askQuestion(question) {
    kbClearAlert('askAlert');
    const btn = form.querySelector('button[type="submit"]');
    btn.disabled = true;
    const empty = history.querySelector('.kb-empty');
    if (empty) empty.remove();

    const loading = document.createElement('div');
    loading.className = 'kb-ask-bubble small text-secondary';
    loading.innerHTML = `<span class="kb-spinner me-2"></span> Checking verified MySQL match stats for "${kbEsc(question)}"...`;
    history.prepend(loading);

    try {
      const res = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/ask`, {
        method: 'POST',
        body: JSON.stringify({ question })
      });
      const srcLabel = res.source === 'gemini' ? 'Gemini AI (Grounded)' : 'Verified MySQL Fallback';
      loading.innerHTML = `
        <div class="d-flex justify-content-between align-items-center mb-1">
          <span class="fw-bold text-success small">Q: ${kbEsc(question)}</span>
          <span class="badge bg-secondary-subtle text-secondary">${kbEsc(srcLabel)}</span>
        </div>
        <div class="small mt-1">${kbEsc(res.answer)}</div>`;
      input.value = '';
    } catch (err) {
      loading.remove();
      kbShowAlert('askAlert', err.message, 'danger');
    } finally {
      btn.disabled = false;
    }
  }

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const q = input.value.trim();
    if (q.length < 2) return;
    askQuestion(q);
  });

  document.querySelectorAll('.kb-quick-q').forEach(btn => {
    btn.addEventListener('click', () => askQuestion(btn.dataset.q));
  });
})();
