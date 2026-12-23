package com.cricauction.modules.streaming.entity;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "match_live_streams", indexes = {
        @Index(name = "idx_match_live_streams_match", columnList = "match_id"),
        @Index(name = "idx_match_live_streams_status", columnList = "status"),
        @Index(name = "idx_match_live_streams_city", columnList = "city"),
        @Index(name = "idx_match_live_streams_started", columnList = "started_at DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchLiveStream {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 50)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiator_id", nullable = false)
    private User initiator;

    @Column(name = "stream_type", nullable = false, length = 50)
    private String streamType;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "stream_key", nullable = false, length = 100)
    private String streamKey;

    @Column(name = "rtmp_url", nullable = false, length = 500)
    private String rtmpUrl;

    @Column(name = "hls_url", nullable = false, length = 500)
    private String hlsUrl;

    @Column(name = "viewer_url", nullable = false, length = 500)
    private String viewerUrl;

    @Column(name = "vod_url", length = 500)
    private String vodUrl;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Column(length = 100)
    private String city;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "viewer_count", nullable = false)
    private Integer viewerCount;

    @Column(name = "peak_viewers", nullable = false)
    private Integer peakViewers;

    @Column(name = "total_viewers", nullable = false)
    private Integer totalViewers;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
