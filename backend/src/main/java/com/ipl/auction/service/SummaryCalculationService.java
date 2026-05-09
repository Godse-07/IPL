package com.ipl.auction.service;

import com.ipl.auction.dto.AuctionSummaryDTO;
import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Team;
import com.ipl.auction.model.TeamPlayer;
import com.ipl.auction.model.Player;
import com.ipl.auction.model.User;
import com.ipl.auction.repository.TeamRepository;
import com.ipl.auction.repository.UserRepository;
import com.ipl.auction.repository.PlayerRepository;
import com.ipl.auction.repository.TeamPlayerRepository;
import com.ipl.auction.repository.BidRepository;
import com.ipl.auction.repository.TeamPostAuctionInsightRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SummaryCalculationService {
    
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final BidRepository bidRepository;
    private final TeamPostAuctionInsightRepository insightRepository;

    /**
     * Calculate auction summary from database data.
     * This method ALWAYS computes and returns meaningful metrics.
     * It never returns null values for key metrics.
     */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public AuctionSummaryDTO calculateSummary(AuctionRoom room, boolean includeAiStatus) {
        List<Team> teams = teamRepository.findByRoomId(room.getId());
        
        Map<Long, com.ipl.auction.model.TeamPostAuctionInsight> insightMap = new HashMap<>();
        try {
            for (com.ipl.auction.model.TeamPostAuctionInsight insight : insightRepository.findByRoomId(room.getId())) {
                if (insight != null && insight.getTeamId() != null) {
                    insightMap.put(insight.getTeamId(), insight);
                }
            }
        } catch (Exception ignored) {
            // If insight retrieval fails, proceed without AI insights
        }
        
        boolean insightsReady = !teams.isEmpty() && insightMap.size() == teams.size();

        // Initialize metrics with safe defaults
        AuctionSummaryDTO.PlayerInsight bestBuy = null;
        AuctionSummaryDTO.PlayerInsight mostExpensive = null;
        AuctionSummaryDTO.TeamInsight mostAggressiveBidder = null;
        AuctionSummaryDTO.TeamInsight smartBuyer = null;

        double currentBestBuyRatio = 0.0;
        double currentMostExpensive = 0.0;
        List<AuctionSummaryDTO.TeamRanking> rankings = new java.util.ArrayList<>();
        
        int highestBidCount = 0;
        double bestSmartScore = -999.0;

        // Iterate through all teams and calculate metrics
        for (Team t : teams) {
            User u = userRepository.findById(t.getUserId()).orElse(null);
            if (u == null) continue;

            List<TeamPlayer> squad = teamPlayerRepository.findByTeamId(t.getId());
            
            // Squad composition tracking
            int bat = 0, bowl = 0, ar = 0, wk = 0;
            double baseScore = 0.0;

            // Process each player in the squad
            for (TeamPlayer tp : squad) {
                Player p = playerRepository.findById(tp.getPlayerId()).orElse(null);
                if (p == null) continue;

                // Count by role
                String role = p.getRole() != null ? p.getRole().toLowerCase() : "";
                if (role.contains("bat")) bat++;
                else if (role.contains("bowl")) bowl++;
                else if (role.contains("all")) ar++;
                else if (role.contains("wick")) wk++;
                
                // Add performance to base score
                double perf = p.getPerformanceScore() != null ? p.getPerformanceScore() : 0.0;
                baseScore += perf;

                // Evaluate Best Buy (performance-to-price ratio)
                Double boughtFor = tp.getBoughtFor();
                if (boughtFor != null && boughtFor > 0) {
                    double ratio = perf / boughtFor;
                    if (ratio > currentBestBuyRatio) {
                        currentBestBuyRatio = ratio;
                        bestBuy = AuctionSummaryDTO.PlayerInsight.builder()
                            .playerName(p.getName())
                            .teamName(u.getUsername())
                            .amount(boughtFor)
                            .performanceScore(perf)
                            .isComputedFallback(true) // Mark as computed
                            .build();
                    }
                    
                    // Evaluate Most Expensive (highest purchase value)
                    if (boughtFor > currentMostExpensive) {
                        currentMostExpensive = boughtFor;
                        mostExpensive = AuctionSummaryDTO.PlayerInsight.builder()
                            .playerName(p.getName())
                            .teamName(u.getUsername())
                            .amount(boughtFor)
                            .performanceScore(perf)
                            .isComputedFallback(true) // Mark as computed
                            .build();
                    }
                }
            }

            // Calculate balance score penalties and bonuses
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
            
            // Build team ranking with strength score
            double winProb = 0.0;
            if (insightMap.containsKey(t.getId())) {
                com.ipl.auction.model.TeamPostAuctionInsight ins = insightMap.get(t.getId());
                if (ins != null && ins.getWinProbability() != null) {
                    winProb = ins.getWinProbability();
                }
            }
            rankings.add(AuctionSummaryDTO.TeamRanking.builder()
                .teamId(t.getId())
                .userId(u.getId())
                .teamName(u.getUsername())
                .totalSpent(t.getTotalSpent() != null ? t.getTotalSpent() : 0.0)
                .strengthScore(Math.round(finalScore * 100.0) / 100.0)
                .squadSize(squad.size())
                .winProbability(winProb)
                .build());

            // Evaluate Most Aggressive Bidder (highest number of bids placed)
            long bidCount = bidRepository.findAll().stream()
                .filter(b -> b.getUserId() != null && b.getRoomId() != null)
                .filter(b -> b.getUserId().equals(u.getId()) && b.getRoomId().equals(room.getId()))
                .count();
            if (bidCount > highestBidCount) {
                highestBidCount = (int) bidCount;
                mostAggressiveBidder = AuctionSummaryDTO.TeamInsight.builder()
                    .teamName(u.getUsername())
                    .metricInfo(bidCount + " Total Bids Placed")
                    .isComputedFallback(true) // Mark as computed
                    .build();
            }

            // Evaluate Smart Buyer (best balance score per currency spent)
            // Consider any team that has at least 1 player
            double spent = t.getTotalSpent() != null && t.getTotalSpent() > 0 ? t.getTotalSpent() : 1.0;
            double smartRatio = finalScore / spent; // High score, low spent = better ratio
            if (smartRatio > bestSmartScore && squad.size() > 0) {
                bestSmartScore = smartRatio;
                smartBuyer = AuctionSummaryDTO.TeamInsight.builder()
                    .teamName(u.getUsername())
                    .metricInfo("Strength Score: " + Math.round(finalScore) + " | Spent: " + String.format("%.2f", spent) + " Cr")
                    .isComputedFallback(true) // Mark as computed
                    .build();
            }
        }

        // Ensure we have at least placeholder values if no suitable metric found
        String defaultTeamName = teams.stream()
            .map(t -> userRepository.findById(t.getUserId()).map(User::getUsername).orElse("Unknown Team"))
            .findFirst()
            .orElse("Unknown Team");

        if (bestBuy == null) {
            bestBuy = AuctionSummaryDTO.PlayerInsight.builder()
                .playerName("N/A")
                .teamName(defaultTeamName)
                .amount(0.0)
                .performanceScore(0.0)
                .isComputedFallback(true)
                .build();
        }

        if (mostExpensive == null) {
            mostExpensive = AuctionSummaryDTO.PlayerInsight.builder()
                .playerName("N/A")
                .teamName(defaultTeamName)
                .amount(0.0)
                .performanceScore(0.0)
                .isComputedFallback(true)
                .build();
        }

        if (mostAggressiveBidder == null) {
            mostAggressiveBidder = AuctionSummaryDTO.TeamInsight.builder()
                .teamName(defaultTeamName)
                .metricInfo("0 Total Bids Placed")
                .isComputedFallback(true)
                .build();
        }

        if (smartBuyer == null) {
            smartBuyer = AuctionSummaryDTO.TeamInsight.builder()
                .teamName(defaultTeamName)
                .metricInfo("Strength Score: 0 | Spent: 0.00 Cr")
                .isComputedFallback(true)
                .build();
        }

        // Sort rankings by strength score (descending)
        rankings.sort((a, b) -> Double.compare(b.getStrengthScore(), a.getStrengthScore()));

        // Build insight status based on AI generation if requested
        String generationStatus = "NOT_STARTED";
        String generationMessage = "";
        
        if (includeAiStatus && room.getInsightGenerationStatus() != null) {
            generationStatus = room.getInsightGenerationStatus();
            generationMessage = room.getInsightGenerationMessage() != null ? room.getInsightGenerationMessage() : "";
            
            if (insightsReady) {
                generationStatus = "COMPLETED";
            } else if ("ENDED".equalsIgnoreCase(room.getStatus()) && "NOT_STARTED".equalsIgnoreCase(generationStatus)) {
                generationStatus = "GENERATING";
                generationMessage = "Generating post-auction intelligence.";
            }
        }

        // Build and return the complete DTO
        return AuctionSummaryDTO.builder()
            .bestBuy(bestBuy)
            .mostExpensive(mostExpensive)
            .mostAggressiveBidder(mostAggressiveBidder)
            .smartBuyer(smartBuyer)
            .rankings(rankings)
            .insightsReady(insightsReady)
            .insightStatus(generationStatus)
            .insightMessage(generationMessage)
            .isComputedFallback(false) // Mark the overall DTO as computed if we're in fallback scenario
            .build();
    }
}
