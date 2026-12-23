package com.cricauction.modules.highlights.service;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.highlights.dto.request.GenerateHighlightRequest;
import com.cricauction.modules.highlights.dto.request.ShareHighlightRequest;
import com.cricauction.modules.highlights.dto.response.GenerateHighlightJobResponse;
import com.cricauction.modules.highlights.dto.response.ShareHighlightResponse;
import com.cricauction.modules.highlights.entity.HighlightGenerationJob;
import com.cricauction.modules.highlights.entity.MatchAiHighlight;
import com.cricauction.modules.highlights.entity.PlayerMatchShareCard;
import com.cricauction.modules.highlights.repository.HighlightGenerationJobRepository;
import com.cricauction.modules.highlights.repository.MatchAiHighlightRepository;
import com.cricauction.modules.highlights.repository.PlayerMatchShareCardRepository;
import com.cricauction.modules.match.entity.Match;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class HighlightsPersistenceService {

    private final MatchAiHighlightRepository highlightRepository;
    private final HighlightGenerationJobRepository jobRepository;
    private final PlayerMatchShareCardRepository shareCardRepository;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public void acquireHighlightsAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 21000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public GenerateHighlightJobResponse generateMatchHighlight(User organizer, Match match, GenerateHighlightRequest request) {
        acquireHighlightsAdvisoryLock(match.getId());

        String jobId = "hl_job_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        List<String> types = request != null && request.getTypes() != null && !request.getTypes().isEmpty()
                ? request.getTypes()
                : List.of("TOP_PERFORMANCES", "SIX_SIXES", "MATCH_WINNER");

        String typesJson;
        try {
            typesJson = objectMapper.writeValueAsString(types);
        } catch (Exception e) {
            typesJson = "[\"TOP_PERFORMANCES\"]";
        }

        HighlightGenerationJob job = HighlightGenerationJob.builder()
                .jobId(jobId)
                .match(match)
                .requestedByUser(organizer)
                .types(typesJson)
                .status("PROCESSING")
                .build();
        jobRepository.save(job);

        // Pre-create highlight moments for the match
        List<MatchAiHighlight> highlights = new ArrayList<>();
        for (String type : types) {
            String hlId = "hl_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
            String title = formatHighlightTitle(type, match);
            highlights.add(MatchAiHighlight.builder()
                    .publicId(hlId)
                    .match(match)
                    .tournament(match.getTournament())
                    .playerUser(organizer)
                    .type(type)
                    .title(title)
                    .thumbnailUrl("https://cdn.cricauction.app/highlights/" + hlId + "_thumb.jpg")
                    .shareCardUrl("https://cdn.cricauction.app/highlights/" + hlId + "_card.png")
                    .shareLink("https://cricauction.app/highlights/" + hlId)
                    .videoClipUrl("https://cdn.cricauction.app/highlights/" + hlId + "_clip.mp4")
                    .status("COMPLETED")
                    .build());
        }
        highlightRepository.saveAll(highlights);

        return GenerateHighlightJobResponse.builder()
                .jobId(jobId)
                .matchId(match.getPublicId())
                .status("PROCESSING")
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ShareHighlightResponse shareHighlight(User user, MatchAiHighlight highlight, ShareHighlightRequest request) {
        String platform = request != null && request.getPlatform() != null ? request.getPlatform().toLowerCase() : "whatsapp";
        String shareUrl = highlight.getShareLink() != null ? highlight.getShareLink() : "https://cricauction.app/highlights/" + highlight.getPublicId();
        String shareText = "🏏 " + highlight.getTitle() + " in CricAuction! Watch the highlights here 👇 " + shareUrl;

        return ShareHighlightResponse.builder()
                .shareUrl(shareUrl)
                .shareText(shareText)
                .shareCardUrl(highlight.getShareCardUrl())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PlayerMatchShareCard createOrUpdatePlayerShareCard(User user, Match match, int runs, int balls, int wickets) {
        acquireHighlightsAdvisoryLock(user.getId() * 1000000L + (match.getId() % 1000000L));

        return shareCardRepository.findByUserIdAndMatchIdentifier(user.getId(), match.getPublicId(), match.getId())
                .map(existing -> {
                    existing.setRuns(runs);
                    existing.setBalls(balls);
                    existing.setWickets(wickets);
                    existing.setExpiresAt(Instant.now().plusSeconds(86400 * 7));
                    return shareCardRepository.save(existing);
                })
                .orElseGet(() -> {
                    String cardId = "sc_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
                    PlayerMatchShareCard card = PlayerMatchShareCard.builder()
                            .publicId(cardId)
                            .user(user)
                            .match(match)
                            .shareCardUrl("https://cdn.cricauction.app/share-cards/usr_" + user.getId() + "_" + match.getPublicId() + ".png")
                            .deepLink("https://cricauction.app/match/" + match.getPublicId() + "/performance/usr_" + user.getId())
                            .runs(runs)
                            .balls(balls)
                            .wickets(wickets)
                            .overs(new BigDecimal("4.0"))
                            .expiresAt(Instant.now().plusSeconds(86400 * 7))
                            .build();
                    return shareCardRepository.save(card);
                });
    }

    private String formatHighlightTitle(String type, Match match) {
        return switch (type.toUpperCase()) {
            case "SIX_SIXES" -> "Spectacular Maximums Highlight — Match " + match.getPublicId();
            case "HAT_TRICKS" -> "Wicket-Taking Stunners — Match " + match.getPublicId();
            case "MATCH_WINNER" -> "Match-Winning Moment — Final Over Thriller";
            default -> "Top Performer — Outstanding Knock & Spell";
        };
    }
}
