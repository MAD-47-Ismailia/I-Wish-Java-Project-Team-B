# Decision Log

Record every architecture decision here. Format: what we decided, and why. Change a decision with a PR, not silently in code.

## Decided

| # | Decision | Why |
|---|---|---|
| D1 | **JavaFX + Derby + JDK 17** | Course requirement / team choice |
| D2 | **Maven multi-module**: `common`, `server`, `client` | Shared models/protocol in one place; JavaFX dependencies handled by Maven; fewer NetBeans merge conflicts than Ant (*pending instructor OK, see Q5*) |
| D3 | **Only the server touches Derby.** Clients talk to the server over TCP sockets | Required for multi-machine demo; keeps DB access in one place |
| D4 | **Thread-per-client server** + `SessionRegistry` (`ConcurrentHashMap<userId, ClientHandler>`) | Enough for 4–5 clients; lets the server push notifications and chat to online users |
| D5 | **Feature-first** packages, layered inside each feature (presentation / application / data) | Each member owns a feature end to end, which matches the grading rule (UI + client + server + DB per person) |
| D6 | **Work split by feature, not by layer** | A DB-only or UI-only member loses marks |
| D7 | **No client-side repositories**; client services call `ServerConnection` directly | The client's only data source is the socket, so a repository would just forward calls |
| D8 | **Shared models** in `common` (no separate domain vs DTO classes, except request/response payloads) | Saves time on a 2-week project |
| D9 | Server **Command/Dispatcher**: `Map<MessageType, RequestHandler>` | Avoids one giant `switch` that everyone edits (merge-conflict magnet) |
| D10 | Every request carries a `requestId`; server pushes use `EVENT_*` types | One client reader thread can tell responses apart from push events |
| D11 | **Money = `BigDecimal` / `DECIMAL(10,2)`**; contribution uses a guarded `UPDATE ... WHERE collected + ? <= price` | Avoids floating-point errors and over-funding when two clients pay at the same moment |
| D12 | Wish-list row **copies the catalog price** when added | Later catalog price edits don't break existing contributions |
| D13 | **CI on GitHub Actions**: build + tests + smoke test (server headless + client under xvfb with `-Diwish.smoke=true`) | Proves the app actually starts on every push |
| D14 | **Release JARs are built on `windows-latest`** when a `v*` tag is pushed | Maven JavaFX JARs only contain natives for the OS that built them; demo machines are (probably) Windows |
| D15 | **`Launcher` / `ServerLauncher`** as JAR main classes (don't extend `Application`) | Avoids the "JavaFX runtime components are missing" error in fat JARs |
| D16 | Secret-chat visibility enforced **on the server** | Hiding it only in the UI is not secure |
| D17 | From the AI workflow guide we **kept**: spec files before code (PRD, architecture, data model, protocol), a branch per feature, "stop and re-read the spec if the AI drifts", code review. We **dropped**: Google Stitch/React UI, SEO, Lighthouse, Docker/VPS | The dropped parts only apply to web apps |
| D18 | **JavaFX 21, Derby 10.16** (versions pinned in the parent `pom.xml`) | Newest lines for JDK 17: Derby 10.17 and newer JavaFX releases need a newer JDK |
| D19 | **Java serialization** on the wire (Q2) | Team choice. The log recommended JSON, so D20 removes the traps it listed |
| D20 | One length-prefixed **frame** per message with a fresh object stream, records only, and a class allow-list filter | No stream deadlock, stale cache or unsafe classes |
| D21 | Receiver's video: **a contributor picks an MP4** (max 20 MB), uploaded in 64 KB chunks (Q3). The receiver is notified only once it arrives | Team choice. The spec says the notice must include a video |
| D22 | Chats: **one text file per room**, Base64 message text (Q6). *Proposed, confirm at kickoff* | The spec suggests files, append-only text is simple and safe for line breaks |
| D23 | Catalog: **seed plus admin screen**, REST import only as stretch (Q4). Two-client CI test is stretch (Q7). *Proposed, confirm at kickoff* | Meets the spec within the time |
| D24 | **Embedded Derby** (Q8). *Proposed, confirm at kickoff* | Already in the skeleton, one process to start |
| D25 | `TransactionRunner` binds the connection to the thread. Product rules in PRD section 6 | Services share a transaction without `java.sql`. *Proposed, confirm at kickoff* |
| D26 | **Four members**, split in PHASES (Q1). **Mariam leads and is M1**, Abdelrahman is M2, Eslam is M3, Nada is M4 | Each covers UI, client, server and database |
| D27 | **One card per user story**, from screen to database. `video` is its own feature. Only shared foundation is cut by layer | Every card is a working demo and shows its owner in all four areas. Each feature folder has one owner |

## Open questions

| # | Question | Blocks |
|---|---|---|
| Q5 | Demo machines' OS? Is **Maven** OK with the instructors, or must it be a plain NetBeans Ant project? | D2, D14, CI, folder structure (**answer first**) |
| Q9 | Are draw.io wireframes accepted instead of Figma, XD or Balsamiq? | GUI design v1.0 |
