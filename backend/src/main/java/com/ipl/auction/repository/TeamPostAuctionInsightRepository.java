package com.ipl.auction.repository;

import com.ipl.auction.model.TeamPostAuctionInsight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamPostAuctionInsightRepository extends JpaRepository<TeamPostAuctionInsight, Long> {
    Optional<TeamPostAuctionInsight> findByTeamId(Long teamId);
    List<TeamPostAuctionInsight> findByRoomId(Long roomId);
}
