package com.twitter.tweet.service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PollResponse {
    private Long pollId;
    private Long tweetId;
    private LocalDateTime expiresAt;
}
