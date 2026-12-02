# i-Wish — Architecture & Coding Conventions

Every team member follows this file. If you want to change a rule, open a PR against this file first. Don't just break the rule in code.

---

## 1. Architecture: feature-first, then layers

We group code **by feature first**. Inside each feature, we split it **by layer**.

```
Presentation  →  Application  →  Domain  ←  Data
(what you see)   (rules)          (models)   (where data lives)
```

### How the reference diagram maps to i-Wish

| Diagram layer | Diagram block | Client (JavaFX) | Server |
|---|---|---|---|
| Presentation | Widgets | `XxxView.fxml` + custom controls + CSS | Server admin GUI (Start/Stop, add items) |
| Presentation | States | `XxxState`: JavaFX properties (`StringProperty`, `ObservableList`) | — |
| Presentation | Controllers | `XxxController`: FXML event handlers | `XxxHandler`: receives one request type |
| Application | Services | `XxxService`: sends requests and returns models | `XxxService`: business rules and transactions |
| Domain | Models | `common` module: `User`, `WishItem`, `Contribution`… | same classes from `common` |
| Data | Repositories | *(not needed, see §6)* | `XxxRepository`: SQL for one table/aggregate |
| Data | DTOs | Protocol payloads: `XxxRequest` / `XxxResponse` | Protocol payloads + DB row mapping |
| Data | Data Sources | `ServerConnection` (socket) | `Database` (Derby), `ChatFileStore` (files) |

### Dependency rules

These are checked in code review.

1. Arrows only point **down**. Presentation may call Application. Application may call Data. Nothing calls upward.
2. `javafx.*` imports are allowed **only** in `presentation/` packages, the client's `core/navigation/`, the server's `core/ui/`, and the startup classes (`Launcher`, `ClientApp`, `SmokeCheck`, `ServerLauncher`, `ServerApp`).
3. `java.sql.*` imports are allowed **only** in server `data/` packages and `core/db/`.
4. One feature never imports another feature's `data/` or `presentation/`. If `contribution` needs a wish item, it calls `WishlistService`.
5. Models (`common`) depend on nothing except the JDK.

---

## 2. Folder / package structure

Root package: `iwish`.

```
common/src/main/java/iwish/common/
├── protocol/                  Message, MessageType, Request, Response
├── auth/        User, LoginRequest, RegisterRequest
├── friends/     Friendship, FriendRequestStatus, FriendRequestDto
├── wishlist/    WishItem, CatalogItem, AddWishItemRequest
├── contribution/ Contribution, ContributeRequest
├── chat/        ChatMessage, ChatRoom, ChatRoomType
├── notification/ Notification, NotificationType
└── video/       StartVideoRequest, VideoChunkRequest

client/src/main/java/iwish/client/
├── Launcher.java, ClientApp.java, SmokeCheck.java   (startup + CI smoke mode)
├── core/
│   ├── network/      ServerConnection, ResponseRouter
│   ├── navigation/   Navigator, Screen (enum)
│   ├── event/        EventBus
│   └── AppContext.java          ← creates and holds all services (see §5)
└── features/
    ├── auth/
    │   ├── presentation/  LoginController, LoginState, RegisterController
    │   └── application/   AuthService
    ├── friends/ …
    ├── wishlist/ …
    ├── contribution/ …
    ├── chat/ …
    ├── notification/ …
    └── video/ …

client/src/main/resources/iwish/client/
├── styles/theme.css
└── features/auth/presentation/LoginView.fxml   ← same path as its controller

server/src/main/java/iwish/server/
├── ServerLauncher.java, ServerApp.java, ServerConfig.java
├── core/
│   ├── net/      ServerCore, ClientHandler, SessionRegistry, RequestDispatcher
│   ├── db/       Database, TransactionRunner
│   └── ui/       ServerDashboardController
└── features/
    ├── auth/
    │   ├── handler/      LoginHandler, RegisterHandler
    │   ├── application/  AuthService, PasswordHasher
    │   └── data/         UserRepository
    ├── friends/ …
    ├── wishlist/ …     (+ data/CatalogRepository)
    ├── contribution/ …
    ├── chat/ …         (+ data/ChatFileStore)
    ├── notification/ …
    └── video/ …

server/src/main/resources/db/
├── schema.sql
└── seed.sql
```

