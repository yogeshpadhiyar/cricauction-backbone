package com.cricauction.modules.highlights.repository;

import com.cricauction.modules.highlights.entity.HighlightGenerationJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HighlightGenerationJobRepository extends JpaRepository<HighlightGenerationJob, Long> {
    Optional<HighlightGenerationJob> findByJobId(String jobId);
}
