package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AskMatchRequest;
import com.krikbuzz.live.dto.AskMatchResponse;
import com.krikbuzz.live.service.AskMatchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}/ask")
public class AskMatchController {
    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping
    public ResponseEntity<AskMatchResponse> ask(
            @PathVariable String id,
            @Valid @RequestBody AskMatchRequest req) {
        return ResponseEntity.ok(askMatchService.ask(id, req.getQuestion()));
    }
}
