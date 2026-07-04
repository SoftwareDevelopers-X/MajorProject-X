package com.twitter.social.service.controller;

import com.twitter.social.service.Model.Vote;
import com.twitter.social.service.dto.VoteRequest;
import com.twitter.social.service.service.VoteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vote")
public class VoteController {
    @Autowired
    private VoteService voteService;

    @PostMapping
    public ResponseEntity<Vote> addVote(@RequestHeader("X-User-Id") Long userId,
                                        @RequestBody VoteRequest voteRequest) {
        Vote vote = voteService.votePoll(userId, voteRequest.getPollId(), voteRequest.getOptionId());
        return ResponseEntity.ok(vote);
    }
}