**Feature ownership:** each feature folder has an owner on Trello. That owner builds the feature end to end: FXML, controller, state, client service, server handler, service and repository. This is how every member shows work in UI, client, server and DB.

---

## 3. Naming conventions

### Java

| Thing | Rule | Example |
|---|---|---|
| Package | lowercase, singular | `iwish.server.features.wishlist.data` |
| Class | PascalCase + **role suffix** | `WishlistController`, `WishlistState`, `WishlistService`, `WishItemRepository`, `AddWishItemHandler` |
| Request/response payload | `<Action><Thing>Request` / `Response` | `ContributeRequest`, `FriendListResponse` |
| Interface | no `I` prefix | `RequestHandler`, not `IRequestHandler` |
| Method | camelCase verb | `sendFriendRequest()`, `findByOwnerId()` |
| Boolean | `is/has/can` | `isOnline`, `hasPendingRequests` |
| Constant | UPPER_SNAKE | `DEFAULT_PORT`, `MAX_CHAT_LENGTH` |
| Test class | `<Class>Test` | `ContributionServiceTest` |
| Test method | `action_condition_result` | `contribute_amountExceedsRemaining_throws` |

**Repository method names** (same everywhere): `findById`, `findAllByXxx`, `existsByXxx`, `insert`, `update`, `deleteById`.

**Service method names** use business words, not SQL words: `contribute()`, `acceptFriendRequest()`, `markItemBought()`. Don't write `insertContribution()`.

### JavaFX

| Thing | Rule | Example |
|---|---|---|
| FXML file | `<Screen>View.fxml`, same folder path as its controller | `WishlistView.fxml` ↔ `WishlistController` |
| `fx:id` | camelCase + control type | `emailField`, `loginButton`, `friendsListView`, `errorLabel` |
| Event handler | `on<Control><Event>` | `onLoginButtonClicked`, `onSearchFieldChanged` |
| CSS class | kebab-case | `.primary-button`, `.wish-card`, `.progress-bar-funded` |
| CSS files | `theme.css` (shared colors/fonts) + optional `<feature>.css` | `chat.css` |

### Protocol (`MessageType` enum)

- Requests: `<FEATURE>_<ACTION>`, for example `AUTH_LOGIN`, `FRIENDS_SEND_REQUEST`, `WISHLIST_ADD_ITEM`, `CONTRIBUTION_CREATE`.
- Server push events: `EVENT_<WHAT_HAPPENED>` in past tense, for example `EVENT_FRIEND_REQUEST_RECEIVED`, `EVENT_CHAT_MESSAGE_RECEIVED`, `EVENT_GIFT_COMPLETED`, `EVENT_ITEM_BOUGHT`.
- Every request has a `requestId`. Its response echoes the same `requestId`. Push events have no `requestId`.

### Database (Derby)

| Thing | Rule | Example |
|---|---|---|
| Table | UPPER_SNAKE, **plural** | `USERS`, `WISH_ITEMS`, `CATALOG_ITEMS`, `FRIENDSHIPS`, `CONTRIBUTIONS`, `CHAT_ROOMS` |
| Column | UPPER_SNAKE | `FULL_NAME`, `CREATED_AT` |
| Primary key | `ID` (`INTEGER GENERATED ALWAYS AS IDENTITY`) | `ID` |
| Foreign key column | `<SINGULAR_TABLE>_ID` | `OWNER_ID` (role name when clearer), `WISH_ITEM_ID` |
| Constraint | `PK_`, `FK_`, `UQ_`, `CK_` + table + column | `FK_CONTRIBUTIONS_WISH_ITEM`, `UQ_USERS_EMAIL` |
| Index | `IDX_<TABLE>_<COLUMNS>` | `IDX_WISH_ITEMS_OWNER` |
| Status columns | `VARCHAR` + `CHECK`, matching a Java enum | `STATUS IN ('PENDING','ACCEPTED','DECLINED')` |
| Money | `DECIMAL(10,2)` (Java `BigDecimal`) | `PRICE`, `AMOUNT` |
| Timestamps | `CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP` | |

Never name anything `USER`, `ORDER`, `GROUP` or `VALUE`, because these are reserved words in Derby.

### Git

