package com.cricauction.modules.officials.repository;

import com.cricauction.modules.officials.entity.MatchOfficial;
import com.cricauction.modules.officials.entity.enums.OfficialRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchOfficialRepository extends JpaRepository<MatchOfficial, Long> {

    @Query("SELECT o FROM MatchOfficial o JOIN FETCH o.officialUser WHERE o.match.id = :matchId")
    List<MatchOfficial> findByMatchIdWithUser(@Param("matchId") Long matchId);

    Optional<MatchOfficial> findByMatchIdAndRole(Long matchId, OfficialRole role);

    @Query("SELECT o FROM MatchOfficial o JOIN FETCH o.match m JOIN FETCH m.tournament WHERE o.officialUser.id = :userId ORDER BY m.scheduledAt ASC")
    List<MatchOfficial> findByOfficialUserIdWithMatch(@Param("userId") Long userId);
}
