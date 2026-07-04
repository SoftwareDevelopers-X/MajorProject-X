package com.twitter.social.service.service.impl;

import com.twitter.social.service.client.TweetServiceClient;
import com.twitter.social.service.feignDto.PollOptionResponse;
import com.twitter.social.service.feignDto.PollResponse;
import com.twitter.social.service.repository.VoteRepository;
import com.twitter.social.service.service.VoteService;
import com.twitter.social.service.Model.Vote;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class VoteServiceImpl implements VoteService {
    private final VoteRepository voteRepository;
    private final TweetServiceClient tweetServiceClient;

    @Override
    @Transactional
    public Vote votePoll(Long userId, Long pollId, Long optionId) {
        PollResponse pollResponse = tweetServiceClient.getPoll(pollId);

        if(pollResponse.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Poll expired. Bad Request");
        }

        PollOptionResponse pollOptionResponse = tweetServiceClient.getPollOptionByIdAndPollId(optionId, pollId);

        Optional<Vote> optionalVote = voteRepository.findByUserIdAndPollId(userId, pollId);

        if(optionalVote.isPresent()) {
            throw new RuntimeException("Already voted");
        }

        Vote vote = Vote.builder()
                .userId(userId)
                .pollId(pollId)
                .optionId(optionId)
                .build();

        voteRepository.save(vote);

        tweetServiceClient.incrementVoteCount(pollId, optionId);

        return vote;
    }
}
