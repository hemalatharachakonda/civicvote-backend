package com.civicvote.result.controller;

import com.civicvote.result.dto.ElectionResultResponse;
import com.civicvote.result.dto.RecordVoteRequest;
import com.civicvote.result.service.ResultService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    // Called only by Voting Service, forwarding the voter's own token
    @PostMapping("/record")
    public ResponseEntity<Void> recordVote(@RequestBody RecordVoteRequest request) {
        resultService.recordVote(request);
        return ResponseEntity.ok().build();
    }

    // Public - transparent results
    @GetMapping("/{electionId}")
    public ResponseEntity<ElectionResultResponse> getResults(@PathVariable Long electionId) {
        return ResponseEntity.ok(resultService.getResults(electionId));
    }

    // Admin-only - CSV export
    @GetMapping("/{electionId}/export")
    public ResponseEntity<byte[]> exportResults(@PathVariable Long electionId) {
        String csv = resultService.exportResultsCsv(electionId);
        byte[] bytes = csv.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "election-" + electionId + "-results.csv");

        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}