package com.ipl.auction.repository;
import com.ipl.auction.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByRoomIdAndUserId(Long roomId, Long userId);
    Optional<Team> findByRoomIdAndId(Long roomId, Long id);
    List<Team> findByRoomId(Long roomId);
}
