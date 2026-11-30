# Roadmap

Detailed phases, dates, cards and owners: [PHASES](PHASES.md). Checked items are drafts ready for team review.

## Milestone 1 — due Mon 7 Dec 2026
- [ ] Answer open questions Q5 and Q9 in `DECISIONS.md` (Q5 first)
- [ ] GitHub repo created; branch protection on `main` (require CI green + 1 review)
- [x] Maven skeleton: parent `pom.xml` + `common`, `server`, `client` modules; JARs named `iwish-server.jar` / `iwish-client.jar` (shade plugin)
- [x] `docs/PRD.md`: user stories + acceptance criteria per feature
- [x] `docs/PROTOCOL.md`: every `MessageType`, request/response/event payloads
- [x] `server/src/main/resources/db/schema.sql` + `seed.sql` + ER diagram
- [ ] GUI v1.0 wireframes (draft done in `docs/WIREFRAMES.md`, owners review) (Figma/Balsamiq), one screen list per feature
- [x] UML: package/class diagram of the layers + one sequence diagram (contribute flow)
- [ ] Trello board: one card per feature slice, owner assigned, card IDs used in commits
- [ ] CI green on the skeleton (smoke test passes)

## Build phase — 8 to 15 Dec
| Date | Target |
|---|---|
| Wed 9 Dec | **Walking skeleton:** register + login works client↔server across **two machines** |
| 9–12 Dec | Feature slices in parallel (each owner end to end) |
| Sun 13 Dec | **Feature freeze.** Only bug fixes after this |
| Mon 14 Dec | Full rehearsal on 4 machines (server + 3 clients). Tag `v1.0.0` → JARs on GitHub Release |
| Tue 15 Dec | Delivery email: repo link, JARs, NetBeans project, README with run steps + team names |

## Feature slices (assign owners on Trello)
| Feature | Covers spec items | Owner |
|---|---|---|
| auth | Register / sign-in | M1 |
| friends | Add/remove, accept/decline, friends list | M2 |
| wishlist | My wish list CRUD, view friends' lists, catalog (server items) | M3 |
| contribution | Contribute amount, gift completion | M2 |
| chat | 1-to-1 chat, secret gift chat, chat persistence | M4 |
| notification | Buyer completion notice, notice list | M4 |
| video | Send video, receiver "bought" notice + video | M3 |
| server core | Start/stop GUI, connections, dispatcher, DB setup | M1 |
