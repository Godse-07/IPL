package com.ipl.auction.controller;

import com.ipl.auction.dto.ApiResponse;
import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Player;
import com.ipl.auction.model.Team;
import com.ipl.auction.model.TeamPlayer;
import com.ipl.auction.model.User;
import com.ipl.auction.repository.AuctionRoomRepository;
import com.ipl.auction.repository.PlayerRepository;
import com.ipl.auction.repository.TeamPlayerRepository;
import com.ipl.auction.repository.TeamRepository;
import com.ipl.auction.repository.UserRepository;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RankingsController {

    private final AuctionRoomRepository roomRepository;
    private final TeamRepository teamRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;

    @Data
    @Builder
    public static class TeamRanking {
        private String teamName;
        private int totalPlayers;
        private int totalOverseas;
        private double totalSpent;
        private double strengthScore;
        private int rank;
    }

    @GetMapping("/{code}/rankings")
    public ResponseEntity<?> getRoomRankings(@PathVariable String code) {
        Optional<AuctionRoom> roomOpt = roomRepository.findByRoomCodeIgnoreCase(code);
        if (roomOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Room not found", "ROOM_NOT_FOUND"));
        }
        AuctionRoom room = roomOpt.get();

        List<Team> teams = teamRepository.findAll().stream()
                .filter(t -> t.getRoomId().equals(room.getId()))
                .toList();

        List<TeamRanking> rankings = new ArrayList<>();

        for (Team team : teams) {
            User user = userRepository.findById(team.getUserId()).orElseThrow();
            List<TeamPlayer> squad = teamPlayerRepository.findByTeamId(team.getId());
            
            int totalPlayers = squad.size();
            int totalOverseas = 0;
            int totalBatters = 0;
            int totalBowlers = 0;
            int totalAllRounders = 0;
            int totalWk = 0;
            double baseScore = 0.0;

            for (TeamPlayer tp : squad) {
                Player p = playerRepository.findById(tp.getPlayerId()).orElse(null);
                if (p != null) {
                    if (!"India".equalsIgnoreCase(p.getCountry())) totalOverseas++;
                    if ("Batsman".equalsIgnoreCase(p.getRole())) totalBatters++;
                    else if ("Bowler".equalsIgnoreCase(p.getRole())) totalBowlers++;
                    else if ("All-rounder".equalsIgnoreCase(p.getRole())) totalAllRounders++;
                    else if ("Wicketkeeper".equalsIgnoreCase(p.getRole())) totalWk++;

                    baseScore += (p.getPerformanceScore() != null ? p.getPerformanceScore() : 0.0);
                }
            }

            double penalties = 0.0;
            if (totalWk == 0) penalties += 50.0; // Severe penalty for no wicketkeeper
            if (totalWk > 3) penalties += 20.0; // Penalty for too many keepers
            if (totalBatters < 4) penalties += 30.0; // Needs depth
            if (totalBowlers < 4) penalties += 30.0; // Needs depth
            if (totalAllRounders == 0) penalties += 25.0; // Needs balance

            double balanceBonus = 0.0;
            // Realistic IPL starting XI balance usually requires 4-5 pure batters, 1-2 good all-rounders, 1 pure keeper, 4 pure bowlers.
            if (totalBatters >= 5 && totalBowlers >= 4 && totalAllRounders >= 2 && totalWk >= 1) {
                balanceBonus = 40.0;
            } else if (totalBatters >= 4 && totalBowlers >= 4 && totalAllRounders >= 1 && totalWk >= 1) {
                balanceBonus = 20.0;
            }

            double finalScore = baseScore + balanceBonus - penalties;
            if (finalScore < 0) finalScore = 0;

            rankings.add(TeamRanking.builder()
                    .teamName(user.getUsername() + "'s XI")
                    .totalPlayers(totalPlayers)
                    .totalOverseas(totalOverseas)
                    .totalSpent(team.getTotalSpent())
                    .strengthScore(Math.round(finalScore * 100.0) / 100.0)
                    .build());
        }

        // Sort descending by score
        rankings.sort(Comparator.comparingDouble(TeamRanking::getStrengthScore).reversed());

        // Assign ranks
        for (int i = 0; i < rankings.size(); i++) {
            rankings.get(i).setRank(i + 1);
        }

        return ResponseEntity.ok(ApiResponse.success(rankings, "Rankings calculated"));
    }
}
