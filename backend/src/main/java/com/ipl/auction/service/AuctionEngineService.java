package com.ipl.auction.service;

import com.ipl.auction.dto.AuctionUpdateMessage;
import com.ipl.auction.dto.BidMessage;
import com.ipl.auction.model.*;
import com.ipl.auction.repository.*;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

@Service
@RequiredArgsConstructor
public class AuctionEngineService {

    private final BidRepository bidRepository;
    private final TeamRepository teamRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final UserRepository userRepository;
    private final AuctionRoomRepository roomRepository;
    private final PlayerRepository playerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ApplicationContext applicationContext;
    private final PostAuctionIntelligenceService postAuctionIntelligenceService;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(10);
    private final Map<Long, ScheduledFuture<?>> roomTimers = new ConcurrentHashMap<>();
    private final Map<Long, ReentrantLock> roomLocks = new ConcurrentHashMap<>();

    private ReentrantLock getLock(Long roomId) {
        return roomLocks.computeIfAbsent(roomId, k -> new ReentrantLock());
    }

    @Transactional
    public void processBid(BidMessage bidMessage) {
        ReentrantLock lock = getLock(bidMessage.getRoomId());
        lock.lock();
        try {
            User user = userRepository.findByUsername(bidMessage.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            AuctionRoom room = roomRepository.findById(bidMessage.getRoomId())
                    .orElseThrow(() -> new RuntimeException("Room not found"));

            if (!"ACTIVE".equals(room.getStatus()) || room.getCurrentPlayerId() == null) {
                sendError(user.getUsername(), "Auction is not currently active for a player.");
                return;
            }

            if (!room.getCurrentPlayerId().equals(bidMessage.getPlayerId())) {
                sendError(user.getUsername(), "You are bidding on the wrong player!");
                return;
            }

            Team team = teamRepository.findByRoomIdAndUserId(room.getId(), user.getId())
                    .orElseThrow(() -> new RuntimeException("You are not part of this room"));

            Double rawAmount = bidMessage.getAmount();
            if (rawAmount == null || !Double.isFinite(rawAmount) || rawAmount <= 0) {
                sendError(user.getUsername(), "Invalid bid amount.");
                return;
            }

            double amount = Math.round(rawAmount * 100.0) / 100.0;
            if (Math.abs(amount - rawAmount) > 0.000001) {
                sendError(user.getUsername(), "Bid supports up to 2 decimal places only.");
                return;
            }

            double highestBid = room.getCurrentHighestBid() != null ? room.getCurrentHighestBid() : 0.0;
            
            // Dynamic Minimum Increment Logic
            double minimumIncrement = 0.1; // 10L default
            if (highestBid >= 2.0) { // >= 2Cr
                minimumIncrement = 0.5; // 50L
            } else if (highestBid >= 1.0) { // >= 1Cr
                minimumIncrement = 0.25; // 25L
            }

            if (amount < highestBid + minimumIncrement) {
                sendError(user.getUsername(), "Bid must be at least ₹" + minimumIncrement + " Cr higher than current bid.");
                return;
            }

            Player currentAuctionPlayer = playerRepository.findById(room.getCurrentPlayerId()).orElseThrow();
            List<TeamPlayer> currentSquad = teamPlayerRepository.findByTeamId(team.getId());

            Integer maxSquadSize = room.getMaxPlayersPerTeam() != null ? room.getMaxPlayersPerTeam() : 25;
            if (currentSquad.size() >= maxSquadSize) {
                sendError(user.getUsername(), "Squad is full! Max " + maxSquadSize + " players allowed.");
                return;
            }

            if (!"India".equalsIgnoreCase(currentAuctionPlayer.getCountry())) {
                long overseasCount = currentSquad.stream()
                        .map(tp -> playerRepository.findById(tp.getPlayerId()).orElse(null))
                        .filter(p -> p != null && !"India".equalsIgnoreCase(p.getCountry()))
                        .count();
                if (overseasCount >= 8) {
                    sendError(user.getUsername(), "Max 8 overseas players allowed!");
                    return;
                }
            }

            if (amount > team.getBudgetRemaining()) {
                sendError(user.getUsername(), "Not enough budget!");
                return;
            }

            // Save Bid
            Bid newBid = new Bid(null, room.getId(), room.getCurrentPlayerId(), user.getId(), amount, LocalDateTime.now());
            bidRepository.save(newBid);

            // Update Room State
            room.setCurrentHighestBid(amount);
            room.setHighestBidderId(user.getId());

            long currentTime = System.currentTimeMillis();
            Integer configuredDuration = room.getTimerDurationSeconds() != null ? room.getTimerDurationSeconds() : 60;

            if (roomTimers.containsKey(room.getId())) {
                roomTimers.get(room.getId()).cancel(false);
            }

            long newTimerEndsAt = currentTime + (configuredDuration * 1000L);
            room.setTimerEndsAt(newTimerEndsAt);

            ScheduledFuture<?> future = scheduler.schedule(() -> {
                try {
                    applicationContext.getBean(AuctionEngineService.class).sellPlayer(room.getId());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, configuredDuration, TimeUnit.SECONDS);
            roomTimers.put(room.getId(), future);
            
            roomRepository.save(room);

            // Fetch last 2 bids for history
            List<com.ipl.auction.dto.AuctionStateDTO.BidEntry> bidHistory = bidRepository.findTop2ByRoomIdAndPlayerIdOrderByTimestampDesc(room.getId(), room.getCurrentPlayerId())
                .stream().map(b -> com.ipl.auction.dto.AuctionStateDTO.BidEntry.builder()
                    .username(userRepository.findById(b.getUserId()).map(User::getUsername).orElse("Unknown"))
                    .amount(b.getAmount())
                    .build()).toList();

            long timeRemaining = room.getTimerEndsAt() != null ? Math.max(0, (room.getTimerEndsAt() - System.currentTimeMillis()) / 1000) : 0;

            // Broadcast update
            AuctionUpdateMessage updateMessage = AuctionUpdateMessage.builder()
                    .type("BID_PLACED")
                    .playerId(room.getCurrentPlayerId())
                    .currentHighestBid(amount)
                    .highestBidderName(user.getUsername())
                    .timeRemaining((int) timeRemaining)
                    .message("New bid by " + user.getUsername())
                    .bidHistory(bidHistory)
                    .build();

            sendUpdateAfterCommit(room.getRoomCode(), updateMessage);
        } catch (Exception e) {
            sendError(bidMessage.getUsername(), "Bid failed: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void sellPlayer(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            roomTimers.remove(roomId);

            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                return;
            }

            if (room.getCurrentPlayerId() == null || room.getHighestBidderId() == null) {
                // Unsold — do NOT globally mark the player; it stays available in other rooms
                if(room.getCurrentPlayerId() != null) {
                    // Track the skipped player inside this room only
                    addSkippedPlayer(room, room.getCurrentPlayerId());
                    broadcastMessage(room.getRoomCode(), "PLAYER_UNSOLD", "Player is UNSOLD.", 0.0);
                    room.setCurrentPlayerId(null);
                    room.setTimerEndsAt(null);
                    roomRepository.save(room);

                    // Move to next player automatically
                    scheduler.schedule(() -> {
                        try {
                            applicationContext.getBean(AuctionEngineService.class).drawNextPlayer(roomId);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }, 5, TimeUnit.SECONDS);
                }
                return;
            }

            Player player = playerRepository.findById(room.getCurrentPlayerId()).orElseThrow();
            Team winningTeam = teamRepository.findByRoomIdAndUserId(room.getId(), room.getHighestBidderId()).orElseThrow();
            User winningUser = userRepository.findById(room.getHighestBidderId()).orElseThrow();

            TeamPlayer teamPlayer = new TeamPlayer();
            teamPlayer.setTeamId(winningTeam.getId());
            teamPlayer.setPlayerId(player.getId());
            teamPlayer.setBoughtFor(room.getCurrentHighestBid());
            teamPlayerRepository.save(teamPlayer);

            // Deduct logic mathematically summing reality
            List<TeamPlayer> squad = teamPlayerRepository.findByTeamId(winningTeam.getId());
            double totalSpentNow = squad.stream().mapToDouble(tp -> tp.getBoughtFor() != null ? tp.getBoughtFor() : 0.0).sum();
            winningTeam.setTotalSpent(totalSpentNow);
            winningTeam.setBudgetRemaining(room.getBaseBudget() - totalSpentNow);
            teamRepository.save(winningTeam);

            // Do NOT globally mark player as sold — sold state is tracked per-room via TeamPlayer records
            Double soldPrice = room.getCurrentHighestBid();

            // Reset room state
            room.setCurrentPlayerId(null);
            room.setTimerEndsAt(null);
            room.setCurrentHighestBid(0.0);
            room.setHighestBidderId(null);
            room.setStatus("WAITING"); // set back to waiting until next pulled
            roomRepository.save(room);

            broadcastMessage(room.getRoomCode(), "PLAYER_SOLD", "SOLD to " + winningUser.getUsername(), soldPrice);

            // Move to next player automatically
            scheduler.schedule(() -> {
                try {
                    applicationContext.getBean(AuctionEngineService.class).drawNextPlayer(roomId);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, 5, TimeUnit.SECONDS);
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void skipPlayer(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                throw new RuntimeException("Auction has already ended and cannot be started again.");
            }
            if (roomTimers.containsKey(roomId)) {
                roomTimers.get(roomId).cancel(false);
                roomTimers.remove(roomId);
            }
            if (room.getCurrentPlayerId() != null) {
                // Do NOT globally mark player as unsold — stays available in other rooms
                // But track it as skipped within this room
                addSkippedPlayer(room, room.getCurrentPlayerId());
                broadcastMessage(room.getRoomCode(), "PLAYER_UNSOLD", "Player skipped and is UNSOLD.", 0.0);
            }
            room.setCurrentPlayerId(null);
            room.setTimerEndsAt(null);
            room.setCurrentHighestBid(0.0);
            room.setHighestBidderId(null);
            roomRepository.save(room);
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void pauseAuction(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                throw new RuntimeException("Auction has already ended and cannot be started again.");
            }
            if ("PAUSED".equals(room.getStatus())) return;

            room.setStatus("PAUSED");
            if (roomTimers.containsKey(roomId) && room.getTimerEndsAt() != null) {
                long remainingMillis = room.getTimerEndsAt() - System.currentTimeMillis();
                room.setTimerEndsAt(remainingMillis > 0 ? remainingMillis : 0);
                roomTimers.get(roomId).cancel(false);
                roomTimers.remove(roomId);
            }
            roomRepository.save(room);
            broadcastMessage(room.getRoomCode(), "AUCTION_PAUSED", "Auction Paused", 0.0);
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void resumeAuction(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                throw new RuntimeException("Auction has already ended and cannot be started again.");
            }
            if (!"PAUSED".equals(room.getStatus())) return;

            room.setStatus("ACTIVE");
            if (room.getTimerEndsAt() != null && room.getCurrentPlayerId() != null) {
                long remainingMillis = room.getTimerEndsAt();
                long newEndsAt = System.currentTimeMillis() + remainingMillis;
                room.setTimerEndsAt(newEndsAt);
                ScheduledFuture<?> future = scheduler.schedule(() -> {
                    try {
                        applicationContext.getBean(AuctionEngineService.class).sellPlayer(roomId);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, remainingMillis, TimeUnit.MILLISECONDS);
                roomTimers.put(roomId, future);
            } else {
                room.setTimerEndsAt(null);
            }
            roomRepository.save(room);
            broadcastMessage(room.getRoomCode(), "AUCTION_RESUMED", "Auction Resumed", 0.0);
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public Player drawNextPlayer(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            if ("ENDED".equalsIgnoreCase(room.getStatus())) {
                throw new RuntimeException("Auction has already ended and cannot be started again.");
            }

            // Start the room from waiting (no bots, only real users)
            if ("WAITING".equals(room.getStatus()) && room.getCurrentPlayerId() == null) {
                // Bots have been removed from the game. True multiplayer mode only.
            }

            if (room.getCurrentPlayerId() != null) {
                throw new RuntimeException("A player is already actively being auctioned.");
            }

            // Compute which players are already sold IN THIS ROOM (bought by a team)
            java.util.Set<Long> soldInThisRoom = teamRepository.findByRoomId(roomId).stream()
                    .flatMap(t -> teamPlayerRepository.findByTeamId(t.getId()).stream())
                    .map(TeamPlayer::getPlayerId)
                    .collect(java.util.stream.Collectors.toSet());

            // Also exclude players skipped/unsold within this room session
            java.util.Set<Long> skippedInThisRoom = getSkippedPlayerIds(room);

            List<Player> unsoldPlayers = playerRepository.findAll().stream()
                    .filter(p -> !soldInThisRoom.contains(p.getId())
                            && !skippedInThisRoom.contains(p.getId())
                            && (room.getCurrentPlayerId() == null || !p.getId().equals(room.getCurrentPlayerId())))
                    .sorted((p1, p2) -> {
                        // 1. Marquee
                        boolean m1 = "Marquee".equals(p1.getCategory());
                        boolean m2 = "Marquee".equals(p2.getCategory());
                        if (m1 && !m2) return -1;
                        if (!m1 && m2) return 1;

                        // 2. All-rounders First Role
                        boolean ar1 = "All-rounder".equals(p1.getRole());
                        boolean ar2 = "All-rounder".equals(p2.getRole());
                        if (ar1 && !ar2) return -1;
                        if (!ar1 && ar2) return 1;

                        // 3. Bowlers
                        boolean b1 = "Bowler".equals(p1.getRole());
                        boolean b2 = "Bowler".equals(p2.getRole());
                        if (b1 && !b2) return -1;
                        if (!b1 && b2) return 1;

                        // 4. Default by BasePrice descending
                        return p2.getBasePrice().compareTo(p1.getBasePrice());
                    })
                    .toList();

            if ("QUICK".equals(room.getGameMode())) {
                unsoldPlayers = unsoldPlayers.stream().limit(30).toList();
            }

            if (unsoldPlayers.isEmpty()) {
                endAuction(roomId);
                throw new RuntimeException("No more players available! Auction has ended.");
            }

            Player nextPlayer = unsoldPlayers.get(0);

            room.setStatus("ACTIVE");
            room.setCurrentPlayerId(nextPlayer.getId());
            room.setCurrentHighestBid(nextPlayer.getBasePrice());
            room.setHighestBidderId(null);
            
            Integer duration = room.getTimerDurationSeconds() != null ? room.getTimerDurationSeconds() : 60;
            long timerEndsAt = System.currentTimeMillis() + (duration * 1000L);
            room.setTimerEndsAt(timerEndsAt);
            roomRepository.save(room);

            if (roomTimers.containsKey(room.getId())) {
                roomTimers.get(room.getId()).cancel(false);
            }

            ScheduledFuture<?> future = scheduler.schedule(() -> {
                try {
                    applicationContext.getBean(AuctionEngineService.class).sellPlayer(room.getId());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, duration, TimeUnit.SECONDS);
            roomTimers.put(room.getId(), future);

            AuctionUpdateMessage update = AuctionUpdateMessage.builder()
                    .type("PLAYER_DRAWN")
                    .playerId(nextPlayer.getId())
                    .currentHighestBid(nextPlayer.getBasePrice())
                    .timeRemaining(duration)
                    .message("New player: " + nextPlayer.getName())
                    .build();
                    
            sendUpdateAfterCommit(room.getRoomCode(), update);

            return nextPlayer;
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public void endAuction(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        String roomCode = null;
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();
            room.setStatus("ENDED");
            room.setCurrentPlayerId(null);
            room.setTimerEndsAt(null);
            room.setInsightGenerationStatus("GENERATING");
            room.setInsightGenerationMessage("Generating post-auction intelligence.");
            if (roomTimers.containsKey(roomId)) {
                roomTimers.get(roomId).cancel(false);
                roomTimers.remove(roomId);
            }
            roomRepository.save(room);
            roomCode = room.getRoomCode();
            broadcastMessage(room.getRoomCode(), "AUCTION_ENDED", "Auction Concluded.", 0.0);
        } finally {
            lock.unlock();
        }

        String finalRoomCode = roomCode;
        scheduler.schedule(() -> {
            try {
                postAuctionIntelligenceService.generateAndPersistRoomInsights(roomId);
            } catch (Exception e) {
                roomRepository.findById(roomId).ifPresent(r -> {
                    r.setInsightGenerationStatus("FAILED");
                    r.setInsightGenerationMessage("Intelligence generation failed. Statistical fallback is available.");
                    roomRepository.save(r);
                });
                if (finalRoomCode == null) {
                    return;
                }
                messagingTemplate.convertAndSend("/topic/room/" + finalRoomCode,
                        com.ipl.auction.dto.AuctionUpdateMessage.builder()
                                .type("INSIGHTS_READY")
                                .message("Post-auction intelligence generation failed. Showing statistical fallback.")
                                .build());
            }
        }, 1, TimeUnit.SECONDS);
    }

    @Transactional
    public void deleteRoom(Long roomId) {
        ReentrantLock lock = getLock(roomId);
        lock.lock();
        try {
            AuctionRoom room = roomRepository.findById(roomId).orElseThrow();

            if (roomTimers.containsKey(roomId)) {
                roomTimers.get(roomId).cancel(false);
                roomTimers.remove(roomId);
            }

            // Cleanup associated data
            List<Bid> bids = bidRepository.findAll().stream().filter(b -> b.getRoomId().equals(roomId)).toList();
            bidRepository.deleteAll(bids);

            List<Team> teams = teamRepository.findByRoomId(roomId);
            for (Team t : teams) {
                List<TeamPlayer> squad = teamPlayerRepository.findByTeamId(t.getId());
                teamPlayerRepository.deleteAll(squad);
            }
            teamRepository.deleteAll(teams);
            
            String roomCode = room.getRoomCode();
            roomRepository.delete(room);
            
            AuctionUpdateMessage update = AuctionUpdateMessage.builder()
                    .type("ROOM_DELETED")
                    .message("The host has deleted this room.")
                    .build();
            sendUpdateAfterCommit(roomCode, update);

        } finally {
            roomLocks.remove(roomId);
            lock.unlock();
        }
    }

    private void broadcastMessage(String roomCode, String type, String message, Double bid) {
        AuctionUpdateMessage update = AuctionUpdateMessage.builder()
                .type(type)
                .message(message)
                .currentHighestBid(bid)
                .build();
        sendUpdateAfterCommit(roomCode, update);
    }

    private void sendUpdateAfterCommit(String roomCode, AuctionUpdateMessage update) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    messagingTemplate.convertAndSend("/topic/room/" + roomCode, update);
                }
            });
        } else {
            messagingTemplate.convertAndSend("/topic/room/" + roomCode, update);
        }
    }

    // Removed prepareRoomBots method since AI bots are explicitly banned.

    private void sendError(String username, String errorMessage) {
        AuctionUpdateMessage errorMsg = AuctionUpdateMessage.builder()
                .type("ERROR")
                .message(errorMessage)
                .build();
        messagingTemplate.convertAndSendToUser(username, "/queue/reply", errorMsg);
    }

    @PreDestroy
    public void cleanup() {
        scheduler.shutdown();
    }

    /** Adds a player ID to the room's per-room skipped list (comma-separated string). */
    private void addSkippedPlayer(AuctionRoom room, Long playerId) {
        String current = room.getSkippedPlayerIds();
        if (current == null || current.isBlank()) {
            room.setSkippedPlayerIds(String.valueOf(playerId));
        } else if (!java.util.Arrays.asList(current.split(",")).contains(String.valueOf(playerId))) {
            room.setSkippedPlayerIds(current + "," + playerId);
        }
    }

    /** Returns the set of player IDs skipped/unsold in this room. */
    private java.util.Set<Long> getSkippedPlayerIds(AuctionRoom room) {
        String raw = room.getSkippedPlayerIds();
        if (raw == null || raw.isBlank()) return java.util.Collections.emptySet();
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (String s : raw.split(",")) {
            try { ids.add(Long.parseLong(s.trim())); } catch (NumberFormatException ignored) {}
        }
        return ids;
    }
}

