package com.cricauction.modules.discovery.repository;

import com.cricauction.modules.discovery.entity.SearchTrendingQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SearchTrendingQueryRepository extends JpaRepository<SearchTrendingQuery, Long> {
    Optional<SearchTrendingQuery> findByQuery(String query);
    List<SearchTrendingQuery> findTop10ByOrderBySearchCountDesc();

    @Modifying
    @Query("UPDATE SearchTrendingQuery q SET q.searchCount = q.searchCount + 1, q.updatedAt = CURRENT_TIMESTAMP WHERE q.query = :query")
    int incrementCount(@Param("query") String query);
}
