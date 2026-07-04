package com.twitter.tweet.service.service.Impl;

import com.twitter.tweet.service.exceptions.customExceptions.TweetNotFoundException;
import com.twitter.tweet.service.model.Poll;
import com.twitter.tweet.service.model.PollOption;
import com.twitter.tweet.service.repository.PollOptionRepository;
import com.twitter.tweet.service.repository.PollRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Service
@Slf4j
public class ScheduledServiceImpl {
    @Autowired private TaskScheduler taskScheduler;
    @Autowired private PollRepository pollRepository;
    @Autowired private PollOptionRepository pollOptionRepository;

    public PollOption findPollWinner(Long pollId) {
        Poll poll = pollRepository.findById(pollId).orElseThrow(() -> new TweetNotFoundException("Invalid poll."));

        if(poll.getVoteCount() == 0) {
            log.info("No one voted on poll, id = {}", pollId);
            return null;
        }

        List<PollOption> pollOptionList = pollOptionRepository.findByPoll_Id(pollId);

        PollOption winnerOption = null;
        double winnerOptionScore = 0.0;

        for(PollOption pollOption : pollOptionList) {
            double optionScore = (100.0 * pollOption.getVoteCount()) / poll.getVoteCount();

            if(optionScore > winnerOptionScore) {
                winnerOptionScore = optionScore;
                winnerOption = pollOption;
            }
        }

        poll.setWinner(winnerOption);

        log.info("Winner calculated for poll, id = {}, option = {}", pollId, winnerOption.getValue());

        return winnerOption;
    }

    public void scheduleMethod(LocalDateTime executionTime, Long pollId) {
        taskScheduler.schedule(() -> findPollWinner(pollId), Date.from(executionTime.atZone(ZoneId.systemDefault()).toInstant()));
    }
}
