package com.twitter.social.service.feignDto;

import lombok.Data;

@Data
public class PollOptionResponse {
    private Long pollId;
    private Long optionId;
}
