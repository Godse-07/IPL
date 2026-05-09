package com.ipl.auction.repository;
import com.ipl.auction.model.TeamPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamPlayerRepository extends JpaRepository<TeamPlayer, Long> {
    List<TeamPlayer> findByTeamId(Long teamId);
}
