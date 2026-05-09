package com.ipl.auction.dto;
import lombok.Data;

@Data
public class RoomCreateRequest {
    private String roomCode;
    private Double baseBudget;
    private String gameMode;
    private Boolean isPrivate;
    private Integer timerDurationSeconds;
    private Integer maxPlayersPerTeam;
}
