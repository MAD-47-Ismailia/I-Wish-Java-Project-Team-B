# i-Wish: Phases and Team Schedule

Four members: **M1 is Mariam (group leader), M2 is Abdelrahman, M3 is Eslam, M4 is Nada.** Documents keep the codes, so a swap only changes this page, README, DECISIONS and the CSV. Work is split by feature so each member does UI, client, server and database, as the grading requires. Dates are 2026.

## Who owns what

| Member | Features | Tables | Solo cards | Points | Build points (phases 2-3) |
|---|---|---|---|---|---|
| M1 Mariam | Server core, auth, client shell | USERS | 15 | 27 | 19 |
| M2 Abdelrahman | Friends, contribution and gift completion | FRIENDSHIPS, CONTRIBUTIONS | 8 | 21 | 18 |
| M3 Eslam | Wish lists, server catalog, gift video | CATALOG_ITEMS, WISH_ITEMS, GIFT_VIDEOS | 9 | 23 | 20 |
| M4 Nada | Direct and secret chat, notices, theme | CHAT_ROOMS, CHAT_ROOM_MEMBERS, NOTIFICATIONS | 8 | 20 | 17 |

Points are rough effort (1 = about an hour or two, 4 = most of a day). M1 carries more because the foundation blocks everyone, so the others review M1's PRs first.

## How the cards are cut

- **Slice**: one or two user stories built through all layers (screen, state, client service, handler, server service, SQL). When it is done, you can demo it.
- **Foundation**: shared plumbing every slice needs. The only work cut by layer.
- **Admin/server**: runs inside the server program or the connection layer, so it skips a layer.
- **Design, Team/admin**: documents, meetings, releases.

Inside a slice: agree on the PROTOCOL records first, then SQL to handler with a test, then client to screen. You may commit each step separately, which also gives you regular pushes.

**T-25, T-26 and T-27 start before the foundation is finished.** Until T-21 is merged, build SQL and service against the real database with JUnit, and the screen with sample data in its `State`. Connect the two when T-21 lands. Remove the sample data before review.

"Needs" means those cards must be merged before this one can finish. Starting earlier is fine. T-38 can be built on the seeded, already funded Desk Lamp, without waiting for T-42.

## Timeline

```mermaid
gantt
    title i-Wish
    dateFormat YYYY-MM-DD
    axisFormat %d %b
    section Phase 0
    Kickoff :2026-11-30, 2026-12-02
    section Phase 1
    Design and Milestone 1 package :2026-12-02, 2026-12-07
    section Milestone 1
    Presentation :milestone, 2026-12-07, 0d
    section Phase 2
    Foundation (walking skeleton) :2026-12-08, 2026-12-10
    section Phase 3
    Feature slices :2026-12-10, 2026-12-13
    section Phase 4
    Integration and freeze :2026-12-13, 2026-12-14
    section Phase 5
    Rehearsal and release :2026-12-14, 2026-12-15
    section Phase 6
    Delivery :2026-12-15, 2026-12-16
```

| Phase | Dates | Goal | Finished when |
|---|---|---|---|
| Phase 0: Kickoff | Mon 30 Nov to Tue 1 Dec | Everyone can say which decisions were made and what they own | Q5 answered, repo exists, all 4 members have pushed access |
| Phase 1: Design and Milestone 1 package | Wed 2 Dec to Sun 6 Dec | All Milestone 1 documents reviewed by their feature owner | Design PRs merged, Trello board filled, CI green |
| Milestone 1: Milestone 1 presentation | Mon 7 Dec | Submit and present | Instructors have the repo, schema, GUI design, plan and Trello |
| Phase 2: Foundation (walking skeleton) | Tue 8 Dec to Wed 9 Dec | Register and sign in work between two machines | Two-machine login shown, catalog screen works, T-25 to T-27 started |
| Phase 3: Feature slices | Thu 10 Dec to Sat 12 Dec | Every feature works end to end | All US stories pass on one machine with two clients |
| Phase 4: Integration and freeze | Sun 13 Dec | Everything works together. No new features after 18:00 | No open blocker bug |
| Phase 5: Rehearsal and release | Mon 14 Dec | Full demo on 4 machines, v1.0.0 tagged | The release JARs pass the demo script twice |
| Phase 6: Delivery | Tue 15 Dec | Delivery email sent | Email sent by 12:00, all cards done |

