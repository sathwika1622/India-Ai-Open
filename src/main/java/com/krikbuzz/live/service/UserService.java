package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.Role;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PredictionRepository predictionRepository;

    public UserService(UserRepository userRepository, PredictionRepository predictionRepository) {
        this.userRepository = userRepository;
        this.predictionRepository = predictionRepository;
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    public User updateProfile(Long userId, String name, String favoriteTeam, String bio) {
        User u = getById(userId);
        if (name != null && !name.isBlank()) u.setName(name.trim());
        if (favoriteTeam != null && !favoriteTeam.isBlank()) u.setFavoriteTeam(favoriteTeam.trim());
        if (bio != null) u.setBio(bio.trim());
        return userRepository.save(u);
    }

    public Map<String, Object> getUserStats(Long userId) {
        List<Prediction> preds = predictionRepository.findByUserIdOrderByCreatedAtDesc(userId);
        int points = preds.stream().mapToInt(p -> p.getPoints() != null ? p.getPoints() : 0).sum();
        long scored = preds.stream().filter(p -> "SCORED".equals(p.getStatus())).count();
        long exact = preds.stream().filter(p -> p.getPoints() != null && p.getPoints() == 10).count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("predictionCount", preds.size());
        stats.put("scoredCount", scored);
        stats.put("totalPoints", points);
        stats.put("exactHits", exact);
        return stats;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public User updateRole(Long userId, Role role) {
        User u = getById(userId);
        u.setRole(role);
        return userRepository.save(u);
    }

    public User toggleActive(Long userId, boolean active) {
        User u = getById(userId);
        u.setActive(active);
        return userRepository.save(u);
    }
}

