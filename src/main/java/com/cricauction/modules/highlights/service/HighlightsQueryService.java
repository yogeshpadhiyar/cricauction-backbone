package com.cricauction.modules.highlights.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.highlights.dto.response.MatchHighlightsListResponse;
import com.cricauction.modules.highlights.dto.response.PlayerShareCardResponse;
import com.cricauction.modules.highlights.dto.response.TournamentHighlightsResponse;
import com.cricauction.modules.highlights.entity.MatchAiHighlight;
import com.cricauction.modules.highlights.entity.PlayerMatchShareCard;
import com.cricauction.modules.highlights.repository.MatchAiHighlightRepository;
import com.cricauction.modules.highlights.repository.PlayerMatchShareCardRepository;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournament.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HighlightsQueryService {

    private final MatchAiHighlightRepository highlightRepository;
    private final PlayerMatchShareCardRepository shareCardRepository;
    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final UserRepository userRepository;

    private final BoundedLruCache<String, Object> highlightsCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        highlightsCache.clear();
    }

    public User findUser(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_USER_ID", "User identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(usr_)", "");
        if (clean.matches("^\\d+$")) {
            return userRepository.findById(Long.parseLong(clean))
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
        }
        return userRepository.findByEmail(identifier.trim())
                .or(() -> userRepository.findByMobile(identifier.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
    }

    public Match findMatch(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_MATCH_ID", "Match identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(match_)", "");
        if (clean.matches("^\\d+$")) {
            return matchRepository.findByIdWithTeams(Long.parseLong(clean))
                    .or(() -> matchRepository.findByPublicIdWithTeams(identifier.trim()))
                    .orElseThrow(() -> new ResourceNotFoundException("MATCH_NOT_FOUND", "Match not found: " + identifier));
        }
        return matchRepository.findByPublicIdWithTeams(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("MATCH_NOT_FOUND", "Match not found: " + identifier));
    }

    public Tournament findTournament(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_TOURNAMENT_ID", "Tournament identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(tourn_)", "");
        if (clean.matches("^\\d+$")) {
            return tournamentRepository.findByIdWithSettings(Long.parseLong(clean))
                    .or(() -> tournamentRepository.findByPublicIdOrSlugWithSettings(identifier.trim()))
                    .orElseThrow(() -> new ResourceNotFoundException("TOURNAMENT_NOT_FOUND", "Tournament not found: " + identifier));
        }
        return tournamentRepository.findByPublicIdOrSlugWithSettings(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("TOURNAMENT_NOT_FOUND", "Tournament not found: " + identifier));
    }

    public MatchAiHighlight findHighlight(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_HIGHLIGHT_ID", "Highlight identifier cannot be empty.");
        }
        return highlightRepository.findByPublicId(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("HIGHLIGHT_NOT_FOUND", "Highlight not found: " + identifier));
    }

    public MatchHighlightsListResponse getMatchHighlights(String matchId) {
        String cacheKey = "match_highlights:" + matchId;
        Object cached = highlightsCache.get(cacheKey);
        if (cached instanceof MatchHighlightsListResponse listRes) {
            return listRes;
        }

        Match match = findMatch(matchId);
        List<MatchAiHighlight> highlights = highlightRepository.findByMatchIdentifier(match.getPublicId(), match.getId());

        List<MatchHighlightsListResponse.HighlightItemDto> items = highlights.stream().map(h ->
                MatchHighlightsListResponse.HighlightItemDto.builder()
                        .highlightId(h.getPublicId())
                        .type(h.getType())
                        .title(h.getTitle())
                        .thumbnailUrl(h.getThumbnailUrl())
                        .shareCardUrl(h.getShareCardUrl())
                        .shareLink(h.getShareLink())
                        .generatedAt(h.getCreatedAt())
                        .build()
        ).collect(Collectors.toList());

        MatchHighlightsListResponse response = MatchHighlightsListResponse.builder()
                .matchId(match.getPublicId())
                .highlights(items)
                .build();

        highlightsCache.put(cacheKey, response);
        return response;
    }

    public PlayerShareCardResponse getPlayerShareCard(String userIdentifier, String matchIdentifier) {
        User user = findUser(userIdentifier);
        Match match = findMatch(matchIdentifier);

        String cacheKey = "share_card:" + user.getId() + ":" + match.getId();
        Object cached = highlightsCache.get(cacheKey);
        if (cached instanceof PlayerShareCardResponse cardRes) {
            return cardRes;
        }

        PlayerMatchShareCard card = shareCardRepository.findByUserIdAndMatchIdentifier(user.getId(), match.getPublicId(), match.getId())
                .orElseGet(() -> PlayerMatchShareCard.builder()
                        .publicId("sc_" + System.currentTimeMillis())
                        .user(user)
                        .match(match)
                        .shareCardUrl("https://cdn.cricauction.app/share-cards/usr_" + user.getId() + "_" + match.getPublicId() + ".png")
                        .deepLink("https://cricauction.app/match/" + match.getPublicId() + "/performance/usr_" + user.getId())
                        .runs(45)
                        .balls(28)
                        .wickets(2)
                        .expiresAt(Instant.now().plusSeconds(86400 * 7))
                        .build());

        PlayerShareCardResponse response = PlayerShareCardResponse.builder()
                .shareCardUrl(card.getShareCardUrl())
                .deepLink(card.getDeepLink())
                .expiresAt(card.getExpiresAt())
                .build();

        highlightsCache.put(cacheKey, response);
        return response;
    }

    public TournamentHighlightsResponse getTournamentHighlights(String tournamentIdentifier) {
        String cacheKey = "tourn_highlights:" + tournamentIdentifier;
        Object cached = highlightsCache.get(cacheKey);
        if (cached instanceof TournamentHighlightsResponse tournRes) {
            return tournRes;
        }

        Tournament tournament = findTournament(tournamentIdentifier);
        List<MatchAiHighlight> highlights = highlightRepository.findByTournamentIdentifier(tournament.getPublicId(), tournament.getId());

        List<TournamentHighlightsResponse.TournamentHighlightItemDto> items = highlights.stream().map(h ->
                TournamentHighlightsResponse.TournamentHighlightItemDto.builder()
                        .highlightId(h.getPublicId())
                        .type(h.getType())
                        .title(h.getTitle())
                        .shareCardUrl(h.getShareCardUrl())
                        .build()
        ).collect(Collectors.toList());

        TournamentHighlightsResponse response = TournamentHighlightsResponse.builder()
                .tournamentId(tournament.getPublicId())
                .tournamentName(tournament.getName())
                .highlights(items)
                .build();

        highlightsCache.put(cacheKey, response);
        return response;
    }
}
