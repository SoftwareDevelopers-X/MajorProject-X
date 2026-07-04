package com.twitter.tweet.service.service;

import com.twitter.tweet.service.dto.request.PollOptionRequest;
import com.twitter.tweet.service.dto.request.PollRequest;
import com.twitter.tweet.service.model.Poll;
import com.twitter.tweet.service.model.PollOption;

public interface PollService {

    Poll getPoll(Long pollId);

    Poll createPoll(PollRequest pollRequest);

//    PollOption findWinner(Long pollId);

    PollOption getPollOptionByIdAndPollId(PollOptionRequest pollOptionRequest);

    void incrementVoteCount(Long pollId, Long optionId);
}
