package com.cricauction.modules.rainanddls.repository;

import com.cricauction.modules.rainanddls.entity.SuperOverInnings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SuperOverInningsRepository extends JpaRepository<SuperOverInnings, Long> {
    Optional<SuperOverInnings> findByPublicId(String publicId);

    @Query("SELECT s FROM SuperOverInnings s JOIN FETCH s.battingFirstTeam JOIN FETCH s.bowlingFirstTeam WHERE s.match.id = :matchId ORDER BY s.superOverNumber DESC")
    List<SuperOverInnings> findByMatchIdWithTeamsDesc(@Param("matchId") Long matchId);

    Optional<SuperOverInnings> findFirstByMatchIdOrderBySuperOverNumberDesc(Long matchId);
}
