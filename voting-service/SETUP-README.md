# voting-service — setup checklist

## 1. pom.xml — confirm two version numbers (search "TODO")
Match auth-service's parent version and spring-cloud.version exactly.

## 2. application.properties — replace two values
- spring.datasource.password
- jwt.secret — EXACT same value as auth-service's

## 3. Create the database
```sql
CREATE DATABASE voting_db;
```

## 4. Import into Eclipse
File -> Import -> Maven -> Existing Maven Projects -> select this unzipped folder -> Finish.
Fix the TODOs, then run VotingServiceApplication.java as a Spring Boot App.

## How this service works
- POST /votes {electionId, candidateId} — only VOTER-role tokens allowed.
- Checks VoteRecordRepository for an existing (voterEmail, electionId) row —
  if found, rejects with "already voted". This enforces one-vote-per-user.
- Calls Election Service (via Eureka, service name ELECTION-SERVICE) to
  confirm the election exists, is ACTIVE, and the candidateId is real.
- Saves a VoteRecord — WHO voted and WHEN, never WHICH candidate.
- Calls Result Service (via Eureka, service name RESULT-SERVICE), forwarding
  the voter's own JWT so Result Service's security accepts the call, and
  sends {electionId, candidateId} — the actual anonymous ballot.

## Start order for a full test
eureka-server -> auth-service -> election-service -> result-service -> voting-service
(voting-service calls both election-service and result-service, so bring
those up first)

## Postman test flow
1. Login as admin (POST /auth/admin-login) -> copy token.
2. Create an election (POST /elections through election-service, needs the
   admin token) with 2+ candidates -> note the electionId and candidateIds
   from the response.
3. IMPORTANT: this election starts as status "UPCOMING". There is currently
   no endpoint to change status to ACTIVE — see the note in the main chat
   reply about adding a PATCH /elections/{id}/status endpoint if you need
   one, or manually update the row in pgAdmin for testing:
   UPDATE elections SET status = 'ACTIVE' WHERE election_id = <id>;
4. Create a voter (POST /auth/admin/create-voter, admin token) if you
   haven't already.
5. Login as that voter (POST /auth/login) -> copy the voter's token.
6. POST http://localhost:8091/votes  (through gateway, once that route
   exists — otherwise directly on port 8083)
   Authorization: Bearer <voter token>
   Body: { "electionId": <id>, "candidateId": <id> }
7. Try step 6 again with the same voter+election — should now get
   "You have already voted in this election".
8. GET http://localhost:8091/results/<electionId> (no auth needed) — should
   show the vote counted against the right candidate.

## Updated: voter eligibility check (added after initial version)
Before accepting a vote, this service now also calls Auth Service's
GET /auth/me (forwarding the voter's own token) to fetch their state and
organization, and compares it against the election's electionType/state/
organization (fetched from Election Service). If they don't match, the
vote is rejected with 400 "You are not eligible to vote in this election".

This means auth-service MUST have the new GET /auth/me endpoint added
(ProfileResponse DTO + AuthService.getProfile + AuthController.getMyProfile
- given in the main chat) before voting will work at all.
