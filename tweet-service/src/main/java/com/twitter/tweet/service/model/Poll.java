package com.twitter.tweet.service.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "polls")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Poll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question", columnDefinition = "TEXT")
    private String question;

    private LocalDateTime expiresAt;

    @OneToOne
    @JoinColumn(name = "tweet_id")
    private Tweet tweet;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @Builder.Default
    @Column(name = "vote_count")
    private Long voteCount = 0L;

    @Builder.Default
    @OneToOne
    @JoinColumn(name = "winner")
    private PollOption winner = null;

    public void incrementVoteCount() {
        this.voteCount++;
    }
}
