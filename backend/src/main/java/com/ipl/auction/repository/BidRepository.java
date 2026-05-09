package com.ipl.auction.repository;

import com.ipl.auction.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BidRepository extends JpaRepository<Bid, Long> {
    @Query("SELECT MAX(b.amount) FROM Bid b WHERE b.roomId = :roomId AND b.playerId = :playerId")
    Double findHighestBid(@Param("roomId") Long roomId, @Param("playerId") Long playerId);

    java.util.List<Bid> findTop2ByRoomIdAndPlayerIdOrderByTimestampDesc(Long roomId, Long playerId);
}
