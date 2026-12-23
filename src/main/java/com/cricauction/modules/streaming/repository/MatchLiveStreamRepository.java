package com.cricauction.modules.streaming.repository;

import com.cricauction.modules.streaming.entity.MatchLiveStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface MatchLiveStreamRepository extends JpaRepository<MatchLiveStream, Long> {

    Optional<MatchLiveStream> findByPublicId(String publicId);

    @Query("SELECT s FROM MatchLiveStream s WHERE s.match.id = :matchId AND s.status = :status ORDER BY s.startedAt DESC")
    List<MatchLiveStream> findStreamsByMatchIdAndStatus(@Param("matchId") Long matchId, @Param("status") String status);

    default Optional<MatchLiveStream> findLatestByMatchIdAndStatus(Long matchId, String status) {
        List<MatchLiveStream> list = findStreamsByMatchIdAndStatus(matchId, status);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.getFirst());
    }

    @Query("SELECT s FROM MatchLiveStream s WHERE (s.match.publicId = :identifier OR CAST(s.match.id AS string) = :identifier) AND s.status = 'LIVE' ORDER BY s.startedAt DESC")
    List<MatchLiveStream> findLiveStreamsByMatchIdentifier(@Param("identifier") String identifier);

    default Optional<MatchLiveStream> findLiveStreamByMatchIdentifier(String identifier) {
        List<MatchLiveStream> list = findLiveStreamsByMatchIdentifier(identifier);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.getFirst());
    }

    @Query("SELECT s FROM MatchLiveStream s WHERE (s.match.publicId = :identifier OR CAST(s.match.id AS string) = :identifier) ORDER BY s.startedAt DESC")
    List<MatchLiveStream> findStreamsByMatchIdentifier(@Param("identifier") String identifier);

    default Optional<MatchLiveStream> findLatestStreamByMatchIdentifier(String identifier) {
        List<MatchLiveStream> list = findStreamsByMatchIdentifier(identifier);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.getFirst());
    }

    @Query(value = "SELECT * FROM match_live_streams s WHERE " +
           "(CAST(:status AS text) IS NULL OR UPPER(s.status) = UPPER(CAST(:status AS text))) AND " +
           "(CAST(:city AS text) IS NULL OR LOWER(s.city) = LOWER(CAST(:city AS text)))",
           countQuery = "SELECT count(*) FROM match_live_streams s WHERE " +
           "(CAST(:status AS text) IS NULL OR UPPER(s.status) = UPPER(CAST(:status AS text))) AND " +
           "(CAST(:city AS text) IS NULL OR LOWER(s.city) = LOWER(CAST(:city AS text)))",
           nativeQuery = true)
    Page<MatchLiveStream> searchStreams(
            @Param("status") String status,
            @Param("city") String city,
            Pageable pageable
    );

    @Modifying
    @Query("UPDATE MatchLiveStream s SET s.status = 'ENDED', s.endedAt = :endedAt, s.vodUrl = :vodUrl, s.updatedAt = :endedAt WHERE s.id = :id")
    int endStream(
            @Param("id") Long id,
            @Param("endedAt") Instant endedAt,
            @Param("vodUrl") String vodUrl
    );
}
