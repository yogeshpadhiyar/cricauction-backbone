package com.cricauction.modules.whitelabel.service;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.whitelabel.dto.request.*;
import com.cricauction.modules.whitelabel.dto.response.ConfigureWhiteLabelResponse;
import com.cricauction.modules.whitelabel.entity.BroadcastOverlayToken;
import com.cricauction.modules.whitelabel.entity.WhiteLabelConfig;
import com.cricauction.modules.whitelabel.repository.BroadcastOverlayTokenRepository;
import com.cricauction.modules.whitelabel.repository.WhiteLabelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteLabelPersistenceService {

    private final WhiteLabelConfigRepository configRepository;
    private final BroadcastOverlayTokenRepository tokenRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireWhiteLabelAdvisoryLock(Long tournId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 11000000000L + tournId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ConfigureWhiteLabelResponse configureWhiteLabel(Tournament tournament, ConfigureWhiteLabelRequest request) {
        acquireWhiteLabelAdvisoryLock(tournament.getId());

        String domain = (request.getCustomDomain() != null && !request.getCustomDomain().isBlank()) ?
                request.getCustomDomain().trim() : tournament.getSlug() + ".cricauction.app";
        String portal = "https://" + domain;

        jdbcTemplate.update(
                "INSERT INTO white_label_configs (tournament_id, app_name, primary_color_hex, accent_color_hex, custom_domain, portal_url, exclusive_sponsor_only, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (tournament_id) DO UPDATE SET app_name = EXCLUDED.app_name, primary_color_hex = EXCLUDED.primary_color_hex, accent_color_hex = EXCLUDED.accent_color_hex, custom_domain = EXCLUDED.custom_domain, portal_url = EXCLUDED.portal_url, exclusive_sponsor_only = EXCLUDED.exclusive_sponsor_only, updated_at = CURRENT_TIMESTAMP",
                tournament.getId(), request.getAppName().trim(), request.getPrimaryColorHex(), request.getAccentColorHex(), domain, portal, request.getExclusiveSponsorOnly()
        );

        return ConfigureWhiteLabelResponse.builder()
                .portalUrl(portal)
                .theme(Map.of("primary", request.getPrimaryColorHex(), "accent", request.getAccentColorHex()))
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void triggerBroadcastGraphic(Match match, TriggerGraphicRequest request) {
        String tokenStr = "ovl_" + match.getPublicId();

        jdbcTemplate.update(
                "INSERT INTO broadcast_overlay_tokens (match_id, overlay_token, last_triggered_graphic, sponsor_logo_url, graphic_duration_seconds, triggered_at, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (match_id) DO UPDATE SET last_triggered_graphic = EXCLUDED.last_triggered_graphic, sponsor_logo_url = EXCLUDED.sponsor_logo_url, graphic_duration_seconds = EXCLUDED.graphic_duration_seconds, triggered_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP",
                match.getId(), tokenStr, request.getGraphicType(), request.getSponsorLogoUrl(), request.getDurationSeconds()
        );
    }
}
