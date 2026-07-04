package com.twitter.tweet.service.service.Impl;

import com.twitter.tweet.service.dto.request.PollOptionRequest;
import com.twitter.tweet.service.dto.request.PollRequest;
import com.twitter.tweet.service.exceptions.customExceptions.TweetNotFoundException;
import com.twitter.tweet.service.model.Poll;
import com.twitter.tweet.service.model.PollOption;
import com.twitter.tweet.service.repository.PollOptionRepository;
import com.twitter.tweet.service.repository.PollRepository;
import com.twitter.tweet.service.service.PollService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class PollServiceImpl implements PollService {
    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    @Autowired private ScheduledServiceImpl scheduledService;

    @Override
    public Poll getPoll(Long pollId) {
        return pollRepository.findById(pollId).orElseThrow(() -> new RuntimeException("Invalid poll."));
    }

    @Override
    public Poll createPoll(PollRequest pollRequest) {
        log.info("Creating poll for the tweet...");

        if(pollRequest.getOptions().size() < 2 || pollRequest.getOptions().size() > 4) {
            throw new RuntimeException("Invalid request");
        }

        Poll poll = Poll.builder()
                .expiresAt(LocalDateTime.now().plusHours(pollRequest.getExpiresAfterHours()))
                .question(pollRequest.getQuestion())
                .build();

        poll = pollRepository.save(poll);

        log.info("poll created, id = {}", poll.getId());

        List<PollOption> pollOptions = new ArrayList<>();

        for(String option : pollRequest.getOptions()) {
            PollOption pollOption = PollOption.builder()
                    .poll(poll)
                    .value(option)
                    .build();

            pollOptions.add(pollOption);
        }

        pollOptionRepository.saveAll(pollOptions);

        log.info("poll with id {} options are added", poll.getId());

        scheduledService.scheduleMethod(poll.getExpiresAt(), poll.getId());

        return poll;
    }

//    @Override
//    public PollOption findWinner(Long pollId) {
//        Poll poll = pollRepository.findById(pollId).orElseThrow(() -> new TweetNotFoundException("Invalid poll."));
//
//        List<PollOption> pollOptionList = pollOptionRepository.findByPoll_Id(pollId);
//
//        PollOption winnerOption = null;
//        double winnerOptionScore = 0.0;
//
//        for(PollOption pollOption : pollOptionList) {
//            double optionScore = (100.0 * pollOption.getVoteCount()) / poll.getVoteCount();
//
//            if(optionScore > winnerOptionScore) {
//                winnerOptionScore = optionScore;
//                winnerOption = pollOption;
//            }
//        }
//
//        return winnerOption;
//    }

    @Override
    public PollOption getPollOptionByIdAndPollId(PollOptionRequest pollOptionRequest) {
        return pollOptionRepository.findByIdAndPoll_Id(pollOptionRequest.getOptionId(), pollOptionRequest.getPollId())
                .orElseThrow(() -> new RuntimeException("Invalid option."));
    }

    @Override
    @Transactional
    public void incrementVoteCount(Long pollId, Long optionId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new RuntimeException("Invalid request"));

        PollOption pollOption = pollOptionRepository.findByIdAndPoll_Id(optionId, pollId)
                .orElseThrow(() -> new RuntimeException("invalid request"));

        poll.incrementVoteCount();
        pollOption.incrementVoteCount();
    }

}
