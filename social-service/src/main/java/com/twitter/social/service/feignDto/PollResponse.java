package com.twitter.social.service.feignDto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PollResponse {
    private Long pollId;
    private Long tweetId;
    private LocalDateTime expiresAt;
}
