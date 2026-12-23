package com.cricauction.modules.officials.repository;

import com.cricauction.modules.officials.entity.OfficialCertification;
import com.cricauction.modules.officials.entity.enums.OfficialType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OfficialCertificationRepository extends JpaRepository<OfficialCertification, Long> {

    Optional<OfficialCertification> findByUserIdAndOfficialType(Long userId, OfficialType officialType);

    @Query("SELECT c FROM OfficialCertification c JOIN FETCH c.user WHERE (:officialType IS NULL OR c.officialType = :officialType) AND (:city IS NULL OR LOWER(c.city) LIKE LOWER(CONCAT('%', :city, '%')))")
    List<OfficialCertification> searchOfficials(@Param("officialType") OfficialType officialType, @Param("city") String city);
}
