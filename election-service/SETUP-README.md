# election-service — setup checklist

Version numbers are CONFIRMED and already set correctly in pom.xml
(Spring Boot parent 4.1.1, spring-cloud.version 2025.1.3) — no need to
check these against your other projects, they're done.

## Only 2 things left to fill in
Open src/main/resources/application.properties and replace:
- spring.datasource.password — your real Postgres password
- jwt.secret — the EXACT value from auth-service's application.properties
  (copy-paste it, character for character — a mismatch here causes every
  token this service tries to validate to silently fail)

## Create the database
```sql
CREATE DATABASE election_db;
```

## Import into Eclipse
File -> Import -> Maven -> Existing Maven Projects -> browse to this
unzipped folder -> Finish. Wait for dependencies to download, then
right-click the project -> it should show [boot] next to its name.
If Run As -> Spring Boot App doesn't appear, or you get an internal
Eclipse error when launching, delete any old election-service project
from your workspace first (right-click -> Delete -> leave "delete
contents on disk" UNCHECKED), then re-import this folder fresh.

Run ElectionServiceApplication.java as a Spring Boot App once ready.

## All endpoints in this service
- POST   /elections                                    (ADMIN) - create election + candidates
                                                                    (requires electionType: POLITICAL or
                                                                    ORGANIZATION, plus matching state/organization)
- GET    /elections                                     (public) - list all elections
- GET    /elections/{id}                                (public) - one election's full detail
- GET    /elections/eligible?status=X                   (authenticated) - elections matching the
                                                                    caller's own state/organization
- GET    /elections/dashboard/stats                     (ADMIN)  - upcoming/active/closed/voter counts
- PATCH  /elections/{id}/status?status=ACTIVE            (ADMIN)  - change election status
- DELETE /elections/{id}                                 (ADMIN)  - delete, only while still UPCOMING
- POST   /elections/{electionId}/candidates/{candidateId}/photo  (ADMIN) - upload a candidate photo
- GET    /elections/photos/{filename}                    (public) - serves an uploaded photo

Depends on auth-service having GET /auth/me and GET /auth/admin/voters/count
(both covered in the main chat history) - without those, eligibility
checks and dashboard stats will fail with a connection/404 error.

## Postman test order
1. Login as admin -> token.
2. POST /elections with electionType: "ORGANIZATION", organization: "Test
   Org", plus 2+ candidates -> note electionId + candidateIds.
3. GET /elections -> confirm it appears, locked: false.
4. PATCH /elections/{id}/status?status=ACTIVE -> confirm locked: true now.
5. DELETE /elections/{id} on that ACTIVE one -> should fail 400.
6. GET /elections/dashboard/stats (admin token) -> confirm counts look right.
