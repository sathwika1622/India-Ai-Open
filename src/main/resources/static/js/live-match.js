/* Live Match Centre & Ball-by-Ball Commentary via /ws?matchId=demo&since=seq */
(function () {
  const root = document.getElementById('kbLiveRoot');
  if (!root) return;
  const matchId = root.dataset.matchId || 'demo';
  const mode = root.dataset.mode || 'live'; // 'live' | 'commentary'
  let lastSeq = 0;
  const ballsBySeq = new Map();

  function renderSummary(inn) {
    if (!inn) return;
    const set = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val; };
    set('liveBattingTeam', inn.battingTeam);
    set('liveBowlingTeam', inn.bowlingTeam);
    set('liveScore', `${inn.totalRuns}/${inn.wickets}`);
    set('liveOvers', `${inn.overs} ov`);
    set('liveRR', Number(inn.runRate || 0).toFixed(2));
    set('liveExtras', inn.extras ?? 0);
    set('liveInnings', `Innings ${inn.inningsNumber}`);
    const targetWrap = document.getElementById('liveTargetWrap');
    if (targetWrap) {
      if (inn.targetRuns) {
        targetWrap.classList.remove('d-none');
        document.getElementById('liveTarget').textContent = inn.targetRuns;
      } else {
        targetWrap.classList.add('d-none');
      }
    }
  }

  function renderRecentBalls() {
    const strip = document.getElementById('liveRecentBalls');
    const commList = document.getElementById('liveCommentaryList');
    const sorted = Array.from(ballsBySeq.values()).sort((a, b) => b.sequence - a.sequence);

    if (strip) {
      const latest = sorted.slice(0, 12).reverse();
      strip.innerHTML = latest.length
        ? latest.map(b => `<span class="${kbBallClass(b.eventLabel)}" title="${kbEsc(b.commentary)}">${kbEsc(b.eventLabel)}</span>`).join('')
        : '<span class="text-secondary small">Waiting for first delivery...</span>';
    }

    if (commList) {
      const slice = mode === 'commentary' ? sorted.slice(0, 120) : sorted.slice(0, 20);
      if (!slice.length) {
        commList.innerHTML = '<div class="kb-empty">No balls bowled yet.</div>';
        return;
      }
      commList.innerHTML = slice.map(b => {
        const srcBadge = b.commentarySource === 'gemini'
          ? '<span class="badge bg-success-subtle text-success ms-2">Gemini AI</span>'
          : '<span class="badge bg-secondary-subtle text-secondary ms-2">Fallback</span>';
        return `
          <div class="kb-comm-item" data-seq="${b.sequence}">
            <span class="${kbBallClass(b.eventLabel)}">${kbEsc(b.eventLabel)}</span>
            <div class="flex-grow-1">
              <div class="d-flex justify-content-between flex-wrap gap-1">
                <span class="fw-semibold small">${kbEsc(b.oversSnapshot)} &bull; ${kbEsc(b.bowler)} to ${kbEsc(b.batter)}${srcBadge}</span>
                <span class="text-secondary small">Score: ${b.scoreSnapshot}/${b.wicketsSnapshot}</span>
              </div>
              <div class="small text-light opacity-75 mt-1">${kbEsc(b.commentary || '')}</div>
            </div>
          </div>`;
      }).join('');
    }
  }

  function renderTables(details) {
    const btBody = document.getElementById('liveBattersBody');
    const bwBody = document.getElementById('liveBowlersBody');
    if (btBody) {
      const batters = details.batters || [];
      btBody.innerHTML = batters.length
        ? batters.slice(0, 8).map(b => `<tr>
            <td class="fw-semibold">${kbEsc(b.name)}</td>
            <td>${b.runs}</td><td>${b.balls}</td><td>${b.fours}</td><td>${b.sixes}</td><td>${b.strikeRate}</td>
          </tr>`).join('')
        : '<tr><td colspan="6" class="text-secondary text-center py-3">No batting data yet.</td></tr>';
    }
    if (bwBody) {
      const bowlers = details.bowlers || [];
      bwBody.innerHTML = bowlers.length
        ? bowlers.slice(0, 6).map(b => `<tr>
            <td class="fw-semibold">${kbEsc(b.name)}</td>
            <td>${kbEsc(b.overs)}</td><td>${b.runs}</td><td>${b.wickets}</td><td>${b.economy}</td>
          </tr>`).join('')
        : '<tr><td colspan="5" class="text-secondary text-center py-3">No bowling data yet.</td></tr>';
    }
  }

  async function loadInitial() {
    try {
      const [details, ballRes] = await Promise.all([
        kbFetch(`/api/matches/${encodeURIComponent(matchId)}`),
        kbFetch(`/api/matches/${encodeURIComponent(matchId)}/balls?since=0`)
      ]);
      const titleEl = document.getElementById('liveMatchTitle');
      if (titleEl && details.match) titleEl.textContent = details.match.title;
      const metaEl = document.getElementById('liveMatchMeta');
      if (metaEl && details.match) metaEl.textContent = `${details.match.series} • ${details.match.venue} • ${details.match.tossInfo}`;

      renderSummary(details.activeInnings);
      renderTables(details);

      (ballRes.balls || []).forEach(b => {
        ballsBySeq.set(b.sequence, b);
        if (b.sequence > lastSeq) lastSeq = b.sequence;
      });
      renderRecentBalls();
      startSocket();
    } catch (err) {
      kbShowAlert('liveAlert', err.message, 'danger');
    }
  }

  async function refreshTables() {
    try {
      const details = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}`);
      renderTables(details);
    } catch (_) {}
  }

  function startSocket() {
    kbConnectMatchSocket(matchId, () => lastSeq, (msg) => {
      if (!msg || !msg.type) return;
      if (msg.type === 'BALL_NEW' && msg.payload) {
        const b = msg.payload;
        if (!ballsBySeq.has(b.sequence)) {
          ballsBySeq.set(b.sequence, b);
          if (b.sequence > lastSeq) lastSeq = b.sequence;
          renderRecentBalls();
          if (b.sequence % 3 === 0 || b.wicket) refreshTables();
        }
      } else if (msg.type === 'COMMENTARY_UPDATE' && msg.payload) {
        const b = msg.payload;
        ballsBySeq.set(b.sequence, b);
        renderRecentBalls();
      } else if (msg.type === 'SCORE_UPDATE' && msg.payload) {
        renderSummary(msg.payload);
      } else if (msg.type === 'MATCH_RESET') {
        ballsBySeq.clear();
        renderRecentBalls();
        refreshTables();
      }
    });
  }

  loadInitial();
})();
