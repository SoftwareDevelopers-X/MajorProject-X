package com.twitter.tweet.service.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class PollRequest {
    private String question;
    private int expiresAfterHours;
    private List<String> options;
}
