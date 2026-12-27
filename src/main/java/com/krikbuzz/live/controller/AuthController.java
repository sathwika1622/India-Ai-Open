package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AuthResponse;
import com.krikbuzz.live.dto.LoginRequest;
import com.krikbuzz.live.dto.SignupRequest;
import com.krikbuzz.live.security.CustomUserDetails;
import com.krikbuzz.live.security.JwtAuthenticationFilter;
import com.krikbuzz.live.service.AuthService;
import com.krikbuzz.live.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final UserService userService;
    private final long jwtExpirationMs;

    public AuthController(
            AuthService authService,
            UserService userService,
            @Value("${app.jwt.expiration-ms:604800000}") long jwtExpirationMs) {
        this.authService = authService;
        this.userService = userService;
        this.jwtExpirationMs = jwtExpirationMs;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest req, HttpServletResponse response) {
        AuthResponse auth = authService.signup(req);
        setAuthCookie(response, auth.getToken(), (int) (jwtExpirationMs / 1000L));
        return ResponseEntity.status(HttpStatus.CREATED).body(auth);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletResponse response) {
        AuthResponse auth = authService.login(req);
        setAuthCookie(response, auth.getToken(), (int) (jwtExpirationMs / 1000L));
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletResponse response) {
        setAuthCookie(response, "", 0);
        return ResponseEntity.ok(Map.of("ok", true, "message", "Logged out successfully."));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required."));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", AuthResponse.UserView.from(userService.getById(principal.getId())));
        result.put("stats", userService.getUserStats(principal.getId()));
        return ResponseEntity.ok(result);
    }

    private void setAuthCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        Cookie cookie = new Cookie(JwtAuthenticationFilter.JWT_COOKIE_NAME, token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }
}
