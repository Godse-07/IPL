package com.ipl.auction.dto;

import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Player;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RoomDetailsDTO {
    private AuctionRoom room;
    private Player currentPlayer;
    private List<TeamWrapper> teams;
    private List<com.ipl.auction.dto.AuctionStateDTO.BidEntry> bidHistory;

    @Data
    @Builder
    public static class TeamWrapper {
        private Long teamId;
        private Long userId;
        private String username;
        private Double budgetRemaining;
        private List<Player> squad;
    }
}