**4-5 and 11-12 December are Friday and Saturday.** The plan uses 11-12, because the build window is only five days before freeze. Agree on this at kickoff.

## Day by day

What each member is working on. Multi-day cards repeat.

| Date | M1 Mariam | M2 Abdelrahman | M3 Eslam | M4 Nada | Whole team |
|---|---|---|---|---|---|
| Mon 30 Nov | T-01 | - | - | - | - |
| Tue 1 Dec | T-02 T-04 | - | - | - | T-03 |
| Wed 2 Dec | T-05 T-13 | T-06 | T-07 | T-08 | - |
| Thu 3 Dec | T-05 T-09 T-13 | T-06 T-10 | T-07 T-11 | T-08 T-12 | - |
| Fri 4 Dec | T-09 | T-10 | T-11 | T-12 | - |
| Sat 5 Dec | T-09 | T-10 | T-11 | T-12 | - |
| Sun 6 Dec | - | - | - | - | T-14 |
| Mon 7 Dec | - | - | - | - | T-15 |
| Tue 8 Dec | T-16 T-17 T-18 T-19 | T-25 | T-23 | T-22 T-26 | - |
| Wed 9 Dec | T-19 T-20 T-21 | T-25 | T-23 T-27 | T-26 | T-24 |
| Thu 10 Dec | T-31 T-32 | T-25 T-29 T-34 | T-27 T-28 | T-26 T-30 T-33 | - |
| Fri 11 Dec | T-32 | T-34 T-35 | T-36 T-37 T-38 | T-33 T-39 | - |
| Sat 12 Dec | - | T-41 T-42 | T-38 T-43 | T-39 T-40 | - |
| Sun 13 Dec | - | - | - | - | T-44 T-45 |
| Mon 14 Dec | - | - | - | - | T-46 T-47 |
| Tue 15 Dec | T-48 | - | - | - | T-49 |

## Cards by phase

### Phase 0: Kickoff

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-01 | Team/admin | M1 | Ask instructors about Maven and the demo OS (Q5) | Mon 30 Nov | Mon 30 Nov | 1 | - |
| T-02 | Team/admin | M1 | Create GitHub repo, invite team, protect main | Tue 1 Dec | Tue 1 Dec | 1 | T-01 |
| T-03 | Team/admin | All | Kickoff: read PRD, confirm D19-D25 and PRD section 6 | Tue 1 Dec | Tue 1 Dec | 1 | - |
| T-04 | Team/admin | M1 | Create Trello board, assign members to cards | Tue 1 Dec | Tue 1 Dec | 1 | T-03 |

### Phase 1: Design and Milestone 1 package

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-05 | Design | M1 | Review and own auth, server core, USERS sections | Wed 2 Dec | Thu 3 Dec | 1 | T-03 |
| T-06 | Design | M2 | Review and own friends, contribution, FRIENDSHIPS, CONTRIBUTIONS sections | Wed 2 Dec | Thu 3 Dec | 1 | T-03 |
| T-07 | Design | M3 | Review and own wishlist, video, CATALOG_ITEMS, WISH_ITEMS, GIFT_VIDEOS sections | Wed 2 Dec | Thu 3 Dec | 1 | T-03 |
| T-08 | Design | M4 | Review and own chat, notices, CHAT tables, NOTIFICATIONS sections | Wed 2 Dec | Thu 3 Dec | 1 | T-03 |
| T-09 | Design | M1 | GUI v1.0: Login, Register, Server Dashboard | Thu 3 Dec | Sat 5 Dec | 2 | T-05 |
| T-10 | Design | M2 | GUI v1.0: Home, Add Friend, Contribute | Thu 3 Dec | Sat 5 Dec | 2 | T-06 |
| T-11 | Design | M3 | GUI v1.0: wish lists, Catalog, video screens | Thu 3 Dec | Sat 5 Dec | 2 | T-07 |
| T-12 | Design | M4 | GUI v1.0: chats, Notifications, color theme | Thu 3 Dec | Sat 5 Dec | 2 | T-08 |
| T-13 | Team/admin | M1 | CI green on the skeleton in GitHub | Wed 2 Dec | Thu 3 Dec | 1 | T-02 |
| T-14 | Team/admin | All | Merge design PRs, rehearse the Milestone 1 talk | Sun 6 Dec | Sun 6 Dec | 1 | T-09 T-10 T-11 T-12 T-13 |

