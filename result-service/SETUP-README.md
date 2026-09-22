# result-service — setup checklist

## 1. pom.xml — confirm two version numbers (search "TODO")
Match auth-service's parent version and spring-cloud.version exactly.

## 2. application.properties — replace two values
- spring.datasource.password
- jwt.secret — EXACT same value as auth-service's

## 3. Create the database
```sql
CREATE DATABASE result_db;
```

## 4. Import into Eclipse
File -> Import -> Maven -> Existing Maven Projects -> select this unzipped folder -> Finish.
Fix the TODOs, then run ResultServiceApplication.java as a Spring Boot App.

## How this service works
- POST /results/record — called only by Voting Service. Saves a CastVote
  row: electionId + candidateId + timestamp. NO voter information is ever
  received or stored here — this is what makes the ballot anonymous.
- GET /results/{electionId} — public, no auth needed (transparent results).
  Calls Election Service to get the election's title and candidate list,
  then counts CastVote rows per candidate and returns the full tally.

Start this service AFTER election-service (it calls Election Service on
every results request) and BEFORE voting-service (voting-service calls
this service when a vote is cast).

## Updated: CSV export endpoint
GET /results/{electionId}/export (ADMIN only) returns a downloadable CSV
file with the election title, status, total votes, and a per-candidate
vote breakdown. No new dependency needed - built from plain string
concatenation, no PDF library involved (see main chat for why PDF was
deferred).
