# i-Wish: Software Requirements Specification (SRS)

Version 1.0, 30 November 2026. Structure follows IEEE 830, shortened. The [PRD](PRD.md) holds the stories and acceptance criteria. This document states them as numbered, verifiable requirements.

## 1. Introduction

**Purpose.** Define what i-Wish must do, for the team and the ITI JETS instructors.
**Scope.** A JavaFX client and a Java server with a Derby database, for wish lists, shared gift payments, chat and notifications on a local network. Payments are simulated.

| Term | Meaning |
|---|---|
| Wish item | One catalog item on one user's list |
| Contribution | An amount a friend puts toward a wish item |
| OPEN / FUNDED / BOUGHT | Price not reached / price reached, waiting for the video / video delivered to the owner |
| Secret chat | The chat of one wish item, hidden from its owner |
| Event | A message the server sends without being asked |

**References:** [PROJECT_SPEC](PROJECT_SPEC.md), [PROTOCOL](PROTOCOL.md), [DATA_MODEL](DATA_MODEL.md), [UML](UML.md), [CONVENTIONS](CONVENTIONS.md).

## 2. Overall description

**Perspective.** Clients talk only to the server over TCP. Only the server uses Derby and the chat and video files.
**Users.** Client users (owner, friend, buyer, receiver) with no technical skill assumed, and a server admin who can start a program.
**Environment.** JDK 17, 4-5 machines on one LAN, Windows expected (Q5).
**Constraints.** Java, JavaFX, Derby, opens in NetBeans, delivery on 15 December 2026, each member works on UI, client, server and database.
**Assumptions.** Maven is accepted (Q5), the LAN allows TCP port 5005, all machines run the same release, demo machines can decode H.264/AAC MP4.

## 3. External interfaces

- **User interface:** the screens in [WIREFRAMES](WIREFRAMES.md).
- **Software:** Derby 10.16 embedded, JavaFX 21 including `javafx-media` (added when the video feature starts).
- **Communication:** framed Java serialization over TCP, see [PROTOCOL](PROTOCOL.md).
- **Files:** `chats/room-<id>.log` and `uploads/<uuid>.mp4` on the server.
- **Hardware:** keyboard, mouse, screen, speakers for the video.

## 4. Functional requirements

Each reads "The system shall...". Verification: Test = automated test, Demo = shown on machines, Inspection = code or screen review.

| ID | The system shall | Story | Verify |
|---|---|---|---|
| FR-01 | register a user with a unique, lower-cased email, a name and a password of at least 8 characters | US-AUTH-1 | Test |
| FR-02 | store passwords only as salted PBKDF2-HMAC-SHA256 hashes | US-AUTH-1 | Inspection |
| FR-03 | authenticate by email and password, with one message for any failure | US-AUTH-2 | Test |
| FR-04 | keep at most one session per user, where a new sign-in replaces the old | US-AUTH-2 | Demo |
| FR-05 | end the session on sign-out | US-AUTH-3 | Demo |
| FR-06 | create at most one friendship record per pair of users | US-FRND-1 | Test |
| FR-07 | refuse requests to self, unknown users, friends, or a pair already pending | US-FRND-1 | Test |
| FR-08 | let only the recipient accept or decline a pending request | US-FRND-2 | Test |
| FR-09 | let either friend end the friendship and withdraw list, payment and chat access | US-FRND-3 | Test |
| FR-10 | list accepted friends with online status | US-FRND-4 | Demo |
| FR-11 | add an active catalog item to the owner's list, copying its price | US-WISH-1 | Test |
| FR-12 | refuse an item already on the list and not bought | US-WISH-1 | Test |
| FR-13 | let the owner edit an unbought item's note, up to 300 characters | US-WISH-2 | Test |
| FR-14 | delete an item only if it has no contributions | US-WISH-3 | Test |
| FR-15 | delete all items without contributions and report how many remain | US-WISH-4 | Test |
| FR-16 | omit collected amounts and contributors from the owner's view of unbought items | US-WISH-5 | Test |
| FR-17 | show a wish list with progress to accepted friends only | US-WISH-6 | Test |
| FR-18 | let the admin add, edit and deactivate catalog items | US-WISH-7 | Demo |
| FR-19 | accept contributions toward one or more items of one friend, all or nothing | US-CONT-1 | Test |
| FR-20 | never let the collected amount exceed the price, including under concurrent payments | US-CONT-1 | Test |
| FR-21 | refuse amounts that are not positive or have more than 2 decimals, and payments to self or non-friends | US-CONT-1 | Test |
| FR-22 | mark an item FUNDED and save one completion notification per contributor in the same transaction | US-CONT-2 | Test |
| FR-23 | deliver 1-to-1 messages of 1-1000 characters between friends, live when online | US-CHAT-1 | Demo |
| FR-24 | let accepted friends of an item's owner join its secret chat | US-CHAT-2 | Test |
| FR-25 | never send secret chat data to the owner, and answer the owner NOT_FOUND | US-CHAT-3 | Test |
| FR-26 | re-check membership and friendship on every secret chat request and push | US-CHAT-3 | Test |
| FR-27 | save chat messages to files and reload them in order after a restart | US-CHAT-4 | Test |
| FR-28 | notify each contributor once when an item is fully funded, live or at next sign-in | US-NOTF-1 | Demo |
| FR-29 | accept one MP4 of at most 20 MB per FUNDED item, from a contributor | US-VID-1 | Test |
| FR-30 | on accepting the video, mark the item BOUGHT and notify the owner with contributor names and the video | US-VID-2 | Demo |
| FR-31 | list notifications and mark them read | US-NOTF-2 | Demo |
| FR-32 | start and stop from the dashboard without freezing it | US-SRV-1 | Demo |
| FR-33 | create the database, apply schema and seed when new, and preserve data across restarts | US-SRV-2 | Test |
| FR-34 | serve at least 5 simultaneous clients, isolating failures | US-SRV-3 | Demo |
| FR-35 | answer each request once, and answer bad or unauthenticated requests with an error | US-SRV-4 | Test |
| FR-36 | apply the shared theme, inline errors, progress and empty states on every screen | US-GUI-1 | Inspection |

