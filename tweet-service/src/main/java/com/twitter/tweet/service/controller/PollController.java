package com.twitter.tweet.service.controller;

import com.twitter.tweet.service.dto.request.PollOptionRequest;
import com.twitter.tweet.service.dto.response.PollResponse;
import com.twitter.tweet.service.mapper.PollResponseMapper;
import com.twitter.tweet.service.model.Poll;
import com.twitter.tweet.service.model.PollOption;
import com.twitter.tweet.service.service.PollService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/polls")
public class PollController {
    @Autowired private PollService pollService;

    @GetMapping("/{pollId}")
    public ResponseEntity<PollResponse> getPoll(@PathVariable("pollId") Long pollId) {
        Poll poll = pollService.getPoll(pollId);
        return ResponseEntity.ok(PollResponseMapper.mapToResponse(poll));
    }

    @GetMapping("/{pollId}/options/{optionId}")
    public ResponseEntity<PollOption> getPollOptionByIdAndPollId(@RequestBody PollOptionRequest pollOptionRequest) {
        PollOption option = pollService.getPollOptionByIdAndPollId(pollOptionRequest);

        return ResponseEntity.ok(option);
    }

    @PatchMapping
    public String incrementVoteCount(@RequestParam("pollId") Long pollId, @RequestParam("optionId") Long optionId) {
        pollService.incrementVoteCount(pollId, optionId);

        return "Vote added successfully";
    }
}
