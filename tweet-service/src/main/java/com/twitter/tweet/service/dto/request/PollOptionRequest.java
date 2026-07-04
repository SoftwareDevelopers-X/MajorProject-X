package com.twitter.tweet.service.dto.request;

import lombok.Data;

@Data
public class PollOptionRequest {
    private Long pollId;
    private Long optionId;
}
