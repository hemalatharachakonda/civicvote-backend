package com.civicvote.voting.controller;

import com.civicvote.voting.dto.CastVoteRequest;
import com.civicvote.voting.dto.VoteConfirmation;
import com.civicvote.voting.service.VotingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/votes")
public class VotingController {

    private final VotingService votingService;

    public VotingController(VotingService votingService) {
        this.votingService = votingService;
    }

    @PostMapping
    public ResponseEntity<VoteConfirmation> castVote(
            @RequestBody CastVoteRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        String voterEmail = authentication.getName();
        String bearerToken = httpRequest.getHeader("Authorization");

        return ResponseEntity.ok(votingService.castVote(request, voterEmail, bearerToken));
    }
}
