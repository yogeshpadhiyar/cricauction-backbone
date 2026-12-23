package com.cricauction.modules.attendance.repository;

import com.cricauction.modules.attendance.entity.MatchAttendancePoll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatchAttendancePollRepository extends JpaRepository<MatchAttendancePoll, Long> {
    Optional<MatchAttendancePoll> findByTeamIdAndMatchId(Long teamId, Long matchId);
}
