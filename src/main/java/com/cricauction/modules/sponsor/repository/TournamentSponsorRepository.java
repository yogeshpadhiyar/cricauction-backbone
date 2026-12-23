package com.cricauction.modules.sponsor.repository;

import com.cricauction.modules.sponsor.entity.TournamentSponsor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentSponsorRepository extends JpaRepository<TournamentSponsor, Long> {
    Optional<TournamentSponsor> findByPublicId(String publicId);
    List<TournamentSponsor> findByTournamentIdAndIsActiveTrueOrderByIdDesc(Long tournamentId);
    Optional<TournamentSponsor> findByTournamentIdAndPublicId(Long tournamentId, String publicId);

    @Query("SELECT s FROM TournamentSponsor s WHERE s.publicId = :publicId OR CAST(s.id AS string) = :publicId")
    Optional<TournamentSponsor> findByIdentifier(@Param("publicId") String publicId);
}
