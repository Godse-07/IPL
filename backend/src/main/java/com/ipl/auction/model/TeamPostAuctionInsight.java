package com.ipl.auction.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "team_post_auction_insights")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeamPostAuctionInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    @Column(nullable = false, unique = true)
    private Long teamId;

    @Column(columnDefinition = "TEXT")
    private String battingFirstXiJson;

    @Column(columnDefinition = "TEXT")
    private String bowlingFirstXiJson;

    private String impactPlayerBattingFirst;

    private String impactPlayerBowlingFirst;

    @Column(columnDefinition = "TEXT")
    private String strengthsJson;

    @Column(columnDefinition = "TEXT")
    private String weaknessesJson;

    private Double battingStrengthScore;

    private Double bowlingStrengthScore;

    private Double balanceScore;

    private Double budgetEfficiencyScore;

    private Double winProbability;

    @Column(columnDefinition = "TEXT")
    private String aiSummary;

    private String generatedModel;

    private LocalDateTime generatedAt;
}
