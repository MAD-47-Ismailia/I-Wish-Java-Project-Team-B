# i-Wish: Client-Server Protocol

Implements [PRD](PRD.md). Decisions D10, D19, D20. Change this file by PR before changing a message in code.

## 1. Transport

TCP, default port 5005. Each message is one **frame**: a 4-byte big-endian length (`DataOutputStream.writeInt`), then that many bytes holding one serialized object.

Each frame uses a **new** `ObjectOutputStream` over a byte array. This is deliberate. One long-lived object stream per socket can deadlock when both sides open their input first, resends stale cached objects, and can't recover from a bad message. Frames avoid all three.

Rules:
1. Reject a length below 1 or above 1,048,576 **before** allocating, and close the connection.
2. Set this filter before reading any object, on both sides:
   `maxdepth=10;maxbytes=1048576;maxarray=65536;iwish.common.**;java.lang.*;java.math.*;java.time.*;java.util.*;!*`
3. Payloads are Java **records** in `iwish.common` that implement `Serializable`. Money is `BigDecimal`, time is `Instant`, lists are `List`.
4. Writing a frame is `synchronized` per connection, because responses and events come from different threads.
5. All machines run the same release. Different builds are not supported.
6. Passwords, tokens and file paths are never in a response.

| Envelope | Fields |
|---|---|
| `Request` | `MessageType type`, `String requestId` (UUID), `Serializable payload` (or null) |
| `Response` | `MessageType type`, `String requestId`, `ErrorCode error` (null means success), `String message`, `Serializable payload` |
| `Event` | `MessageType type`, `Serializable payload`, no request ID |

The client waits up to 10 s for a response, then shows an error. It must not resend `CONTRIBUTION_CREATE` automatically: the payment may have gone through.

## 2. Session rules

- Only `SYSTEM_PING`, `AUTH_REGISTER` and `AUTH_LOGIN` work without a session. Anything else answers `NOT_AUTHENTICATED`.
- The acting user is always the session's user. No request carries "my user ID".
- A second sign-in replaces the first, which receives `EVENT_SESSION_REPLACED` and is closed.
- When a connection ends, the server removes that handler from `SessionRegistry` **only if it is still the registered one** (`remove(userId, handler)`).
- Events go only to online users. Anything that must not be lost is saved first, and clients load it after sign-in.

## 3. Shared models

| Record | Fields |
|---|---|
| `User` | `int id, String fullName, String email` (never the hash) |
| `Friend` | `User user, boolean online` |
| `FriendRequestDto` | `int friendshipId, User from, Instant createdAt` |
| `CatalogItem` | `int id, String name, String description, String category, BigDecimal price` |
| `MyWishItem` | `int id, CatalogItem item, BigDecimal price, String note, boolean bought, List<User> boughtBy` |
| `WishItem` | `int id, int ownerId, CatalogItem item, BigDecimal price, BigDecimal collected, WishItemStatus status, String note` |
| `ChatMessage` | `int roomId, int seq, User sender, String text, Instant sentAt` |
| `Notification` | `int id, NotificationType type, int wishItemId, String itemName, User owner, List<User> contributors, boolean read, boolean needsVideo, Integer videoId, Instant createdAt` |

`MyWishItem` is a separate record so that the owner's copy can't contain collected amounts. `boughtBy` is empty until the item is BOUGHT. In `Notification`, `videoId` is set only on `ITEM_BOUGHT`, and `needsVideo` only on `GIFT_COMPLETED` while the item is FUNDED.

## 4. Requests (client to server)

Every request can also answer `NOT_AUTHENTICATED` (except the three above), `VALIDATION_FAILED` or `SERVER_ERROR`.

