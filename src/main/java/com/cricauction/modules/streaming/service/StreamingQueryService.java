package com.cricauction.modules.streaming.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.match.repository.MatchRepository;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.modules.streaming.dto.response.StreamDetailResponse;
import com.cricauction.modules.streaming.dto.response.StreamItemResponse;
import com.cricauction.modules.streaming.dto.response.StreamVodResponse;
import com.cricauction.modules.streaming.entity.MatchLiveStream;
import com.cricauction.modules.streaming.repository.MatchLiveStreamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StreamingQueryService {

    private final MatchLiveStreamRepository streamRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;

    private final BoundedLruCache<String, Object> streamCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        streamCache.clear();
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

    public MatchLiveStream findStream(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_STREAM_ID", "Stream identifier cannot be empty.");
        }
        return streamRepository.findByPublicId(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("STREAM_NOT_FOUND", "Stream not found: " + identifier));
    }

    public StreamDetailResponse getLiveStreamDetails(String matchId) {
        String cacheKey = "stream_detail:" + matchId;
        Object cached = streamCache.get(cacheKey);
        if (cached instanceof StreamDetailResponse detailRes) {
            return detailRes;
        }

        MatchLiveStream stream = streamRepository.findLiveStreamByMatchIdentifier(matchId.trim())
                .or(() -> streamRepository.findLatestStreamByMatchIdentifier(matchId.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("STREAM_NOT_FOUND", "No stream found for match: " + matchId));

        StreamDetailResponse response = StreamDetailResponse.builder()
                .streamId(stream.getPublicId())
                .status(stream.getStatus())
                .title(stream.getTitle())
                .hlsUrl(stream.getHlsUrl())
                .viewerCount(stream.getViewerCount())
                .startedAt(stream.getStartedAt())
                .build();

        streamCache.put(cacheKey, response);
        return response;
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<StreamItemResponse> searchStreams(String status, String city, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 10 : limit;

        String cacheKey = "streams_list:" + status + ":" + city + ":" + page + ":" + limit;
        Object cached = streamCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<StreamItemResponse>) cached;
        }

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "started_at"));
        Page<MatchLiveStream> streamsPage = streamRepository.searchStreams(
                (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null,
                (city != null && !city.isBlank()) ? city.trim() : null,
                pageRequest
        );

        List<StreamItemResponse> items = streamsPage.getContent().stream().map(s ->
                StreamItemResponse.builder()
                        .streamId(s.getPublicId())
                        .title(s.getTitle())
                        .status(s.getStatus())
                        .viewerCount(s.getViewerCount())
                        .thumbnailUrl(s.getThumbnailUrl())
                        .matchId(s.getMatch().getPublicId())
                        .startedAt(s.getStartedAt())
                        .build()
        ).collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(streamsPage.getTotalElements())
                .totalPages(streamsPage.getTotalPages())
                .hasNext(streamsPage.hasNext())
                .build();

        PagedDataResponse<StreamItemResponse> result = PagedDataResponse.<StreamItemResponse>builder()
                .items(items)
                .pagination(pagination)
                .build();

        streamCache.put(cacheKey, result);
        return result;
    }

    public StreamVodResponse getStreamVod(String streamId) {
        MatchLiveStream stream = findStream(streamId);
        String durationStr = calculateDuration(stream.getStartedAt(), stream.getEndedAt() != null ? stream.getEndedAt() : Instant.now());

        return StreamVodResponse.builder()
                .streamId(stream.getPublicId())
                .vodUrl(stream.getVodUrl() != null ? stream.getVodUrl() : stream.getHlsUrl())
                .duration(durationStr)
                .endedAt(stream.getEndedAt())
                .build();
    }

    public String calculateDuration(Instant start, Instant end) {
        if (start == null || end == null) {
            return "0m";
        }
        long minutes = Math.max(0, Duration.between(start, end).toMinutes());
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours > 0) {
            return hours + "h " + remainingMinutes + "m";
        }
        return remainingMinutes + "m";
    }
}
