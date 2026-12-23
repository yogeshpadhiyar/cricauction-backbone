package com.cricauction.modules.whitelabel.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournament.repository.TournamentRepository;
import com.cricauction.modules.whitelabel.dto.response.*;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WhiteLabelQueryService {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;

    private final BoundedLruCache<String, Object> whiteLabelCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        whiteLabelCache.clear();
    }

    public Tournament findTournament(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_IDENTIFIER", "Tournament identifier cannot be empty.");
        }
        String trimmed = identifier.trim();
        return tournamentRepository.findByPublicId(trimmed)
                .or(() -> {
                    if (trimmed.matches("^\\d+$")) {
                        return tournamentRepository.findById(Long.parseLong(trimmed));
                    }
                    return Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException("TOURNAMENT_NOT_FOUND", "Tournament not found: " + identifier));
    }

    public Match findMatch(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_IDENTIFIER", "Match identifier cannot be empty.");
        }
        String trimmed = identifier.trim();
        return matchRepository.findByPublicIdWithTeams(trimmed)
                .or(() -> {
                    if (trimmed.matches("^\\d+$")) {
                        return matchRepository.findByIdWithTeams(Long.parseLong(trimmed));
                    }
                    return Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException("MATCH_NOT_FOUND", "Match not found: " + identifier));
    }

    public void validateOrganizer(Tournament tourn, UserPrincipal currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("UNAUTHORIZED", "Authentication required.");
        }
        if (tourn.getOrganizerId() != null && tourn.getOrganizerId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.isOrganizer()) {
            return;
        }
        throw new ForbiddenException("INSUFFICIENT_PERMISSIONS", "Only the tournament organizer can perform this operation.");
    }

    public BroadcastOverlayConfigResponse getOverlayConfig(String matchId) {
        Match match = findMatch(matchId);
        String pid = match.getPublicId();

        Map<String, String> urls = Map.of(
                "lowerThirdScorecard", "https://stream.cricauction.app/overlay/" + pid + "/lower-third",
                "topTicker", "https://stream.cricauction.app/overlay/" + pid + "/ticker",
                "wagonWheelGraphic", "https://stream.cricauction.app/overlay/" + pid + "/wagon-wheel",
                "boundariesCelebration", "https://stream.cricauction.app/overlay/" + pid + "/celebration"
        );

        return BroadcastOverlayConfigResponse.builder()
                .browserSourceUrls(urls)
                .refreshIntervalMs(500)
                .build();
    }

    public EmbedWidgetResponse getEmbedWidget(String tournamentId, String theme, String width) {
        Tournament tourn = findTournament(tournamentId);
        String t = (theme != null && !theme.isBlank()) ? theme : "dark";
        String w = (width != null && !width.isBlank()) ? width : "100%";

        String iframe = String.format("<iframe src='https://cricauction.app/embed/tournament/%s?theme=%s' width='%s' height='600' frameborder='0'></iframe>",
                tourn.getPublicId(), t, w);
        String script = String.format("<script src='https://cdn.cricauction.app/widget.js' data-tournament='%s'></script>",
                tourn.getPublicId());

        return EmbedWidgetResponse.builder()
                .iframeHtml(iframe)
                .scriptTag(script)
                .build();
    }

    public MatchPdfExportResponse exportMatchPdf(String matchId) {
        Match match = findMatch(matchId);
        String url = "https://cdn.cricauction.app/reports/" + match.getPublicId() + "_official_scorecard.pdf";
        return MatchPdfExportResponse.builder()
                .pdfDownloadUrl(url)
                .generatedAt(Instant.now())
                .build();
    }

    public TournamentBookletPdfResponse exportTournamentBookletPdf(String tournamentId) {
        Tournament tourn = findTournament(tournamentId);
        String url = "https://cdn.cricauction.app/reports/" + tourn.getPublicId() + "_yearbook.pdf";
        return TournamentBookletPdfResponse.builder()
                .bookletPdfUrl(url)
                .build();
    }
}
