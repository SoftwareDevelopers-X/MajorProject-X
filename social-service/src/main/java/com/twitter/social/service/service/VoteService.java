package com.twitter.social.service.service;

import com.twitter.social.service.Model.Vote;

public interface VoteService {
    Vote votePoll(Long userId, Long pollId, Long optionId);
}
