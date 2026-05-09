package com.ipl.auction.controller;

import com.ipl.auction.dto.RoomCreateRequest;
import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Team;
import com.ipl.auction.model.User;
import com.ipl.auction.repository.AuctionRoomRepository;
import com.ipl.auction.repository.TeamRepository;
import com.ipl.auction.repository.UserRepository;
import com.ipl.auction.repository.PlayerRepository;
import com.ipl.auction.repository.TeamPlayerRepository;
import com.ipl.auction.repository.BidRepository;
import com.ipl.auction.repository.TeamPostAuctionInsightRepository;
import com.ipl.auction.service.PostAuctionIntelligenceService;
import com.ipl.auction.service.SummaryCalculationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.Set;
import com.ipl.auction.dto.ApiResponse;
import com.ipl.auction.dto.AuctionStateDTO;
import com.ipl.auction.dto.AuctionSummaryDTO;
import lombok.Builder;
import lombok.Data;
import java.util.HashMap;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final AuctionRoomRepository roomRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final BidRepository bidRepository;
    private final TeamPostAuctionInsightRepository insightRepository;
    private final PostAuctionIntelligenceService postAuctionIntelligenceService;
    private final SummaryCalculationService summaryCalculationService;

    @GetMapping("/me")
    public ResponseEntity<?> getMyRooms() {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(currentUsername).orElseThrow();

        List<AuctionRoom> myRooms = teamRepository.findAll().stream()
                .filter(t -> t.getUserId().equals(user.getId()))
                .map(t -> roomRepository.findById(t.getRoomId()).orElse(null))
                .filter(r -> r != null)
                .toList();

        return ResponseEntity.ok(myRooms);
    }
    
    @GetMapping("/public")
    public ResponseEntity<?> getPublicRooms() {
        // Include both waiting and active public rooms so newly created/started rooms are visible to everyone.
        List<AuctionRoom> publicRooms = roomRepository.findByIsPrivateFalseAndStatusInOrderByIdDesc(List.of("WAITING", "ACTIVE", "ENDED"));
        return ResponseEntity.ok(publicRooms);
    }

    @PostMapping
    public ResponseEntity<?> createRoom(@RequestBody RoomCreateRequest request) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User admin = userRepository.findByUsername(currentUsername).orElseThrow();

        String roomCode = normalizeRoomCode(request.getRoomCode());
        if (roomCode == null || roomCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Room code is required", "ROOM_CODE_REQUIRED"));
        }

        if (roomRepository.findByRoomCodeIgnoreCase(roomCode).isPresent()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Room code already exists", "ROOM_EXISTS"));
        }

        AuctionRoom room = new AuctionRoom();
        room.setRoomCode(roomCode);
        room.setCreatedBy(admin.getId());
        room.setStatus("WAITING");
        room.setBaseBudget(resolveBaseBudget(request.getBaseBudget()));
        room.setGameMode(resolveGameMode(request.getGameMode()));
        room.setIsPrivate(request.getIsPrivate() != null ? request.getIsPrivate() : false);
        room.setTimerDurationSeconds(resolveTimerDuration(request.getTimerDurationSeconds()));
        room.setMaxPlayersPerTeam(resolveMaxPlayers(request.getMaxPlayersPerTeam()));

        roomRepository.save(room);

        // Add admin as a team
        Team team = new Team();
        team.setRoomId(room.getId());
        team.setUserId(admin.getId());
        team.setBudgetRemaining(room.getBaseBudget());
        team.setTotalSpent(0.0);
        teamRepository.save(team);

        return ResponseEntity.ok(room);
    }

    @PostMapping("/{code}/join")
    public ResponseEntity<?> joinRoom(@PathVariable String code) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(currentUsername).orElseThrow();

        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();

        if (teamRepository.findByRoomIdAndUserId(room.getId(), user.getId()).isPresent()) {
            return ResponseEntity.ok(room);
        }

        if ("ENDED".equalsIgnoreCase(room.getStatus())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Auction already ended. New teams cannot join now.", "AUCTION_ENDED"));
        }

        long teamCount = teamRepository.findByRoomId(room.getId()).size();
        if (teamCount >= 8) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Room is full (Max 8 teams allowed)", "ROOM_FULL"));
        }

        Team team = new Team();
        team.setRoomId(room.getId());
        team.setUserId(user.getId());
        team.setBudgetRemaining(room.getBaseBudget());
        team.setTotalSpent(0.0);
        teamRepository.save(team);

        return ResponseEntity.ok(room);
    }

    @GetMapping("/{code}")
    public ResponseEntity<?> getRoom(@PathVariable String code) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        AuctionRoom room = roomOpt.get();
        List<com.ipl.auction.dto.RoomDetailsDTO.TeamWrapper> teams = teamRepository.findByRoomId(room.getId()).stream()
                .map(t -> {
                    List<com.ipl.auction.model.Player> squad = teamPlayerRepository.findByTeamId(t.getId()).stream()
                            .map(tp -> playerRepository.findById(tp.getPlayerId()).orElse(null))
                            .filter(p -> p != null)
                            .toList();

                    return com.ipl.auction.dto.RoomDetailsDTO.TeamWrapper.builder()
                        .teamId(t.getId())
                        .userId(t.getUserId())
                        .username(userRepository.findById(t.getUserId()).map(User::getUsername).orElse("Unknown"))
                        .budgetRemaining(t.getBudgetRemaining())
                        .squad(squad)
                        .build();
                })
                .toList();
                
        com.ipl.auction.model.Player currentPlayer = null;
        List<com.ipl.auction.dto.AuctionStateDTO.BidEntry> bidHistory = java.util.Collections.emptyList();
        if (room.getCurrentPlayerId() != null) {
            currentPlayer = playerRepository.findById(room.getCurrentPlayerId()).orElse(null);
            bidHistory = bidRepository.findTop2ByRoomIdAndPlayerIdOrderByTimestampDesc(room.getId(), room.getCurrentPlayerId()).stream().map(b -> com.ipl.auction.dto.AuctionStateDTO.BidEntry.builder()
                .username(userRepository.findById(b.getUserId()).map(User::getUsername).orElse("Unknown"))
                .amount(b.getAmount())
                .build()).toList();
        }

        return ResponseEntity.ok(com.ipl.auction.dto.RoomDetailsDTO.builder()
                .room(room)
                .currentPlayer(currentPlayer)
                .teams(teams)
                .bidHistory(bidHistory)
                .build());
    }

    @GetMapping("/{code}/state")
    public ResponseEntity<?> getRoomState(@PathVariable String code) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
             return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();
        com.ipl.auction.model.Player currentPlayer = null;
        if (room.getCurrentPlayerId() != null) {
            currentPlayer = playerRepository.findById(room.getCurrentPlayerId()).orElse(null);
        }
        String highestBidder = null;
        if (room.getHighestBidderId() != null) {
            highestBidder = userRepository.findById(room.getHighestBidderId())
                    .map(User::getUsername)
                    .orElse(null);
        }

        Long timerRemaining = 0L;
        if ("PAUSED".equals(room.getStatus()) && room.getTimerEndsAt() != null) {
            timerRemaining = room.getTimerEndsAt();
        } else if (room.getTimerEndsAt() != null) {
            long remaining = room.getTimerEndsAt() - System.currentTimeMillis();
            timerRemaining = remaining > 0 ? remaining : 0;
        }

        List<com.ipl.auction.dto.AuctionStateDTO.BidEntry> bidHistory = java.util.Collections.emptyList();
        if (room.getCurrentPlayerId() != null) {
            bidHistory = bidRepository.findTop2ByRoomIdAndPlayerIdOrderByTimestampDesc(room.getId(), room.getCurrentPlayerId()).stream().map(b -> com.ipl.auction.dto.AuctionStateDTO.BidEntry.builder()
                .username(userRepository.findById(b.getUserId()).map(User::getUsername).orElse("Unknown"))
                .amount(b.getAmount())
                .build()).toList();
        }

        AuctionStateDTO state = AuctionStateDTO.builder()
                .currentPlayer(currentPlayer)
                .currentBid(room.getCurrentHighestBid())
                .highestBidder(highestBidder)
                .timerRemaining(timerRemaining)
                .auctionStatus(room.getStatus())
                .bidHistory(bidHistory)
                .build();
                
        return ResponseEntity.ok(state);
    }

    @GetMapping("/{code}/summary")
    public ResponseEntity<?> getRoomSummary(@PathVariable String code) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
             return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();
        try {
            // Use the new service to calculate summary with all metrics computed
            AuctionSummaryDTO response = summaryCalculationService.calculateSummary(room, true);
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            // Fallback: still calculate summary from database, but mark as computed fallback
            try {
                AuctionSummaryDTO fallback = summaryCalculationService.calculateSummary(room, false);
                fallback.setIsComputedFallback(true);
                fallback.setInsightStatus("FAILED");
                fallback.setInsightMessage("AI generation failed. Showing statistical analysis from auction data.");
                return ResponseEntity.ok(fallback);
            } catch (Exception fallbackError) {
                // Last resort: return minimal but valid structure
                AuctionSummaryDTO minimal = AuctionSummaryDTO.builder()
                    .bestBuy(AuctionSummaryDTO.PlayerInsight.builder().playerName("N/A").teamName("Unknown Team").amount(0.0).performanceScore(0.0).isComputedFallback(true).build())
                    .mostExpensive(AuctionSummaryDTO.PlayerInsight.builder().playerName("N/A").teamName("Unknown Team").amount(0.0).performanceScore(0.0).isComputedFallback(true).build())
                    .mostAggressiveBidder(AuctionSummaryDTO.TeamInsight.builder().teamName("Unknown Team").metricInfo("0 Total Bids Placed").isComputedFallback(true).build())
                    .smartBuyer(AuctionSummaryDTO.TeamInsight.builder().teamName("Unknown Team").metricInfo("Strength Score: 0 | Spent: 0.00 Cr").isComputedFallback(true).build())
                    .rankings(java.util.Collections.emptyList())
                    .insightsReady(false)
                    .insightStatus("FAILED")
                    .insightMessage("Summary generation encountered critical errors. Please try again later.")
                    .isComputedFallback(true)
                    .build();
                return ResponseEntity.ok(minimal);
            }
        }
    }

    @PostMapping("/{code}/chat")
    public ResponseEntity<?> sendChat(@PathVariable String code, @RequestBody Map<String, String> payload) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        String message = payload.get("message");
        if (message == null || message.trim().isEmpty()) return ResponseEntity.badRequest().build();

        com.ipl.auction.dto.AuctionUpdateMessage update = com.ipl.auction.dto.AuctionUpdateMessage.builder()
                .type("CHAT_MESSAGE")
                .message(message)
                .highestBidderName(currentUsername)
                .build();
        
        messagingTemplate.convertAndSend("/topic/room/" + code, update);
        return ResponseEntity.ok().build();
    }

    @Data
    @Builder
    public static class CatalogPlayerDTO {
        private Long id;
        private String name;
        private String role;
        private String country;
        private Double basePrice;
        private String category;
        private Double performanceScore;
        private Boolean isSold;
        private Boolean isUnsold;
        private String buyerName;
        private Double boughtFor;
    }

    @GetMapping("/{code}/catalog")
    public ResponseEntity<?> getRoomCatalog(@PathVariable String code) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
             return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();
        List<com.ipl.auction.model.Player> allPlayers = playerRepository.findAll();
        List<CatalogPlayerDTO> catalog = new java.util.ArrayList<>();

        // Map team owners for quick lookup
        List<Team> teams = teamRepository.findByRoomId(room.getId());
        Map<Long, com.ipl.auction.model.TeamPlayer> boughtMapping = new java.util.HashMap<>();
        for (Team t : teams) {
            List<com.ipl.auction.model.TeamPlayer> tps = teamPlayerRepository.findByTeamId(t.getId());
            for (com.ipl.auction.model.TeamPlayer tp : tps) {
                boughtMapping.put(tp.getPlayerId(), tp);
            }
        }

        for (com.ipl.auction.model.Player p : allPlayers) {
            CatalogPlayerDTO dto = CatalogPlayerDTO.builder()
                .id(p.getId())
                .name(p.getName())
                .role(p.getRole())
                .country(p.getCountry())
                .basePrice(p.getBasePrice())
                .category(p.getCategory())
                .performanceScore(p.getPerformanceScore())
                .isSold(p.getIsSold())
                .isUnsold(p.getIsUnsold())
                .build();
            
            if (boughtMapping.containsKey(p.getId())) {
                com.ipl.auction.model.TeamPlayer tp = boughtMapping.get(p.getId());
                Team buyerTeam = teamRepository.findById(tp.getTeamId()).orElse(null);
                if (buyerTeam != null) {
                    userRepository.findById(buyerTeam.getUserId()).ifPresent(u -> dto.setBuyerName(u.getUsername()));
                    dto.setBoughtFor(tp.getBoughtFor());
                }
                dto.setIsSold(true);
            }
            catalog.add(dto);
        }
        return ResponseEntity.ok(catalog);
    }

    @Data
    @Builder
    public static class TeamDetailsDTO {
        private Long teamId;
        private String username;
        private double budgetRemaining;
        private double totalSpent;
        private int squadSize;
        private List<CatalogPlayerDTO> squad;
        private int totalBatsmen;
        private int totalBowlers;
        private int totalAllRounders;
        private int totalWicketkeepers;
        private int totalOverseas;
        private double strengthScore;
        private boolean insightsReady;
        private PostAuctionIntelligenceService.TeamInsightView insights;
    }

    @GetMapping("/{code}/team/{teamId}")
    public ResponseEntity<?> getTeamDetails(@PathVariable String code, @PathVariable Long teamId) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(normalizeRoomCode(code));
        if (roomOpt.isEmpty()) {
             return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();
        Optional<Team> teamOpt = teamRepository.findByRoomIdAndId(room.getId(), teamId);
        if (teamOpt.isEmpty()) {
            // Backward compatibility for older links that still pass userId in the URL.
            teamOpt = teamRepository.findByRoomIdAndUserId(room.getId(), teamId);
        }
        if (teamOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Team not found in this room", "TEAM_NOT_FOUND"));
        }
        Team team = teamOpt.get();
        User user = userRepository.findById(team.getUserId()).orElseThrow();

        try {
            List<com.ipl.auction.model.TeamPlayer> tps = teamPlayerRepository.findByTeamId(team.getId());
            List<CatalogPlayerDTO> squad = new java.util.ArrayList<>();
            int bat=0, bowl=0, ar=0, wk=0, os=0;
            double baseScore = 0.0;

            for (com.ipl.auction.model.TeamPlayer tp : tps) {
                com.ipl.auction.model.Player p = playerRepository.findById(tp.getPlayerId()).orElse(null);
                if (p != null) {
                    CatalogPlayerDTO dto = CatalogPlayerDTO.builder()
                        .id(p.getId()).name(p.getName()).role(p.getRole()).country(p.getCountry())
                        .basePrice(p.getBasePrice()).category(p.getCategory()).performanceScore(p.getPerformanceScore())
                        .buyerName(user.getUsername()).boughtFor(tp.getBoughtFor()).isSold(true)
                        .build();
                    squad.add(dto);

                    if ("Batsman".equalsIgnoreCase(p.getRole())) bat++;
                    else if ("Bowler".equalsIgnoreCase(p.getRole())) bowl++;
                    else if ("All-rounder".equalsIgnoreCase(p.getRole())) ar++;
                    else if ("Wicketkeeper".equalsIgnoreCase(p.getRole())) wk++;
                    
                    if (!"India".equalsIgnoreCase(p.getCountry())) os++;
                    baseScore += (p.getPerformanceScore() != null ? p.getPerformanceScore() : 0.0);
                }
            }

            double penalties = 0.0;
            if (wk == 0) penalties += 50.0;
            if (wk > 3) penalties += 20.0;
            if (bat < 4) penalties += 30.0;
            if (bowl < 4) penalties += 30.0;
            if (ar == 0) penalties += 25.0;

            double balanceBonus = 0.0;
            if (bat >= 5 && bowl >= 4 && ar >= 2 && wk >= 1) balanceBonus = 40.0;
            else if (bat >= 4 && bowl >= 4 && ar >= 1 && wk >= 1) balanceBonus = 20.0;

            double finalScore = Math.max(0.0, baseScore + balanceBonus - penalties);
            var insightView = postAuctionIntelligenceService.buildTeamInsightView(team);

            return ResponseEntity.ok(TeamDetailsDTO.builder()
                .teamId(team.getId())
                .username(user.getUsername())
                .budgetRemaining(team.getBudgetRemaining())
                .totalSpent(team.getTotalSpent() != null ? team.getTotalSpent() : 0.0)
                .squadSize(squad.size())
                .squad(squad)
                .totalBatsmen(bat)
                .totalBowlers(bowl)
                .totalAllRounders(ar)
                .totalWicketkeepers(wk)
                .totalOverseas(os)
                .strengthScore(Math.round(finalScore * 100.0) / 100.0)
                    .insightsReady(insightView != null)
                    .insights(insightView)
                .build());
        } catch (Exception ex) {
            // Return a minimal but valid response so the team page can still open.
            return ResponseEntity.ok(TeamDetailsDTO.builder()
                .teamId(team.getId())
                .username(user.getUsername())
                .budgetRemaining(team.getBudgetRemaining())
                .totalSpent(team.getTotalSpent() != null ? team.getTotalSpent() : 0.0)
                .squadSize(0)
                .squad(java.util.Collections.emptyList())
                .totalBatsmen(0)
                .totalBowlers(0)
                .totalAllRounders(0)
                .totalWicketkeepers(0)
                .totalOverseas(0)
                .strengthScore(0.0)
                .insightsReady(false)
                .insights(null)
                .build());
        }
    }

    private String normalizeRoomCode(String roomCode) {
        return roomCode == null ? null : roomCode.trim().toUpperCase();
    }

    private Double resolveBaseBudget(Double requested) {
        if (requested == null) return 125.0;
        Set<Double> allowed = Set.of(100.0, 125.0, 150.0);
        return allowed.contains(requested) ? requested : 125.0;
    }

    private String resolveGameMode(String requested) {
        if (requested == null) return "FULL";
        String normalized = requested.trim().toUpperCase();
        return ("QUICK".equals(normalized) || "FULL".equals(normalized)) ? normalized : "FULL";
    }

    private Integer resolveTimerDuration(Integer requested) {
        if (requested == null) return 60;
        Set<Integer> allowed = Set.of(30, 45, 60);
        return allowed.contains(requested) ? requested : 60;
    }

    private Integer resolveMaxPlayers(Integer requested) {
        if (requested == null) return 25;
        Set<Integer> allowed = Set.of(15, 20, 25);
        return allowed.contains(requested) ? requested : 25;
    }
}