| Type | Request payload | Response payload | Errors | Story |
|---|---|---|---|---|
| `SYSTEM_PING` | none | none | | US-SRV-4 |
| `AUTH_REGISTER` | `RegisterRequest(fullName, email, password)` | `User` | `EMAIL_TAKEN` | US-AUTH-1 |
| `AUTH_LOGIN` | `LoginRequest(email, password)` | `User` | `INVALID_CREDENTIALS` | US-AUTH-2 |
| `AUTH_LOGOUT` | none | none | | US-AUTH-3 |
| `FRIENDS_LIST` | none | `FriendListResponse(List<Friend>)` | | US-FRND-4 |
| `FRIENDS_LIST_REQUESTS` | none | `FriendRequestListResponse(List<FriendRequestDto>)` | | US-FRND-2 |
| `FRIENDS_SEND_REQUEST` | `SendFriendRequest(email)` | none | `NOT_FOUND`, `ALREADY_EXISTS` | US-FRND-1 |
| `FRIENDS_ACCEPT` | `AnswerFriendRequest(friendshipId)` | `Friend` | `NOT_FOUND` | US-FRND-2 |
| `FRIENDS_DECLINE` | `AnswerFriendRequest(friendshipId)` | none | `NOT_FOUND` | US-FRND-2 |
| `FRIENDS_REMOVE` | `RemoveFriendRequest(userId)` | none | `NOT_FRIENDS` | US-FRND-3 |
| `WISHLIST_LIST_CATALOG` | none | `CatalogListResponse(List<CatalogItem>)` (active only) | | US-WISH-1 |
| `WISHLIST_LIST_MINE` | none | `MyWishlistResponse(List<MyWishItem>)` | | US-WISH-5 |
| `WISHLIST_ADD_ITEM` | `AddWishItemRequest(catalogItemId, note)` | `MyWishItem` | `NOT_FOUND`, `ALREADY_EXISTS` | US-WISH-1 |
| `WISHLIST_UPDATE_ITEM` | `UpdateWishItemRequest(wishItemId, note)` | `MyWishItem` | `NOT_FOUND`, `ITEM_LOCKED` | US-WISH-2 |
| `WISHLIST_DELETE_ITEM` | `DeleteWishItemRequest(wishItemId)` | none | `NOT_FOUND`, `ITEM_LOCKED` | US-WISH-3 |
| `WISHLIST_CLEAR` | none | `ClearWishlistResponse(deleted, kept)` | | US-WISH-4 |
| `WISHLIST_LIST_FRIEND` | `FriendWishlistRequest(userId)` | `FriendWishlistResponse(List<WishItem>)` | `NOT_FRIENDS` | US-WISH-6 |
| `CONTRIBUTION_CREATE` | `ContributeRequest(ownerId, List<ContributionLine(wishItemId, amount)>)`, 1-20 distinct items | `ContributeResponse(List<WishItem>)` | `NOT_FRIENDS`, `NOT_FOUND`, `ITEM_NOT_OPEN`, `AMOUNT_EXCEEDS_REMAINING` | US-CONT-1 |
| `CHAT_OPEN_DIRECT` | `OpenDirectChatRequest(userId)` | `ChatRoom(roomId, type, members)` | `NOT_FRIENDS` | US-CHAT-1 |
| `CHAT_JOIN_SECRET` | `JoinSecretChatRequest(wishItemId)` | `ChatRoom` | `NOT_FOUND` | US-CHAT-2 |
| `CHAT_LIST_MESSAGES` | `ListMessagesRequest(roomId, beforeSeq)`, newest first, 100 per page | `MessageListResponse(List<ChatMessage>, hasMore)` | `NOT_FOUND` | US-CHAT-4 |
| `CHAT_SEND_MESSAGE` | `SendMessageRequest(roomId, text)` | `ChatMessage` | `NOT_FOUND` | US-CHAT-1 |
| `NOTIFICATION_LIST` | none | `NotificationListResponse(List<Notification>)` | | US-NOTF-2 |
| `NOTIFICATION_MARK_READ` | `MarkReadRequest(notificationId)` | none | `NOT_FOUND` | US-NOTF-2 |
| `VIDEO_START` | `StartVideoRequest(wishItemId, sizeBytes)` | `StartVideoResponse(uploadId)` | `NOT_FOUND`, `ITEM_NOT_FUNDED`, `VIDEO_TOO_LARGE` | US-VID-1 |
| `VIDEO_CHUNK` | `VideoChunkRequest(uploadId, index, byte[] data)` | none | `UPLOAD_INVALID` | US-VID-1 |
| `VIDEO_FINISH` | `FinishVideoRequest(uploadId)` | none | `UPLOAD_INVALID`, `VIDEO_ALREADY_SENT` | US-VID-1 |
| `VIDEO_DOWNLOAD` | `DownloadVideoRequest(videoId, index)` | `VideoChunkResponse(data, last)` | `NOT_FOUND` | US-VID-2 |

Catalog administration (US-WISH-7) and start/stop (US-SRV-1) happen inside the server process, so they have no messages. A friend request to yourself, a bad amount and similar input errors answer `VALIDATION_FAILED`.

## 5. Events (server to client)

