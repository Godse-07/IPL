package com.ipl.auction.controller;

import com.ipl.auction.model.Player;
import com.ipl.auction.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {

    private final PlayerRepository playerRepository;

    @GetMapping
    public ResponseEntity<?> getAllPlayers() {
        return ResponseEntity.ok(playerRepository.findAll());
    }

    @PostMapping
    public ResponseEntity<?> addPlayer(@RequestBody Player player) {
        player.setIsSold(false);
        return ResponseEntity.ok(playerRepository.save(player));
    }
}
