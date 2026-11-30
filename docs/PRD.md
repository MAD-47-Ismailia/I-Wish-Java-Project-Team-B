# i-Wish: Product Requirements (PRD)

Sources: [PROJECT_SPEC](PROJECT_SPEC.md), [DECISIONS](DECISIONS.md), [ROADMAP](ROADMAP.md). "Spec C7" means client requirement 7, "Spec S2" server requirement 2.

## 1. Overview

i-Wish is a desktop app for friends on one network. A user builds a wish list, friends chip in until an item's price is collected, they coordinate in a chat the owner never sees, and the owner is surprised with a short video.

**Goals**
- Cover all 11 client and 5 server requirements in a live demo on 4-5 machines.
- Give every member work in UI, client logic, server logic and database.
- Be pleasant to use (Spec C11).

**Out of scope:** real payments (amounts are simulated), refunds, password reset, email or SMS, group chat other than the gift chat, webcam recording, TLS, mobile or web clients.

**Stretch (only after feature freeze work is done):** catalog import from a public REST API (Spec bonus), automated two-client chat test in CI.

## 2. User types

| Type | What they do |
|---|---|
| Owner | Builds a wish list |
| Friend | Sees a friend's list, chats |
| Buyer (contributor) | Pays part of an item, gets the completion notice, sends the video |
| Receiver | The owner, once an item is bought |
| Server admin | Starts and stops the server, manages the catalog. Works on the server machine, no login |

## 3. Features

### 3.1 auth (owner M1)

**US-AUTH-1** As a visitor, I want to register, so that I can use i-Wish.
- Given a new email, a name and a password of 8+ characters, when I register, then my account is created and I am signed in.
- Given an email already used in any letter case, when I register, then I see "email already registered" and nothing is created.
- Given an invalid email, blank name or short password, when I register, then the server rejects it even if the client did not check.
- The password is stored only as a salted PBKDF2 hash.

**US-AUTH-2** As a user, I want to sign in, so that I see my data.
- Given correct credentials, when I sign in, then I reach Home.
- Given a wrong email or a wrong password, when I sign in, then I see the same message for both.
- Given I am signed in on machine A, when I sign in on machine B, then A is signed out with a message (a dead connection never locks me out).

**US-AUTH-3** As a user, I want to sign out, so that someone else can use this machine.
- When I sign out, then the server forgets my session and I see Login.

Edge cases: server unreachable (friendly message and Retry), connection lost while signed in (return to Login with a message).
Screens: Login, Register.

### 3.2 friends (owner M2)

**US-FRND-1** As a user, I want to send a friend request by email, so that we can connect.
- Given a registered email, when I send, then they see the request at once if online, or at next sign-in.
- Given my own email, an unknown email, an existing friend or a pending request in either direction, when I send, then I get a clear error and no duplicate is created.
- Given they declined before, when I send again, then the request becomes pending again.

**US-FRND-2** As a user, I want to accept or decline requests, so that I choose my friends.
- Given a pending request sent to me, when I accept, then we appear in each other's lists without a refresh.
- When I decline, then it leaves my requests.
- Given a request I sent or one that is not mine, when I try to answer it, then the server refuses.

**US-FRND-3** As a user, I want to remove a friend.
- Given a friend, when I confirm removal, then we leave each other's lists.
- Then neither of us can see the other's wish list, contribute, or send messages. Past contributions stay.

**US-FRND-4** As a user, I want to see my friends list and who is online.

Edge cases: both users request each other at the same time (the database allows one row per pair, the loser gets "request already exists").
Screens: Home (friends), Add Friend and Requests.

### 3.3 wishlist (owner M3)

**US-WISH-1** As an owner, I want to add catalog items to my list. This creates my wish list.
- Given an active catalog item, when I add it, then it appears with today's price copied, and later catalog price changes do not affect it.
- Given the same item is already on my list and not bought, when I add it, then I get an error.

**US-WISH-2** As an owner, I want to update an item's note (size, color...).
- Given my item is not bought, when I save a note of up to 300 characters, then friends see it.

**US-WISH-3** As an owner, I want to delete an item.
- Given no one has contributed, when I delete it, then it is gone, with its secret chat.
- Given someone has contributed, when I delete it, then the server answers "this item can't be removed any more" without saying who or how much.

**US-WISH-4** As an owner, I want to delete my whole wish list.
- When I confirm, then every item without contributions is deleted, and I am told how many stayed.

**US-WISH-5** As an owner, I want to see my list.
- I see name, price, note, and whether it has been bought. I never see amounts collected or who contributed before it is bought.

**US-WISH-6** As a friend, I want to see a friend's wish list.
- I see each item's price, collected amount, progress bar, remaining amount and status.
- Given we are not accepted friends, when I ask for the list, then the server refuses.

**US-WISH-7** As an admin, I want to add, edit and deactivate catalog items, so users can build lists (Spec S2).
- A price must be above 0. A deactivated item can't be newly added but stays on existing lists.
- ~15 items are seeded on a new database.

Edge cases: empty list (friendly message), item deactivated while the picker is open.
Screens: My Wish List, Catalog Picker, Friend's Wish List, Server Catalog.

### 3.4 contribution (owner M2)

**US-CONT-1** As a buyer, I want to pay an amount toward one or more items of one friend.
- Given an open item with 500.00 left, when I pay 200.00, then collected rises by exactly 200.00.
- Given 100.00 is left, when I pay 100.01, then nothing is taken and I am told how much is left.
- Given two buyers pay the last 100.00 at the same moment, then exactly one succeeds.
- Given I pay for several items, when one line fails, then none is taken.
- Amounts are above 0 with at most 2 decimals. I can't pay toward my own item or a non-friend's.

