package com.civicvote.result.controller;

import com.civicvote.result.dto.AuditResponse;
import com.civicvote.result.service.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/results")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    // Admin-only (enforced in SecurityConfig)
    @GetMapping("/{electionId}/audit")
    public ResponseEntity<AuditResponse> audit(@PathVariable Long electionId) {
        return ResponseEntity.ok(auditService.audit(electionId));
    }
}