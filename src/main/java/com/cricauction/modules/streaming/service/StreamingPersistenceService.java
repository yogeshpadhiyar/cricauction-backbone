package com.cricauction.modules.streaming.service;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.streaming.dto.request.StartStreamRequest;
import com.cricauction.modules.streaming.dto.response.EndStreamResponse;
import com.cricauction.modules.streaming.dto.response.StartStreamResponse;
import com.cricauction.modules.streaming.entity.MatchLiveStream;
import com.cricauction.modules.streaming.repository.MatchLiveStreamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StreamingPersistenceService {

    private final MatchLiveStreamRepository streamRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireStreamingAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 20000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StartStreamResponse startStream(User initiator, Match match, StartStreamRequest request) {
        acquireStreamingAdvisoryLock(match.getId());

        // End any existing live stream for this match
        streamRepository.findLatestByMatchIdAndStatus(match.getId(), "LIVE").ifPresent(existing -> {
            existing.setStatus("ENDED");
            existing.setEndedAt(Instant.now());
            existing.setVodUrl("https://stream.cricauction.app/vod/" + existing.getPublicId() + "/index.m3u8");
            streamRepository.save(existing);
        });

        String streamPublicId = "str_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        String streamKey = "sk_" + UUID.randomUUID().toString().replace("-", "");
        String rtmpUrl = "rtmps://stream.cricauction.app/live/" + streamKey;
        String hlsUrl = "https://stream.cricauction.app/hls/" + streamPublicId + "/index.m3u8";
        String viewerUrl = "https://cricauction.app/watch/" + streamPublicId;

        MatchLiveStream stream = MatchLiveStream.builder()
                .publicId(streamPublicId)
                .match(match)
                .initiator(initiator)
                .streamType(request.getStreamType() != null ? request.getStreamType().trim().toUpperCase() : "IN_APP")
                .title(request.getTitle().trim())
                .streamKey(streamKey)
                .rtmpUrl(rtmpUrl)
                .hlsUrl(hlsUrl)
                .viewerUrl(viewerUrl)
                .thumbnailUrl("https://cdn.cricauction.app/stream-thumbs/" + streamPublicId + ".jpg")
                .city("Surat")
                .status("LIVE")
                .viewerCount(1)
                .peakViewers(1)
                .totalViewers(1)
                .startedAt(Instant.now())
                .build();

        MatchLiveStream saved = streamRepository.save(stream);

        return StartStreamResponse.builder()
                .streamId(saved.getPublicId())
                .matchId(match.getPublicId())
                .streamKey(saved.getStreamKey())
                .rtmpUrl(saved.getRtmpUrl())
                .hlsUrl(saved.getHlsUrl())
                .viewerUrl(saved.getViewerUrl())
                .status(saved.getStatus())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EndStreamResponse endStream(User user, Match match) {
        acquireStreamingAdvisoryLock(match.getId());

        MatchLiveStream stream = streamRepository.findLatestByMatchIdAndStatus(match.getId(), "LIVE")
                .or(() -> streamRepository.findLatestStreamByMatchIdentifier(match.getPublicId()))
                .orElseGet(() -> {
                    StartStreamRequest dummy = StartStreamRequest.builder().streamType("IN_APP").title("Auto Stream").build();
                    StartStreamResponse created = startStream(user, match, dummy);
                    return streamRepository.findByPublicId(created.getStreamId()).orElseThrow();
                });

        Instant now = Instant.now();
        if (!"ENDED".equalsIgnoreCase(stream.getStatus())) {
            stream.setStatus("ENDED");
            stream.setEndedAt(now);
            stream.setVodUrl("https://stream.cricauction.app/vod/" + stream.getPublicId() + "/index.m3u8");
            streamRepository.save(stream);
        }

        Instant ended = stream.getEndedAt() != null ? stream.getEndedAt() : now;
        long minutes = Math.max(0, Duration.between(stream.getStartedAt(), ended).toMinutes());
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        String durationStr = hours > 0 ? (hours + "h " + remainingMinutes + "m") : (remainingMinutes + "m");

        return EndStreamResponse.builder()
                .streamId(stream.getPublicId())
                .status("ENDED")
                .totalViewers(stream.getTotalViewers())
                .peakViewers(stream.getPeakViewers())
                .duration(durationStr)
                .build();
    }
}
