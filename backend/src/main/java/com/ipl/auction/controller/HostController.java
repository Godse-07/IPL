package com.ipl.auction.controller;

import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Player;
import com.ipl.auction.model.User;
import com.ipl.auction.repository.AuctionRoomRepository;
import com.ipl.auction.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.function.Function;

import com.ipl.auction.service.AuctionEngineService;

@RestController
@RequestMapping("/api/host")
@RequiredArgsConstructor
public class HostController {

    private final AuctionRoomRepository roomRepository;
    private final UserRepository userRepository;
    private final AuctionEngineService auctionEngineService;

    @PostMapping("/{roomCode}/start")
    public ResponseEntity<?> startAuction(@PathVariable String roomCode) {
        return handleNextPlayer(roomCode);
    }

    private ResponseEntity<?> handleNextPlayer(String roomCode) {
        return performHostAction(roomCode, room -> {
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                return ResponseEntity.badRequest().body("Auction has already ended and cannot be started again.");
            }
            try {
                Player nextPlayer = auctionEngineService.drawNextPlayer(room.getId());
                return ResponseEntity.ok(nextPlayer);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(e.getMessage());
            }
        });
    }

    @PostMapping("/{roomCode}/pause")
    public ResponseEntity<?> pauseAuction(@PathVariable String roomCode) {
        return performHostAction(roomCode, room -> {
            auctionEngineService.pauseAuction(room.getId());
            return ResponseEntity.ok().build(); 
        });
    }

    @PostMapping("/{roomCode}/resume")
    public ResponseEntity<?> resumeAuction(@PathVariable String roomCode) {
        return performHostAction(roomCode, room -> {
            auctionEngineService.resumeAuction(room.getId());
            return ResponseEntity.ok().build();
        });
    }

    @PostMapping("/{roomCode}/end")
    public ResponseEntity<?> endAuction(@PathVariable String roomCode) {
        return performHostAction(roomCode, room -> {
            auctionEngineService.endAuction(room.getId());
            return ResponseEntity.ok().build();
        });
    }

    @DeleteMapping("/{roomCode}/delete")
    public ResponseEntity<?> deleteRoom(@PathVariable String roomCode) {
        return performHostAction(roomCode, room -> {
            auctionEngineService.deleteRoom(room.getId());
            return ResponseEntity.ok().build();
        });
    }

    @PostMapping("/{roomCode}/skip")
    public ResponseEntity<?> skipPlayer(@PathVariable String roomCode) {
        return performHostAction(roomCode, room -> {
            auctionEngineService.skipPlayer(room.getId());
            try {
                Player nextPlayer = auctionEngineService.drawNextPlayer(room.getId());
                return ResponseEntity.ok(nextPlayer);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(e.getMessage());
            }
        });
    }

    private ResponseEntity<?> performHostAction(String roomCode, Function<AuctionRoom, ResponseEntity<?>> action) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User admin = userRepository.findByUsername(currentUsername).orElseThrow();

        AuctionRoom room = roomRepository.findByRoomCodeIgnoreCase(roomCode)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        if (!room.getCreatedBy().equals(admin.getId())) {
            return ResponseEntity.status(403).body("Only the host can control the auction");
        }

        return action.apply(room);
    }
}
