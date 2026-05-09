package com.ipl.auction.repository;
import com.ipl.auction.model.AuctionRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface AuctionRoomRepository extends JpaRepository<AuctionRoom, Long> {
    Optional<AuctionRoom> findByRoomCode(String roomCode);
    Optional<AuctionRoom> findByRoomCodeIgnoreCase(String roomCode);
    java.util.List<AuctionRoom> findByIsPrivateFalseAndStatus(String status);
    List<AuctionRoom> findByIsPrivateFalseAndStatusInOrderByIdDesc(List<String> statuses);
}
