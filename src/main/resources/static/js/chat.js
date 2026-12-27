/* Live Fan Chat with Rate Limit + AI Moderation */
(function () {
  const root = document.getElementById('kbChatRoot');
  if (!root) return;
  const matchId = root.dataset.matchId || 'demo';
  const box = document.getElementById('kbChatMessages');
  const form = document.getElementById('kbChatForm');
  const input = document.getElementById('kbChatInput');
  let myUserId = null;
  try { myUserId = JSON.parse(localStorage.getItem('kb_user') || '{}').id || null; } catch (_) {}

  function appendMsg(m) {
    if (!m || document.getElementById('chat-msg-' + m.id)) return;
    const empty = box.querySelector('.kb-empty');
    if (empty) empty.remove();
    const div = document.createElement('div');
    div.id = 'chat-msg-' + m.id;
    div.className = 'kb-chat-msg' + (myUserId && m.userId === myUserId ? ' mine' : '');
    div.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-1">
        <span class="fw-semibold small text-success">${kbEsc(m.userName)}</span>
        <small class="text-secondary">${kbFormatTime(m.createdAt)}</small>
      </div>
      <div class="small">${kbEsc(m.message)}</div>`;
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
  }

  async function loadMessages() {
    try {
      const res = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/chat`);
      const list = res.messages || [];
      box.innerHTML = list.length ? '' : '<div class="kb-empty">No chat messages yet. Say hello!</div>';
      list.forEach(appendMsg);
    } catch (err) {
      kbShowAlert('chatAlert', err.message, 'danger');
    }
  }

  function startChatSocket() {
    const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
    const ws = new WebSocket(`${proto}//${location.host}/ws/chat?matchId=${encodeURIComponent(matchId)}`);
    ws.onmessage = (ev) => {
      try {
        const msg = JSON.parse(ev.data);
        if (msg.type === 'CHAT_MESSAGE') appendMsg(msg.payload);
        if (msg.type === 'CHAT_DELETED' && msg.payload && msg.payload.id) {
          const el = document.getElementById('chat-msg-' + msg.payload.id);
          if (el) el.remove();
        }
      } catch (_) {}
    };
    ws.onclose = () => setTimeout(startChatSocket, 3000);
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    kbClearAlert('chatAlert');
    const text = input.value.trim();
    if (!text) return;
    const btn = form.querySelector('button[type="submit"]');
    btn.disabled = true;
    try {
      const res = await kbFetch(`/api/matches/${encodeURIComponent(matchId)}/chat`, {
        method: 'POST',
        body: JSON.stringify({ text })
      });
      if (res.message) appendMsg(res.message);
      input.value = '';
    } catch (err) {
      kbShowAlert('chatAlert', err.message, err.status === 429 ? 'warning' : 'danger');
    } finally {
      btn.disabled = false;
    }
  });

  loadMessages();
  startChatSocket();
})();
