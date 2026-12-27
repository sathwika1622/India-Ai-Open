package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.websocket.ChatWebSocketHandler;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {
    private static final int MAX_MESSAGES_PER_WINDOW = 5;
    private static final long WINDOW_MS = 10_000L;

    private final ChatMessageRepository chatMessageRepository;
    private final ModerationService moderationService;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final Map<Long, Deque<Long>> rateWindows = new ConcurrentHashMap<>();

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            ModerationService moderationService,
            ChatWebSocketHandler chatWebSocketHandler) {
        this.chatMessageRepository = chatMessageRepository;
        this.moderationService = moderationService;
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    public List<ChatMessage> getRecentMessages(String matchId) {
        List<ChatMessage> desc = chatMessageRepository.findTop100ByMatchIdOrderByCreatedAtDesc(matchId);
        List<ChatMessage> asc = new ArrayList<>(desc);
        Collections.reverse(asc);
        return asc;
    }

    public List<ChatMessage> getAllMessages() {
        return chatMessageRepository.findAllByOrderByCreatedAtDesc();
    }

    public boolean checkRateLimit(Long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> deque = rateWindows.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MS) {
                deque.pollFirst();
            }
            if (deque.size() >= MAX_MESSAGES_PER_WINDOW) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }

    public Map<String, Object> postMessage(String matchId, User user, String text) {
        if (!checkRateLimit(user.getId())) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("status", 429);
            res.put("error", "Rate limit exceeded: max 5 messages per 10 seconds.");
            return res;
        }

        Map<String, Object> mod = moderationService.moderate(text);
        if (!Boolean.TRUE.equals(mod.get("allowed"))) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("status", 422);
            res.put("error", mod.get("reason"));
            res.put("moderation", mod);
            return res;
        }

        ChatMessage msg = new ChatMessage();
        msg.setMatchId(matchId);
        msg.setUserId(user.getId());
        msg.setUserName(user.getName());
        msg.setMessage(text.trim());
        msg.setFlagged(false);
        msg.setModerationStatus("APPROVED");
        ChatMessage saved = chatMessageRepository.save(msg);

        chatWebSocketHandler.broadcastChat(matchId, saved);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", 201);
        res.put("message", saved);
        res.put("moderation", mod);
        return res;
    }

    public void deleteMessage(Long id) {
        chatMessageRepository.findById(id).ifPresent(msg -> {
            chatMessageRepository.delete(msg);
            chatWebSocketHandler.broadcastModerationAction(msg.getMatchId(), Map.of("id", id));
        });
    }
}