- Branches: `feature/<feature>-<short-desc>`, `fix/<desc>`, `docs/<desc>`. Example: `feature/chat-secret-room`.
- Commits: `<type>(<feature>): <what> [T-<trello#>]`. Types: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`.
  Example: `feat(contribution): block over-contribution [T-23]`
- One PR = one Trello card. Merge to `main` or `develop` only when CI and `team-review` are green. Never push to them directly. GitHub can't enforce this on our plan, so each of us does.
- Reviewers are requested automatically: M1 and M2 review each other, M3 and M4 review each other. An approval from any other teammate also counts. A new commit needs a new approval.

---

## 4. Design patterns we use (and where)

Use only these. Don't add a pattern just because a tutorial had it.

| Pattern | Where | Why |
|---|---|---|
| **Layered + feature-first** | everywhere | Each person owns a vertical slice |
| **MVC-ish with State** (FXML = View, `XxxController`, `XxxState`) | client presentation | Controller stays thin and the UI binds to the state |
| **Observer** | JavaFX properties in `XxxState`; client `EventBus` for server push events | Notifications and chat update screens without polling |
| **Repository** | server `data/` | All SQL lives in one place per table and is easy to find and test |
| **DTO + Mapper** | `common` payloads ↔ models; `ResultSet` → model inside repositories | Wire format and DB rows never leak into the UI |
| **Command / Dispatcher** | server `RequestDispatcher`: `Map<MessageType, RequestHandler>` | Avoids one 500-line `switch`; each feature registers its own handlers |
| **Composition root** (`AppContext`) | client and server startup | One place creates services and passes them in. No `static` service calls scattered around |
| **Thread-per-client + registry** | server `ClientHandler`, `SessionRegistry` (`ConcurrentHashMap<userId, ClientHandler>`) | Simple and enough for 4–5 clients; the registry lets the server push to online users |
| **Transaction script** | server services wrap multi-step writes in `TransactionRunner` | Contribution + completion check + notifications either all happen or none do |

**Singletons:** only `ServerConnection` (client), `Database` and `SessionRegistry` (server), and even these are created by `AppContext`. Don't use them as global `static` instances.

---

## 5. One feature end to end (copy this shape)

Example: a user contributes 200 EGP to a friend's item.

**Client**
1. `ContributeView.fxml` → button `fx:id="contributeButton"` → `onContributeButtonClicked()`
2. `ContributeController` reads `ContributeState.amount`, then calls `contributionService.contribute(itemId, amount)` inside a JavaFX `Task` (never on the UI thread)
3. `ContributionService` (client) builds a `ContributeRequest`, sends it with `ServerConnection`, and waits for the matching `requestId`
4. The result is applied to `ContributeState` with `Platform.runLater`; the UI updates through bindings

**Server**
5. `RequestDispatcher` routes `CONTRIBUTION_CREATE` to `CreateContributionHandler`
6. The handler checks that the session is logged in, then calls `contributionService.contribute(userId, itemId, amount)`
7. `ContributionService` runs one transaction: validate friendship → `WishItemRepository.addToCollected(...)` (fails if the amount is more than what's left) → `ContributionRepository.insert(...)` → if fully funded, mark the item as completed
8. After the transaction commits, the service asks `NotificationService` to push `EVENT_GIFT_COMPLETED` to the contributors who are online through `SessionRegistry`

---

## 6. Deliberate simplifications (2-week project)

- **No client-side repositories.** On the client, the "data source" is the socket, so `XxxService` talks to `ServerConnection` directly. Adding a repository layer would only forward calls.
- **No dependency-injection framework.** `AppContext` passes objects through constructors by hand.
- **Shared models in `common`.** We don't keep separate domain and DTO classes for every entity. Separate DTOs exist only where the wire shape differs from the model (requests and responses).

---

## 7. Code review checklist

- [ ] Code is in the right feature and the right layer folder
- [ ] Names follow §3 (role suffix, `fx:id` type suffix, table/column naming)
- [ ] No `javafx.*` or `java.sql.*` outside the packages §1 allows
- [ ] No network or DB call on the JavaFX thread
- [ ] Every SQL statement uses `PreparedStatement`
- [ ] Money uses `BigDecimal` / `DECIMAL(10,2)`
- [ ] The secret gift chat never reaches the wish-list owner (enforced on the server)
- [ ] CI is green
