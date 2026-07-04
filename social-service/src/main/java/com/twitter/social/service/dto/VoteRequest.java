package com.twitter.social.service.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VoteRequest {
    private Long pollId;
    private Long optionId;
}
