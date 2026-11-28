package com.civicvote.result.controller;

import com.civicvote.result.dto.RecordVoteRequest;
import com.civicvote.result.service.ResultService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ResultControllerTest {

    private ResultService resultService;
    private ResultController controller;

    @BeforeEach
    void setUp() {
        resultService = mock(ResultService.class);
        controller = new ResultController(resultService);
        ReflectionTestUtils.setField(controller, "internalApiKey", "secret-key");
    }

    private RecordVoteRequest body() {
        RecordVoteRequest r = new RecordVoteRequest();
        r.setElectionId(1L);
        r.setCandidateId(10L);
        return r;
    }

    @Test
    void rejectsRequestWithoutInternalKey() {
        ResponseEntity<Void> response = controller.recordVote(null, body());

        assertEquals(403, response.getStatusCode().value());
        verify(resultService, never()).recordVote(any());
    }

    @Test
    void rejectsRequestWithWrongInternalKey() {
        ResponseEntity<Void> response = controller.recordVote("wrong-key", body());

        assertEquals(403, response.getStatusCode().value());
        verify(resultService, never()).recordVote(any());
    }

    @Test
    void acceptsRequestWithCorrectInternalKey() {
        ResponseEntity<Void> response = controller.recordVote("secret-key", body());

        assertEquals(200, response.getStatusCode().value());
        verify(resultService).recordVote(any(RecordVoteRequest.class));
    }
}