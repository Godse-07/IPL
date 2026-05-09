package com.ipl.auction.dto;
import lombok.Data;
@Data
public class BidMessage {
    private Long roomId;
    private Long playerId;
    private Double amount;
    private String username;
}
