package com.cricauction.modules.discovery.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiscoveryPersistenceService {

    private final JdbcTemplate jdbcTemplate;

    public void recordSearch(Long userId, String query, String searchType) {
        if (query == null || query.isBlank()) {
            return;
        }
        String cleanQ = query.trim();

        CompletableFuture.runAsync(() -> {
            try {
                if (userId != null) {
                    jdbcTemplate.update(
                            "INSERT INTO user_search_history (user_id, query, search_type, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)",
                            userId, cleanQ, searchType != null ? searchType.toUpperCase() : "ALL"
                    );
                }
                jdbcTemplate.update(
                        "INSERT INTO search_trending_queries (query, search_count, city, updated_at) " +
                        "VALUES (?, 1, 'Surat', CURRENT_TIMESTAMP) " +
                        "ON CONFLICT (query) DO UPDATE SET search_count = search_trending_queries.search_count + 1, updated_at = CURRENT_TIMESTAMP",
                        cleanQ
                );
            } catch (Exception e) {
                log.debug("Async search logging error: {}", e.getMessage());
            }
        });
    }
}
