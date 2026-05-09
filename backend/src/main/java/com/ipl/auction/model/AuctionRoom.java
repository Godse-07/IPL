package com.ipl.auction.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "auction_rooms")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuctionRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String roomCode;

    private Long adminId;

    private String status; // WAITING, ACTIVE, CLOSED, ENDED

    private String gameMode = "FULL"; // FULL, QUICK
    private Boolean isPrivate = false;
    private Integer timerDurationSeconds = 60; // 30, 45, 60
    private Integer maxPlayersPerTeam = 25; // 15, 20, 25

    public Long getCreatedBy() {
        return this.adminId;
    }

    public void setCreatedBy(Long createdBy) {
        this.adminId = createdBy;
    }

    private Double baseBudget;

    private Long currentPlayerId;
    private Double currentHighestBid;
    private Long highestBidderId;
    private Long timerEndsAt;

    // NOT_STARTED, GENERATING, COMPLETED, FAILED
    private String insightGenerationStatus = "NOT_STARTED";

    @Column(length = 512)
    private String insightGenerationMessage;

    // Tracks player IDs skipped/unsold within THIS room (comma-separated, room-scoped)
    @Column(length = 4096)
    private String skippedPlayerIds = "";
}
