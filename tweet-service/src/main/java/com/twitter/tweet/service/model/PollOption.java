package com.twitter.tweet.service.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "poll_options")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class PollOption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "poll_id")
    private Poll poll;

    @Column(name = "value")
    private String value;

    @Builder.Default
    @Column(name = "vote_count")
    private Long voteCount = 0L;

    public void incrementVoteCount() {
        this.voteCount++;
    }
}
