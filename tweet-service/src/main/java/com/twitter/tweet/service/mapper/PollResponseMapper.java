package com.twitter.tweet.service.mapper;

import com.twitter.tweet.service.dto.response.PollResponse;
import com.twitter.tweet.service.model.Poll;

public class PollResponseMapper {

    public static PollResponse mapToResponse(Poll poll) {
        return PollResponse.builder()
                .pollId(poll.getId())
                .expiresAt(poll.getExpiresAt())
                .tweetId(poll.getTweet().getTweetId())
                .build();
    }
}
