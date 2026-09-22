package com.civicvote.election.service;

import com.civicvote.election.client.AuthClient;
import com.civicvote.election.dto.*;
import com.civicvote.election.model.Candidate;
import com.civicvote.election.model.Election;
import com.civicvote.election.repository.CandidateRepository;
import com.civicvote.election.repository.ElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ElectionService {

    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final AuthClient authClient;
    private final PhotoStorageService photoStorageService;

    public ElectionService(ElectionRepository electionRepository,
                            CandidateRepository candidateRepository,
                            AuthClient authClient,
                            PhotoStorageService photoStorageService) {
        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.authClient = authClient;
        this.photoStorageService = photoStorageService;
    }

    public ElectionResponse createElection(CreateElectionRequest request, String adminEmail) {
        Election.ElectionType type = Election.ElectionType.valueOf(request.getElectionType());

        if (type == Election.ElectionType.POLITICAL && (request.getState() == null || request.getState().isBlank())) {
            throw new RuntimeException("state is required for a POLITICAL election");
        }
        if (type == Election.ElectionType.ORGANIZATION) {
            if (request.getOrganization() == null || request.getOrganization().isBlank()) {
                throw new RuntimeException("organization is required for an ORGANIZATION election");
            }
            if (request.getCity() == null || request.getCity().isBlank()) {
                throw new RuntimeException("city is required for an ORGANIZATION election");
            }
            if (request.getState() == null || request.getState().isBlank()) {
                throw new RuntimeException("state is required for an ORGANIZATION election");
            }
        }

        Election election = new Election();
        election.setTitle(request.getTitle());
        election.setDescription(request.getDescription());
        election.setStartTime(request.getStartTime());
        election.setEndTime(request.getEndTime());
        election.setStatus(Election.ElectionStatus.UPCOMING);
        election.setCreatedByEmail(adminEmail);
        election.setElectionType(type);
        election.setState(request.getState());
        election.setOrganization(type == Election.ElectionType.ORGANIZATION ? request.getOrganization() : null);
        election.setCity(type == Election.ElectionType.ORGANIZATION ? request.getCity() : null);

        List<Candidate> candidates = new ArrayList<>();
        if (request.getCandidates() != null) {
            for (CandidateRequest cr : request.getCandidates()) {
                Candidate c = new Candidate();
                c.setName(cr.getName());
                c.setParty(cr.getParty());
                c.setElection(election);
                candidates.add(c);
            }
        }
        election.setCandidates(candidates);

        return toResponse(electionRepository.save(election));
    }

    public List<ElectionResponse> getAllElections() {
        return electionRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<ElectionResponse> getEligibleElections(String bearerToken, String statusFilter) {
        VoterProfile voter = authClient.getMyProfile(bearerToken);
        if (voter == null) {
            throw new RuntimeException("Unable to verify voter profile");
        }

        return electionRepository.findAll().stream()
                .filter(e -> isEligible(e, voter))
                .filter(e -> statusFilter == null || statusFilter.isBlank()
                        || e.getStatus().name().equalsIgnoreCase(statusFilter))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private boolean isEligible(Election e, VoterProfile voter) {
        if (e.getElectionType() == Election.ElectionType.POLITICAL) {
            return Objects.equals(e.getState(), voter.getState());
        }
        if (e.getElectionType() == Election.ElectionType.ORGANIZATION) {
            return Objects.equals(e.getOrganization(), voter.getOrganization())
                    && Objects.equals(e.getCity(), voter.getCity())
                    && Objects.equals(e.getState(), voter.getState());
        }
        return false;
    }

    public DashboardStats getDashboardStats(String bearerToken) {
        long upcoming = electionRepository.countByStatus(Election.ElectionStatus.UPCOMING);
        long active = electionRepository.countByStatus(Election.ElectionStatus.ACTIVE);
        long closed = electionRepository.countByStatus(Election.ElectionStatus.CLOSED);
        long voters = authClient.getVoterCount(bearerToken);

        return new DashboardStats(upcoming, active, closed, voters);
    }

    public ElectionResponse getElectionById(Long id) {
        Election election = electionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Election not found"));
        return toResponse(election);
    }

    public ElectionResponse updateStatus(Long electionId, String newStatus) {
        Election election = electionRepository.findById(electionId)
                .orElseThrow(() -> new RuntimeException("Election not found"));
        election.setStatus(Election.ElectionStatus.valueOf(newStatus));
        return toResponse(electionRepository.save(election));
    }

    public void deleteElection(Long electionId) {
        Election election = electionRepository.findById(electionId)
                .orElseThrow(() -> new RuntimeException("Election not found"));

        if (election.getStatus() != Election.ElectionStatus.UPCOMING) {
            throw new RuntimeException("Cannot delete an election that has already started or closed");
        }
        electionRepository.delete(election);
    }

    public CandidateResponse uploadCandidatePhoto(Long electionId, Long candidateId, MultipartFile file) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));

        if (!candidate.getElection().getElectionId().equals(electionId)) {
            throw new RuntimeException("Candidate does not belong to this election");
        }

        String url = photoStorageService.storeAndGetUrl(file);
        candidate.setPhotoUrl(url);
        candidateRepository.save(candidate);

        return new CandidateResponse(candidate.getCandidateId(), candidate.getName(),
                candidate.getParty(), candidate.getPhotoUrl());
    }

    public byte[] getPhotoBytes(String filename) {
        return photoStorageService.readPhoto(filename);
    }

    public String getPhotoContentType(String filename) {
        return photoStorageService.guessContentType(filename);
    }

    private ElectionResponse toResponse(Election e) {
        List<CandidateResponse> candidateResponses = e.getCandidates().stream()
                .map(c -> new CandidateResponse(c.getCandidateId(), c.getName(), c.getParty(), c.getPhotoUrl()))
                .collect(Collectors.toList());

        boolean locked = e.getStatus() != Election.ElectionStatus.UPCOMING;

        return new ElectionResponse(
                e.getElectionId(), e.getTitle(), e.getDescription(),
                e.getStartTime(), e.getEndTime(), e.getStatus().name(),
                e.getCreatedByEmail(),
                e.getElectionType() == null ? null : e.getElectionType().name(),
                e.getState(), e.getOrganization(), e.getCity(),
                candidateResponses, locked
        );
    }
}