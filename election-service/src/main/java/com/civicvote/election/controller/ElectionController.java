package com.civicvote.election.controller;

import com.civicvote.election.dto.CreateElectionRequest;
import com.civicvote.election.dto.ElectionResponse;
import com.civicvote.election.service.ElectionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/elections")
public class ElectionController {

    private final ElectionService electionService;

    public ElectionController(ElectionService electionService) {
        this.electionService = electionService;
    }

    @PostMapping
    public ResponseEntity<ElectionResponse> createElection(
            @RequestBody CreateElectionRequest request,
            Authentication authentication) {
        String adminEmail = authentication.getName();
        return ResponseEntity.ok(electionService.createElection(request, adminEmail));
    }

    @GetMapping
    public ResponseEntity<List<ElectionResponse>> getAllElections() {
        return ResponseEntity.ok(electionService.getAllElections());
    }

    @GetMapping("/eligible")
    public ResponseEntity<List<ElectionResponse>> getEligibleElections(
            @RequestParam(required = false) String status,
            HttpServletRequest httpRequest) {
        String bearerToken = httpRequest.getHeader("Authorization");
        return ResponseEntity.ok(electionService.getEligibleElections(bearerToken, status));
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<com.civicvote.election.dto.DashboardStats> getDashboardStats(
            HttpServletRequest httpRequest) {
        String bearerToken = httpRequest.getHeader("Authorization");
        return ResponseEntity.ok(electionService.getDashboardStats(bearerToken));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ElectionResponse> getElection(@PathVariable Long id) {
        return ResponseEntity.ok(electionService.getElectionById(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ElectionResponse> updateStatus(
            @PathVariable Long id, @RequestParam String status) {
        return ResponseEntity.ok(electionService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteElection(@PathVariable Long id) {
        electionService.deleteElection(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{electionId}/candidates/{candidateId}/photo")
    public ResponseEntity<com.civicvote.election.dto.CandidateResponse> uploadCandidatePhoto(
            @PathVariable Long electionId,
            @PathVariable Long candidateId,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        return ResponseEntity.ok(electionService.uploadCandidatePhoto(electionId, candidateId, file));
    }

    @GetMapping("/photos/{filename}")
    public ResponseEntity<byte[]> getPhoto(@PathVariable String filename) {
        byte[] bytes = electionService.getPhotoBytes(filename);
        String contentType = electionService.getPhotoContentType(filename);
        return ResponseEntity.ok()
                .header("Content-Type", contentType)
                .body(bytes);
    }
}
