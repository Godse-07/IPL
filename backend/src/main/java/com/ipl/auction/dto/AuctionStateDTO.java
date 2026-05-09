package com.ipl.auction.dto;

import com.ipl.auction.model.Player;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuctionStateDTO {
    private Player currentPlayer;
    private Double currentBid;
    private String highestBidder;
    private Long timerRemaining;
    private String auctionStatus;
    private java.util.List<BidEntry> bidHistory;

    @Data
    @Builder
    public static class BidEntry {
        private String username;
        private Double amount;
    }
}
