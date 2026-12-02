# i-Wish: UML

Design only. Names follow [CONVENTIONS](CONVENTIONS.md). Message sequences are in [PROTOCOL](PROTOCOL.md) section 8.

## Packages and layers

```mermaid
flowchart LR
    subgraph client
        CP[features presentation] --> CA[features application]
        CA --> CN[core network]
        CN --> CE[core event]
        CE -. events .-> CP
    end
    subgraph common
        PR[protocol and models]
    end
    subgraph server
        SN[core net] --> SH[features handler]
        SH --> SA[features application]
        SA --> SD[features data]
        SD --> DB[core db]
    end
    CN <-->|TCP frames| SN
    CN --> PR
    SN --> PR
    DB --> DERBY[(Derby)]
    SD --> FILES[(chats, uploads)]
```

## Server classes (contribution slice)

```mermaid
classDiagram
    class RequestHandler {
        <<interface>>
        +handle(Request, ClientHandler) Response
    }
    class RequestDispatcher {
        -Map handlers
        +register(MessageType, RequestHandler)
        +dispatch(Request, ClientHandler) Response
    }
    class ClientHandler {
        +run()
        +send(Event)
        +close()
    }
    class SessionRegistry {
        +add(userId, ClientHandler)
        +remove(userId, ClientHandler)
        +push(userId, Event)
    }
    class TransactionRunner {
        +inTransaction(work)
    }
    class CreateContributionHandler
    class ContributionService {
        +contribute(userId, ownerId, lines)
    }
    class ContributionRepository
    class FriendsService {
        +requireFriends(userId, otherId)
    }
    class FriendshipRepository
    class WishlistService {
        +addToCollected(itemId, userId, amount)
    }
    class WishItemRepository
    class NotificationService {
        +saveGiftCompleted(itemId)
        +push(notifications)
    }
    class Database
    RequestHandler <|.. CreateContributionHandler
    RequestDispatcher o-- RequestHandler
    ClientHandler --> RequestDispatcher
    CreateContributionHandler --> ContributionService
    ContributionService --> TransactionRunner
    ContributionService --> ContributionRepository
    ContributionService --> FriendsService
    FriendsService --> FriendshipRepository
    FriendshipRepository --> Database
    ContributionService --> WishlistService
    ContributionService --> NotificationService
    WishlistService --> WishItemRepository
    NotificationService --> SessionRegistry
    TransactionRunner --> Database
    ContributionRepository --> Database
    WishItemRepository --> Database
```

`TransactionRunner` keeps the current connection in a `ThreadLocal` that repositories use. That way several features share one transaction, and services never import `java.sql`.

## Contribute, inside the code

```mermaid
sequenceDiagram
    actor U as Buyer
    participant CC as ContributeController
    participant CS as ContributionService client
    participant H as CreateContributionHandler
    participant SS as ContributionService server
    participant F as FriendsService
    participant W as WishlistService
    participant N as NotificationService
    U->>CC: clicks Contribute
    CC->>CS: contribute in a Task
    CS->>H: CONTRIBUTION_CREATE
    H->>SS: contribute(session user, owner, lines)
    Note over SS: transaction begins
    SS->>F: requireFriends, locks the friendship row
    loop each line, ascending item id
        SS->>W: addToCollected, guarded UPDATE
        SS->>SS: insert contribution
    end
    opt item fully funded
        SS->>N: saveGiftCompleted
    end
    Note over SS: commit
    SS->>N: push to online contributors
    H-->>CS: ContributeResponse
    CS-->>CC: items
    CC-->>U: progress bar updates
```

## Wish item states

```mermaid
stateDiagram-v2
    [*] --> OPEN: owner adds item
    OPEN --> OPEN: partial contribution
    OPEN --> [*]: owner deletes, no contributions
    OPEN --> FUNDED: collected equals price
    FUNDED --> BOUGHT: video accepted
    BOUGHT --> [*]
```

## Friendship states

```mermaid
stateDiagram-v2
    [*] --> PENDING: request
    PENDING --> ACCEPTED: recipient accepts
    PENDING --> DECLINED: recipient declines
    DECLINED --> PENDING: requested again
    ACCEPTED --> [*]: removed
```
