package com.ipl.auction.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class AuctionSummaryDTO {
    private PlayerInsight bestBuy;
    private PlayerInsight mostExpensive;
    private TeamInsight mostAggressiveBidder;
    private TeamInsight smartBuyer;
    private List<TeamRanking> rankings;
    private Boolean insightsReady;
    private String insightStatus;
    private String insightMessage;
    private Boolean isComputedFallback; // True if metrics are from fallback calculation, not AI

    @Data
    @Builder
    public static class PlayerInsight {
        private String playerName;
        private String teamName;
        private Double amount;
        private Double performanceScore;
        private Boolean isComputedFallback; // True if computed from DB, not AI-generated
    }

    @Data
    @Builder
    public static class TeamInsight {
        private String teamName;
        private String metricInfo; // e.g., "150 Bids placed", "Balanced Squad 95/100"
        private Boolean isComputedFallback; // True if computed from DB, not AI-generated
    }

    @Data
    @Builder
    public static class TeamRanking {
        private Long teamId;
        private Long userId;
        private String teamName;
        private Double totalSpent;
        private Double strengthScore;
        private int squadSize;
        private Double winProbability;
    }
}
