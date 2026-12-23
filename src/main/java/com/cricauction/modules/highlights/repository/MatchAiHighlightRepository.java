package com.cricauction.modules.highlights.repository;

import com.cricauction.modules.highlights.entity.MatchAiHighlight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchAiHighlightRepository extends JpaRepository<MatchAiHighlight, Long> {

    Optional<MatchAiHighlight> findByPublicId(String publicId);

    @Query("SELECT h FROM MatchAiHighlight h WHERE h.match.id = :matchId OR h.match.publicId = :identifier ORDER BY h.createdAt DESC")
    List<MatchAiHighlight> findByMatchIdentifier(@Param("identifier") String identifier, @Param("matchId") Long matchId);

    @Query("SELECT h FROM MatchAiHighlight h WHERE h.tournament.id = :tournamentId OR h.tournament.publicId = :identifier ORDER BY h.createdAt DESC")
    List<MatchAiHighlight> findByTournamentIdentifier(@Param("identifier") String identifier, @Param("tournamentId") Long tournamentId);
}
