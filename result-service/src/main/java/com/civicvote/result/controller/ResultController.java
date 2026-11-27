package com.civicvote.result.controller;

import com.civicvote.result.dto.ElectionResultResponse;
import com.civicvote.result.dto.RecordVoteRequest;
import com.civicvote.result.service.ResultService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultService resultService;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    // Callable only by Voting Service: it must send the shared internal key.
    // A voter calling this directly through the gateway gets 403.
    @PostMapping("/record")
    public ResponseEntity<Void> recordVote(
            @RequestHeader(value = "X-Internal-Key", required = false) String providedKey,
            @RequestBody RecordVoteRequest request) {

        boolean allowed = providedKey != null && MessageDigest.isEqual(
                providedKey.getBytes(StandardCharsets.UTF_8),
                internalApiKey.getBytes(StandardCharsets.UTF_8));

        if (!allowed) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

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
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "election-" + electionId + "-results.csv");

        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}