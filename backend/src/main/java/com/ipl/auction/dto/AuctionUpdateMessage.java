package com.ipl.auction.dto;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuctionUpdateMessage {
    private String type; // NEW_PLAYER, BID_UPDATE, SOLD, TIMER_UPDATE, ERROR
    private Long playerId;
    private Double currentHighestBid;
    private String highestBidderName;
    private Integer timeRemaining;
    private String message;
    private java.util.List<com.ipl.auction.dto.AuctionStateDTO.BidEntry> bidHistory;
}
