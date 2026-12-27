package com.krikbuzz.live.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.security.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Configuration
public class AppConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Bean
    public CommandLineRunner seedInitialData(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.admin-email:admin@krikbuzz.live}") String adminEmail,
            @Value("${app.seed.admin-password:AdminPassword123!}") String adminPassword,
            @Value("${app.seed.fan-email:fan@krikbuzz.live}") String fanEmail,
            @Value("${app.seed.fan-password:FanPassword123!}") String fanPassword) {
        return args -> {
            if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
                User admin = new User();
                admin.setName("Match Admin");
                admin.setEmail(adminEmail.toLowerCase());
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);
                admin.setFavoriteTeam("India");
                admin.setBio("Krikbuzz Live System Administrator");
                userRepository.save(admin);
            }

            if (!userRepository.existsByEmailIgnoreCase(fanEmail)) {
                User fan = new User();
                fan.setName("Aarav Sharma");
                fan.setEmail(fanEmail.toLowerCase());
                fan.setPasswordHash(passwordEncoder.encode(fanPassword));
                fan.setRole(Role.FAN);
                fan.setFavoriteTeam("India");
                fan.setBio("Die-hard T20 cricket fan!");
                userRepository.save(fan);
            }

            if (teamRepository.count() == 0) {
                teamRepository.saveAll(List.of(
                    team("India", "IND", "India", "Gautam Gambhir", "#1d4ed8"),
                    team("Australia", "AUS", "Australia", "Andrew McDonald", "#ca8a04"),
                    team("England", "ENG", "United Kingdom", "Brendon McCullum", "#b91c1c"),
                    team("South Africa", "SA", "South Africa", "Rob Walter", "#15803d")
                ));
            }

            if (playerRepository.count() == 0) {
                playerRepository.saveAll(List.of(
                    player("Rohit Sharma", "India", "Batter", "Right-hand bat", "", 45),
                    player("Virat Kohli", "India", "Batter", "Right-hand bat", "", 18),
                    player("Yashasvi Jaiswal", "India", "Batter", "Left-hand bat", "", 64),
                    player("Suryakumar Yadav", "India", "Batter", "Right-hand bat", "", 63),
                    player("Hardik Pandya", "India", "All-Rounder", "Right-hand bat", "Right-arm fast-medium", 33),
                    player("Jasprit Bumrah", "India", "Bowler", "Right-hand bat", "Right-arm fast", 93),
                    player("Travis Head", "Australia", "Batter", "Left-hand bat", "", 62),
                    player("Mitchell Marsh", "Australia", "All-Rounder", "Right-hand bat", "Right-arm medium", 8),
                    player("Glenn Maxwell", "Australia", "All-Rounder", "Right-hand bat", "Right-arm offbreak", 32),
                    player("Pat Cummins", "Australia", "Bowler", "Right-hand bat", "Right-arm fast", 30),
                    player("Mitchell Starc", "Australia", "Bowler", "Left-hand bat", "Left-arm fast", 56),
                    player("Adam Zampa", "Australia", "Bowler", "Right-hand bat", "Legbreak googly", 88)
                ));
            }

            if (!matchRepository.existsById("demo")) {
                Match demo = new Match();
                demo.setId("demo");
                demo.setTitle("India vs Australia");
                demo.setSeries("Krikbuzz Champions Cup 2026");
                demo.setFormat("T20");
                demo.setVenue("Wankhede Stadium, Mumbai");
                demo.setTeamA("India");
                demo.setTeamB("Australia");
                demo.setTeamAShort("IND");
                demo.setTeamBShort("AUS");
                demo.setStatus("LIVE");
                demo.setCurrentInnings(1);
                demo.setTotalOvers(20);
                demo.setTossInfo("India won the toss and elected to bat first");
                demo.setSimulatorRunning(true);
                matchRepository.save(demo);

                Innings i1 = new Innings();
                i1.setMatchId("demo");
                i1.setNumber(1);
                i1.setBattingTeam("India");
                i1.setBowlingTeam("Australia");
                inningsRepository.save(i1);

                Innings i2 = new Innings();
                i2.setMatchId("demo");
                i2.setNumber(2);
                i2.setBattingTeam("Australia");
                i2.setBowlingTeam("India");
                inningsRepository.save(i2);
            }

            if (!matchRepository.existsById("eng-sa-t20")) {
                Match m2 = new Match();
                m2.setId("eng-sa-t20");
                m2.setTitle("England vs South Africa");
                m2.setSeries("Krikbuzz Champions Cup 2026");
                m2.setFormat("T20");
                m2.setVenue("Lord's Cricket Ground, London");
                m2.setTeamA("England");
                m2.setTeamB("South Africa");
                m2.setTeamAShort("ENG");
                m2.setTeamBShort("SA");
                m2.setStatus("UPCOMING");
                m2.setCurrentInnings(1);
                m2.setTotalOvers(20);
                m2.setTossInfo("Toss scheduled 30 minutes before start");
                m2.setSimulatorRunning(false);
                matchRepository.save(m2);

                Innings i1 = new Innings();
                i1.setMatchId("eng-sa-t20");
                i1.setNumber(1);
                i1.setBattingTeam("England");
                i1.setBowlingTeam("South Africa");
                inningsRepository.save(i1);
            }
        };
    }

    private Team team(String name, String code, String country, String coach, String color) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(code);
        t.setCountry(country);
        t.setCoach(coach);
        t.setColorHex(color);
        return t;
    }

    private Player player(String name, String teamName, String role, String bat, String bowl, int jersey) {
        Player p = new Player();
        p.setName(name);
        p.setTeamName(teamName);
        p.setPlayerRole(role);
        p.setBattingStyle(bat);
        p.setBowlingStyle(bowl);
        p.setJerseyNumber(jersey);
        return p;
    }
}

