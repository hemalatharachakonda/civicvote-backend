package com.civicvote.result;

import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test: starts the real Result Service (security, JPA, hash chain)
 * on an in-memory H2 database, with Eureka turned off.
 * The two literals in the annotation must match the constants below.
 */
@SpringBootTest(properties = {
        "jwt.secret=integration-test-secret-key-that-is-long-enough-123456",
        "internal.api-key=integration-test-internal-key",
        "spring.datasource.url=jdbc:h2:mem:resulttest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
class ResultIntegrationTest {

    private static final String JWT_SECRET = "integration-test-secret-key-that-is-long-enough-123456";
    private static final String INTERNAL_KEY = "integration-test-internal-key";
    private static final long ELECTION_ID = 77L;

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private CastVoteRepository castVoteRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        castVoteRepository.deleteAll();
    }

    private String token(String email, String role) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes());
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(key)
                .compact();
    }

    private void recordBallot(long candidateId) throws Exception {
        mockMvc.perform(post("/results/record")
                        .header("Authorization", "Bearer " + token("voter@civicvote.com", "VOTER"))
                        .header("X-Internal-Key", INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"electionId\":" + ELECTION_ID + ",\"candidateId\":" + candidateId + "}"))
                .andExpect(status().isOk());
    }

    private String audit(String bearer) throws Exception {
        return mockMvc.perform(get("/results/" + ELECTION_ID + "/audit")
                        .header("Authorization", "Bearer " + bearer))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void ballotWithoutInternalKeyIsRejected() throws Exception {
        mockMvc.perform(post("/results/record")
                        .header("Authorization", "Bearer " + token("voter@civicvote.com", "VOTER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"electionId\":" + ELECTION_ID + ",\"candidateId\":20}"))
                .andExpect(status().isForbidden());

        assertEquals(0, castVoteRepository.count());
    }

    @Test
    void ballotWithInternalKeyIsStoredAsFirstLinkOfTheChain() throws Exception {
        recordBallot(20L);

        List<CastVote> chain =
                castVoteRepository.findByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberAsc(ELECTION_ID);
        assertEquals(1, chain.size());
        assertEquals(1L, chain.get(0).getSequenceNumber());
        assertEquals("GENESIS", chain.get(0).getPreviousHash());
    }

    @Test
    void auditPassesForIntactChainThenDetectsTampering() throws Exception {
        recordBallot(20L);
        recordBallot(21L);
        recordBallot(20L);

        String before = audit(token("admin@civicvote.com", "ADMIN"));
        assertTrue(before.contains("\"valid\":true"), before);
        assertTrue(before.contains("\"chainedBallots\":3"), before);

        // Tamper: change the candidate of ballot 2 directly in the database
        List<CastVote> chain =
                castVoteRepository.findByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberAsc(ELECTION_ID);
        CastVote second = chain.get(1);
        second.setCandidateId(99L);
        castVoteRepository.save(second);

        String after = audit(token("admin@civicvote.com", "ADMIN"));
        assertTrue(after.contains("\"valid\":false"), after);
        assertTrue(after.contains("\"firstBrokenSequence\":2"), after);
    }

    @Test
    void auditIsForbiddenForVoters() throws Exception {
        mockMvc.perform(get("/results/" + ELECTION_ID + "/audit")
                        .header("Authorization", "Bearer " + token("voter@civicvote.com", "VOTER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditIsRejectedWithoutLogin() throws Exception {
        mockMvc.perform(get("/results/" + ELECTION_ID + "/audit"))
                .andExpect(status().is4xxClientError());
    }
}