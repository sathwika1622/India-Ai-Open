package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.security.Role;
import java.time.Instant;

public class AuthResponse {
    private String token;
    private UserView user;

    public AuthResponse(String token, User user) {
        this.token = token;
        this.user = UserView.from(user);
    }

    public String getToken() { return token; }
    public UserView getUser() { return user; }

    public static class UserView {
        private Long id;
        private String name;
        private String email;
        private Role role;
        private String favoriteTeam;
        private String bio;
        private boolean active;
        private Instant createdAt;

        public static UserView from(User u) {
            UserView v = new UserView();
            v.id = u.getId();
            v.name = u.getName();
            v.email = u.getEmail();
            v.role = u.getRole();
            v.favoriteTeam = u.getFavoriteTeam();
            v.bio = u.getBio();
            v.active = u.isActive();
            v.createdAt = u.getCreatedAt();
            return v;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public Role getRole() { return role; }
        public String getFavoriteTeam() { return favoriteTeam; }
        public String getBio() { return bio; }
        public boolean isActive() { return active; }
        public Instant getCreatedAt() { return createdAt; }
    }
}