**US-CONT-2** As the system, I complete a gift when its price is reached (Spec S5).
- When collected equals price, then, in the same transaction, the item becomes FUNDED and each distinct contributor gets a saved completion notification.
- The notification is pushed only after the transaction commits.

Edge cases: friendship removed before paying (refused), connection lost after paying (reopening the list shows the true amount).
Screens: Contribute.

### 3.5 chat (owner M4)

**US-CHAT-1** As a user, I want to chat 1-to-1 with a friend.
- When I send, then an online friend sees it at once, and an offline friend sees it when they open the chat.
- Messages have 1-1000 characters. Non-friends are refused.

**US-CHAT-2** As a friend of the owner, I want to join the secret chat of a wish item, so we can coordinate.
- Given I am a friend of the owner, when I join, then I can read its history and write.
- The members shown are only people who joined. Members need not be friends with each other.

**US-CHAT-3** As the system, I hide the secret chat from the owner.
- Given I am the owner, when I join, list, send, or guess the room ID, then the server answers NOT_FOUND, the same as for a room that does not exist.
- No event of a secret room is ever sent to the owner.
- Given a member stops being the owner's friend, then access is refused from the next request and event.

**US-CHAT-4** As a user, I want chats saved.
- Given the server restarts, when I reopen a chat, then its history is there in order.

Edge cases: Arabic text, emoji, line breaks; two people writing at once (no lost or mixed lines); half-written last line after a crash (skipped, never blocks loading).
Screens: Direct Chat, Secret Gift Chat.

### 3.6 notification (owner M4)

**US-NOTF-1** As a buyer, I want a notice when a gift's price is fully collected.
- Every contributor gets exactly one, at once if online, otherwise at next sign-in.

**US-NOTF-2** As a user, I want to see past notices and mark them read.

Edge cases: user offline when a notice fires (saved, shown later).
Screens: Notifications.

### 3.7 video (owner M3)

**US-VID-1** As a buyer, I want to send a short video for a completed gift.
- Given the item is FUNDED and I contributed, when I pick an .mp4 of at most 20 MB, then it uploads with a progress bar and the UI stays responsive.
- Given another contributor's video was accepted first, when mine finishes, then I get "already sent" and mine is discarded.
- A wrong type, an oversized file or a broken upload leaves the item FUNDED and can be retried.

**US-VID-2** As a receiver, I want to be told that my item was bought, by whom, with the video.
- When the video is accepted, then the item becomes BOUGHT and I get one notice naming every contributor, with a playable video.
- I get nothing before the video is accepted, so the notice always includes one.

Edge cases: a media error (show the notice with "can't play here"). The notice itself is saved and pushed through `NotificationService`.
Screens: Gift Completed (send video), Gift Received.

### 3.8 server core (owner M1)

**US-SRV-1** As an admin, I want to start and stop the server.
- When I start, then clients can connect. When I stop, then clients are disconnected and return to Login, and the window never freezes.
- Given the port is taken, when I start, then I see the reason.

**US-SRV-2** As the system, I manage the database: create it, apply the schema and seed when new, and keep data across restarts.

**US-SRV-3** As the system, I handle connections: at least 5 clients at once, each on its own thread. One client crashing affects no one else.

**US-SRV-4** As the system, I handle requests: every request gets exactly one response. Malformed or unauthenticated requests get an error, not a crash.

Screens: Server Dashboard.

### 3.9 Friendly GUI (everyone)

**US-GUI-1** As a user, I want a consistent, friendly app (Spec C11).
- All screens use `theme.css`. Errors are plain sentences beside the field or button. Work over 300 ms shows a spinner. Empty screens say what to do next. Completed gifts get a small celebration.

## 4. Non-functional

Measured targets are in [SRS](SRS.md) section 5: LAN demo with 4-5 clients, no UI freezes, data kept across restarts, security, usability.

## 5. Traceability

| Spec | Feature | Stories |
|---|---|---|
| C1 Register / sign-in | auth | US-AUTH-1, US-AUTH-2, US-AUTH-3 |
| C2 Add / remove friends | friends | US-FRND-1, US-FRND-3 |
| C3 Accept / decline | friends | US-FRND-2 |
| C4 Create, update, delete wish list | wishlist | US-WISH-1, US-WISH-2, US-WISH-3, US-WISH-4, US-WISH-5 |
| C5 View friends list | friends | US-FRND-4 |
| C6 View friends' wish lists | wishlist | US-WISH-6 |
| C7 Contribute | contribution | US-CONT-1 |
| C8 Chat, secret chat, saved | chat | US-CHAT-1, US-CHAT-2, US-CHAT-3, US-CHAT-4 |
| C9 Buyer notice | notification | US-NOTF-1, US-NOTF-2 |
| C10 Receiver notice with video | video, notification | US-VID-1, US-VID-2, US-NOTF-2 |
| C11 Friendly GUI | all | US-GUI-1 |
| S1 Start / stop | server core | US-SRV-1 |
| S2 Database, adding items | server core, wishlist | US-SRV-2, US-WISH-7 |
| S3 Connections | server core | US-SRV-3 |
| S4 Requests | server core | US-SRV-4 |
| S5 Gift completion | contribution, video | US-CONT-2, US-VID-2 |

## 6. Product choices the spec does not state

The team should confirm these at kickoff, because an instructor may ask why.

1. The owner does not see progress or contributors until the item is bought, to keep the surprise.
2. An item with contributions can't be deleted, because there are no refunds. This tells the owner that someone contributed, but not who or how much.
3. The receiver is notified when the video arrives, not when the money completes. **If no contributor ever sends a video, the receiver is never told.** Contributors are reminded at each sign-in.
4. **[DEPENDS ON Q5]** Run and packaging details assume Maven is accepted.