| Type | Payload | Sent to | Story |
|---|---|---|---|
| `EVENT_FRIEND_REQUEST_RECEIVED` | `FriendRequestDto` | the recipient | US-FRND-1 |
| `EVENT_FRIENDS_CHANGED` | none, client reloads its list | both users on accept, the other user on remove, online friends on sign-in and sign-out | US-FRND-2 |
| `EVENT_CHAT_MESSAGE_RECEIVED` | `ChatMessage` | the other participant, or members who pass the secret check | US-CHAT-1 |
| `EVENT_GIFT_COMPLETED` | `Notification` | each contributor | US-NOTF-1 |
| `EVENT_ITEM_BOUGHT` | `Notification` | the owner | US-VID-2 |
| `EVENT_SESSION_REPLACED` | none | the old session | US-AUTH-2 |

## 6. Error codes

| Code | Meaning |
|---|---|
| `NOT_AUTHENTICATED` | No session |
| `VALIDATION_FAILED` | Missing, malformed or out-of-range input |
| `EMAIL_TAKEN` | Email already registered |
| `INVALID_CREDENTIALS` | Wrong email or password |
| `NOT_FOUND` | Does not exist, **or the caller may not know that it exists** |
| `NOT_FRIENDS` | No accepted friendship |
| `ALREADY_EXISTS` | Duplicate request, friend or wish item |
| `ITEM_LOCKED` | Can't be changed or deleted any more |
| `ITEM_NOT_OPEN` | Already fully funded or bought |
| `AMOUNT_EXCEEDS_REMAINING` | More than what is left |
| `ITEM_NOT_FUNDED` | Video sent for an item not waiting for one |
| `VIDEO_TOO_LARGE` | Above 20 MB |
| `UPLOAD_INVALID` | Unknown upload, wrong chunk order, wrong size, or not an MP4 |
| `VIDEO_ALREADY_SENT` | Another contributor's video was accepted first |
| `SERVER_ERROR` | Unexpected failure. Details are logged on the server only |

## 7. Video transfer

1. Max 20 MB (20,971,520 bytes), chunks of 65,536 bytes, in order from 0. The client waits for each response before the next chunk.
2. An upload belongs to one connection and user, writes to a temporary file, and is deleted on disconnect. One upload per user at a time.
3. On finish the server checks the exact size and that bytes 4-7 are `ftyp`, then renames the file to a server-made UUID. Names from the client are never used.
4. In one transaction: `UPDATE WISH_ITEMS SET STATUS = 'BOUGHT' WHERE ID = ? AND STATUS = 'FUNDED'` (0 rows means `VIDEO_ALREADY_SENT`, delete the file), insert `GIFT_VIDEOS`, insert the owner's notification. Push after commit.
5. Only the owner and contributors of that item may download.

## 8. Sequences

Login:
```mermaid
sequenceDiagram
    participant C as Client
    participant S as Server
    C->>S: AUTH_LOGIN
    S-->>C: Response User
    C->>S: FRIENDS_LIST, FRIENDS_LIST_REQUESTS, NOTIFICATION_LIST
    S-->>C: saved data, including anything missed offline
```

Friend request:
```mermaid
sequenceDiagram
    participant A as Mona
    participant S as Server
    participant B as Youssef
    A->>S: FRIENDS_SEND_REQUEST
    S-->>A: Response OK
    S-)B: EVENT_FRIEND_REQUEST_RECEIVED
    B->>S: FRIENDS_ACCEPT
    S-->>B: Response Friend
    S-)A: EVENT_FRIENDS_CHANGED
    S-)B: EVENT_FRIENDS_CHANGED
```

Contribute until bought:
```mermaid
sequenceDiagram
    participant K as Karim (buyer)
    participant S as Server
    participant L as Salma (buyer)
    participant M as Mona (owner)
    K->>S: CONTRIBUTION_CREATE last 100.00
    Note over S: one transaction, then commit
    S-->>K: Response items, FUNDED
    S-)K: EVENT_GIFT_COMPLETED
    S-)L: EVENT_GIFT_COMPLETED
    K->>S: VIDEO_START
    loop each 64 KB
        K->>S: VIDEO_CHUNK
    end
    K->>S: VIDEO_FINISH
    Note over S: BOUGHT, video and notice saved
    S-->>K: Response OK
    S-)M: EVENT_ITEM_BOUGHT
    M->>S: VIDEO_DOWNLOAD
```

Secret chat:
```mermaid
sequenceDiagram
    participant K as Karim (friend)
    participant S as Server
    participant L as Salma (friend)
    participant M as Mona (owner)
    K->>S: CHAT_JOIN_SECRET
    S-->>K: Response ChatRoom
    K->>S: CHAT_SEND_MESSAGE
    Note over S: secret check per recipient
    S-->>K: Response ChatMessage
    S-)L: EVENT_CHAT_MESSAGE_RECEIVED
    M->>S: CHAT_LIST_MESSAGES guessed room
    S-->>M: NOT_FOUND
```