### Milestone 1: Milestone 1 presentation

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-15 | Team/admin | All | Present Milestone 1, note the feedback | Mon 7 Dec | Mon 7 Dec | 1 | T-14 |

### Phase 2: Foundation (walking skeleton)

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-16 | Foundation | M1 | Protocol envelope, frames and filter in common | Tue 8 Dec | Tue 8 Dec | 2 | T-15 |
| T-17 | Foundation | M1 | Dispatcher, SessionRegistry, TransactionRunner | Tue 8 Dec | Tue 8 Dec | 3 | T-16 |
| T-18 | Foundation | M1 | Database loads schema and seed, keeps data | Tue 8 Dec | Tue 8 Dec | 1 | T-15 |
| T-19 | Foundation | M1 | Client ServerConnection, EventBus, AppContext, Navigator | Tue 8 Dec | Wed 9 Dec | 3 | T-16 |
| T-20 | Slice | M1 | Register an account | Wed 9 Dec | Wed 9 Dec | 2 | T-17 T-18 T-19 |
| T-21 | Slice | M1 | Sign in and sign out | Wed 9 Dec | Wed 9 Dec | 3 | T-20 |
| T-22 | Foundation | M4 | Shared theme.css and common styles | Tue 8 Dec | Tue 8 Dec | 1 | T-15 |
| T-23 | Admin/server | M3 | Admin manages the catalog (server screen) | Tue 8 Dec | Wed 9 Dec | 3 | T-18 |
| T-24 | Team/admin | All | Two-machine register and login check | Wed 9 Dec | Wed 9 Dec | 1 | T-20 T-21 |

### Phase 3: Feature slices

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-25 | Slice | M2 | Send a friend request | Tue 8 Dec | Thu 10 Dec | 4 | T-21 |
| T-26 | Slice | M4 | Direct chat, live | Tue 8 Dec | Thu 10 Dec | 4 | T-21 |
| T-27 | Slice | M3 | See a friend's wish list with progress | Wed 9 Dec | Thu 10 Dec | 3 | T-21 |
| T-28 | Slice | M3 | Add catalog items and see my list | Thu 10 Dec | Thu 10 Dec | 4 | T-21 T-23 |
| T-29 | Slice | M2 | Accept or decline a request | Thu 10 Dec | Thu 10 Dec | 2 | T-25 |
| T-30 | Slice | M4 | Chat history saved to files | Thu 10 Dec | Thu 10 Dec | 2 | T-26 |
| T-31 | Admin/server | M1 | Start and stop: dashboard, LAN address | Thu 10 Dec | Thu 10 Dec | 2 | T-21 |
| T-32 | Admin/server | M1 | 5 clients, crash isolation, disconnect message | Thu 10 Dec | Fri 11 Dec | 3 | T-21 |
| T-33 | Slice | M4 | Buyer completion notice, live and at sign-in | Thu 10 Dec | Fri 11 Dec | 3 | T-21 |
| T-34 | Slice | M2 | Contribute to one or more items, race test | Thu 10 Dec | Fri 11 Dec | 5 | T-27 T-29 |
| T-35 | Slice | M2 | Friends list with online status | Fri 11 Dec | Fri 11 Dec | 2 | T-29 |
| T-36 | Slice | M3 | Edit an item's note | Fri 11 Dec | Fri 11 Dec | 1 | T-28 |
| T-37 | Slice | M3 | Delete an item, delete my list | Fri 11 Dec | Fri 11 Dec | 2 | T-28 |
| T-38 | Slice | M3 | Buyer sends a video | Fri 11 Dec | Sat 12 Dec | 4 | T-33 |
| T-39 | Slice | M4 | Secret gift chat, hidden from the owner | Fri 11 Dec | Sat 12 Dec | 5 | T-27 T-30 |
| T-40 | Slice | M4 | Notices list, mark read | Sat 12 Dec | Sat 12 Dec | 2 | T-33 |
| T-41 | Slice | M2 | Remove a friend | Sat 12 Dec | Sat 12 Dec | 2 | T-35 |
| T-42 | Slice | M2 | Gift completion end to end | Sat 12 Dec | Sat 12 Dec | 3 | T-33 T-34 |
| T-43 | Slice | M3 | Receiver notice with the video player | Sat 12 Dec | Sat 12 Dec | 3 | T-38 |