## 5. Non-functional requirements

| ID | Requirement | Measure |
|---|---|---|
| NFR-01 Performance | Requests other than video answer quickly | 95% within 1 s with 5 clients on the LAN |
| NFR-02 Responsiveness | The UI never blocks on network or disk | No network, SQL or file work on the JavaFX thread |
| NFR-03 Capacity | Enough for the defense | 5 clients for 30 minutes without an error |
| NFR-04 Integrity | Money is exact | BigDecimal and DECIMAL(10,2), COLLECTED always equals the sum of contributions |
| NFR-05 Durability | Data survives a restart | Accounts, lists, contributions, chats, notices and videos still present |
| NFR-06 Security: SQL | No injection | Every runtime statement is a PreparedStatement (schema and seed scripts excepted) |
| NFR-07 Security: access | The server authorizes | Every request uses the session's user ID, never one from the payload |
| NFR-08 Security: input | Deserialization is restricted | Class allow-list and 1 MB frame limit, as in PROTOCOL section 1 |
| NFR-09 Usability | New users succeed unaided | A first-time user registers and adds an item within 2 minutes |
| NFR-10 Robustness | Failures stay local | Killing a client affects no other client |
| NFR-11 Portability | Runs on the demo machines | Release JAR tested on the real demo OS by 14 December |
| NFR-12 Maintainability | Consistent code | CONVENTIONS section 7 passes on every PR |

**Accepted limitation:** traffic is not encrypted, so passwords cross the LAN in plain form. Use demo passwords only.

## 6. Data requirements

Nine tables, defined in [DATA_MODEL](DATA_MODEL.md) and drawn in [ERD.drawio](diagrams/ERD.drawio).

## 7. Requirements traceability

| Spec | Stories | Requirements |
|---|---|---|
| C1 | US-AUTH-1, US-AUTH-2, US-AUTH-3 | FR-01, FR-02, FR-03, FR-04, FR-05 |
| C2 | US-FRND-1, US-FRND-3 | FR-06, FR-07, FR-09 |
| C3 | US-FRND-2 | FR-08 |
| C4 | US-WISH-1, US-WISH-2, US-WISH-3, US-WISH-4, US-WISH-5 | FR-11, FR-12, FR-13, FR-14, FR-15, FR-16 |
| C5 | US-FRND-4 | FR-10 |
| C6 | US-WISH-6 | FR-17 |
| C7 | US-CONT-1 | FR-19, FR-20, FR-21 |
| C8 | US-CHAT-1, US-CHAT-2, US-CHAT-3, US-CHAT-4 | FR-23, FR-24, FR-25, FR-26, FR-27 |
| C9 | US-NOTF-1, US-NOTF-2 | FR-28, FR-31 |
| C10 | US-VID-1, US-VID-2, US-NOTF-2 | FR-29, FR-30, FR-31 |
| C11 | US-GUI-1 | FR-36 |
| S1 | US-SRV-1 | FR-32 |
| S2 | US-SRV-2, US-WISH-7 | FR-18, FR-33 |
| S3 | US-SRV-3 | FR-34 |
| S4 | US-SRV-4 | FR-35 |
| S5 | US-CONT-2, US-VID-2 | FR-22, FR-30 |

## 8. Acceptance

The release is accepted when every Test requirement has a passing test, every Demo requirement passes in the 14 December rehearsal on real machines, and no blocker bug is open.
