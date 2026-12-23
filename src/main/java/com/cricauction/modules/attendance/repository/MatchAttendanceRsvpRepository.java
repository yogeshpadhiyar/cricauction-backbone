package com.cricauction.modules.attendance.repository;

import com.cricauction.modules.attendance.entity.MatchAttendanceRsvp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchAttendanceRsvpRepository extends JpaRepository<MatchAttendanceRsvp, Long> {
    List<MatchAttendanceRsvp> findByPollIdOrderByIdAsc(Long pollId);
    Optional<MatchAttendanceRsvp> findByPollIdAndPlayerId(Long pollId, String playerId);
    long countByPollId(Long pollId);
}