### Phase 4: Integration and freeze

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-44 | Team/admin | All | Integration test of every story, friendly GUI pass, fix blockers | Sun 13 Dec | Sun 13 Dec | 2 | T-25 T-26 T-27 T-28 T-29 T-30 T-31 T-32 T-33 T-34 T-35 T-36 T-37 T-38 T-39 T-40 T-41 T-42 T-43 |
| T-45 | Team/admin | All | Feature freeze at 18:00, README how-to-use | Sun 13 Dec | Sun 13 Dec | 1 | T-44 |

### Phase 5: Rehearsal and release

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-46 | Team/admin | All | Rehearsal 1 on 4 machines (server and 3 clients) | Mon 14 Dec | Mon 14 Dec | 1 | T-45 |
| T-47 | Team/admin | All | Fix blockers, tag v1.0.0, rehearse with release JARs | Mon 14 Dec | Mon 14 Dec | 1 | T-46 |

### Phase 6: Delivery

| Card | Type | Owner | Task | Start | Due | Pts | Needs |
|---|---|---|---|---|---|---|---|
| T-48 | Team/admin | M1 | Delivery email with repo, JARs, NetBeans project, README, CC team | Tue 15 Dec | Tue 15 Dec | 1 | T-47 |
| T-49 | Team/admin | All | Defense practice: each member explains their four layers | Tue 15 Dec | Tue 15 Dec | 1 | T-47 |

## Working rules

1. One card = one branch = one PR = one reviewer. Put the card ID in commits: `feat(chat): save messages [T-30]`.
2. **Push small and often, from your own account.** Grading counts your pushes and finished cards. "All" cards must be split into one checklist item per member.
3. Daily 15-minute call at 21:00: done, next, blocked. Blocked over 2 hours means ask immediately.
4. Trello lists: Backlog, This phase, Doing (max 2 each), Review, Done. Done means merged, CI green, acceptance criteria checked by someone else.
5. Same-day dependencies (such as T-16 to T-17, or T-28 on 10 December) are handed over by midday through a merged PR. Work against the PROTOCOL records until then.

Reviewers: M1 and M2 review each other, M3 and M4 review each other. On 8-9 December everyone reviews M1 first.

## Risks and cut line

| Risk | Plan |
|---|---|
| Maven refused (Q5) | Change the build before any feature code, on 1-2 December |
| Walking skeleton late on 9 December | M2 pairs with M1. T-25 to T-27 continue with sample data, T-23 needs no network |
| Video won't play on demo machines | Test one MP4 on the demo OS on 10 December, agree on one working file |
| Firewall blocks port 5005 | Test on the ITI network before 14 December, bring a hotspot or router |
| A member unavailable | Their reviewer takes over the next card under the reviewer's own name |

If behind on 12 December, drop in this order: stretch items, celebration animation, online status, "delete whole list" confirmation details. **Never drop** login, friends, lists, contribution, both chats, both notices and the video: they are graded requirements.

## Rehearsal script (14 December)

1. Start the server, then 3 clients on other machines. One registers a new account.
2. Friend request: accept one, decline one, remove one.
3. Build a wish list, edit a note, delete an item.
4. Two friends join the secret chat. Show that the owner has no access.
5. Both pay. Overpay is refused. The last payment completes the item, and both buyers get the notice.
6. A buyer sends the video. The owner gets the notice and plays it.
7. Direct chat, then stop and restart the server: all data and chats are still there.

After delivery, the defense date is not in the spec, so ask the instructors.
