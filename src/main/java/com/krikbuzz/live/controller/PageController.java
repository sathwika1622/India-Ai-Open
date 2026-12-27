package com.krikbuzz.live.controller;

import com.krikbuzz.live.security.CustomUserDetails;
import com.krikbuzz.live.security.JwtAuthenticationFilter;
import com.krikbuzz.live.security.Role;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PageController {

    @GetMapping("/")
    public String home(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal != null) {
            return principal.getRole() == Role.ADMIN
                    ? "redirect:/admin/dashboard"
                    : "redirect:/user/dashboard";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal != null) {
            return principal.getRole() == Role.ADMIN
                    ? "redirect:/admin/dashboard"
                    : "redirect:/user/dashboard";
        }
        return "login";
    }

    @GetMapping("/register")
    public String register(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal != null) {
            return principal.getRole() == Role.ADMIN
                    ? "redirect:/admin/dashboard"
                    : "redirect:/user/dashboard";
        }
        return "register";
    }

    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        Cookie cookie = new Cookie(JwtAuthenticationFilter.JWT_COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return "redirect:/login?logout=true";
    }

    // ---- Fan / User Pages ----

    @GetMapping("/user/dashboard")
    public String userDashboard(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return userPage(model, principal, "dashboard", "Fan Dashboard", "demo");
    }

    @GetMapping("/user/live-match")
    public String liveMatch(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                            @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "live-match", "Live Match Centre", matchId);
    }

    @GetMapping("/user/commentary")
    public String ballCommentary(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                                 @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "ball-commentary", "Ball-by-Ball Commentary", matchId);
    }

    @GetMapping("/user/predictions")
    public String predictions(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                              @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "predictions", "Over Predictions", matchId);
    }

    @GetMapping("/user/leaderboard")
    public String leaderboard(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                              @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "leaderboard", "Prediction Leaderboard", matchId);
    }

    @GetMapping("/user/chat")
    public String fanChat(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                          @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "fan-chat", "Live Fan Chat", matchId);
    }

    @GetMapping("/user/ask-match")
    public String askMatch(Model model, @AuthenticationPrincipal CustomUserDetails principal,
                           @RequestParam(defaultValue = "demo") String matchId) {
        return userPage(model, principal, "ask-match", "Ask the Match AI", matchId);
    }

    @GetMapping("/user/profile")
    public String userProfile(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return userPage(model, principal, "my-profile", "My Profile", "demo");
    }

    @GetMapping("/user/history")
    public String matchHistory(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return userPage(model, principal, "match-history", "Match History", "demo");
    }

    // ---- Admin Pages ----

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "dashboard", "Admin Dashboard");
    }

    @GetMapping("/admin/matches")
    public String matchManagement(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "matches", "Match Management");
    }

    @GetMapping("/admin/teams")
    public String teamManagement(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "teams", "Team Management");
    }

    @GetMapping("/admin/players")
    public String playerManagement(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "players", "Player Management");
    }

    @GetMapping("/admin/simulator")
    public String simulatorControl(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "simulator", "Simulator Control");
    }

    @GetMapping("/admin/users")
    public String userManagement(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "users", "User Management");
    }

    @GetMapping("/admin/chat")
    public String chatMonitoring(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "chat", "Chat Monitoring");
    }

    @GetMapping("/admin/predictions")
    public String predictionMonitoring(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "predictions", "Prediction Monitoring");
    }

    @GetMapping("/admin/analytics")
    public String analytics(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "analytics", "Platform Analytics");
    }

    @GetMapping("/admin/profile")
    public String adminProfile(Model model, @AuthenticationPrincipal CustomUserDetails principal) {
        return adminPage(model, principal, "profile", "Admin Profile");
    }

    private String userPage(Model model, CustomUserDetails principal, String activePage, String pageTitle, String matchId) {
        model.addAttribute("activePage", activePage);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("matchId", matchId);
        model.addAttribute("role", "FAN");
        model.addAttribute("currentUserName", principal != null ? principal.getUser().getName() : "Fan");
        model.addAttribute("currentUserEmail", principal != null ? principal.getUser().getEmail() : "");
        return "user/" + templateForUser(activePage);
    }

    private String adminPage(Model model, CustomUserDetails principal, String activePage, String pageTitle) {
        model.addAttribute("activePage", activePage);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("matchId", "demo");
        model.addAttribute("role", "ADMIN");
        model.addAttribute("currentUserName", principal != null ? principal.getUser().getName() : "Admin");
        model.addAttribute("currentUserEmail", principal != null ? principal.getUser().getEmail() : "");
        return "admin/" + templateForAdmin(activePage);
    }

    private String templateForUser(String activePage) {
        return switch (activePage) {
            case "dashboard" -> "user-dashboard";
            case "live-match" -> "live-match";
            case "commentary" -> "ball-commentary";
            case "predictions" -> "predictions";
            case "leaderboard" -> "leaderboard";
            case "chat" -> "fan-chat";
            case "ask-match" -> "ask-match";
            case "profile" -> "my-profile";
            case "history" -> "match-history";
            default -> "user-dashboard";
        };
    }

    private String templateForAdmin(String activePage) {
        return switch (activePage) {
            case "dashboard" -> "admin-dashboard";
            case "matches" -> "match-management";
            case "teams" -> "team-management";
            case "players" -> "player-management";
            case "simulator" -> "simulator-control";
            case "users" -> "user-management";
            case "chat" -> "chat-monitoring";
            case "predictions" -> "prediction-monitoring";
            case "analytics" -> "analytics";
            case "profile" -> "admin-profile";
            default -> "admin-dashboard";
        };
    }
}
