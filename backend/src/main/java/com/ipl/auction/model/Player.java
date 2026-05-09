package com.ipl.auction.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "players")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String role; // Batsman, Bowler, All-rounder, Wicketkeeper
    private String country;
    private Double basePrice;
    private Boolean isSold = false;
    private Boolean isUnsold = false;
    private String category; // Marquee, Regular, Uncapped

    private Integer matchesPlayed;
    private Integer runs;
    private Integer wickets;
    private Double strikeRate;
    private Double performanceScore;
}
