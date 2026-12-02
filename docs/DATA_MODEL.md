# i-Wish: Data Model

Source of truth: `server/src/main/resources/db/schema.sql` (seed data in `seed.sql`).
**Editable ERD: [diagrams/ERD.drawio](diagrams/ERD.drawio)** (open with draw.io or app.diagrams.net).

![ERD](diagrams/ERD.png)

## Tables

| Table | One row is | Key rules | Owner |
|---|---|---|---|
| `USERS` | An account | Email is lower-case and unique. Hash format `pbkdf2-sha256:<iterations>:<salt>:<hash>`, Base64 parts | M1 |
| `FRIENDSHIPS` | A pair of users | Smaller ID in `USER_LOW_ID`, so A-B and B-A can't both exist. `REQUESTER_ID` must be one of the pair. Removing a friend deletes the row. Re-requesting after a decline updates it | M2 |
| `CATALOG_ITEMS` | Something that can be wished for | Price above 0. Deactivate, never delete | M3 |
| `WISH_ITEMS` | One item on one list | Price copied from the catalog. `OPEN` only while collected is below price. `FUNDED` or `BOUGHT` only when equal | M3 |
| `CONTRIBUTIONS` | One payment | Amount above 0. Its foreign key stops deleting a paid item | M2 |
| `GIFT_VIDEOS` | The video of a bought item | One per item, at most 20 MB. Bytes are in `uploads/` | M3 |
| `CHAT_ROOMS` | A conversation | `DIRECT` has a user pair, `GIFT_SECRET` has a wish item, never both | M4 |
| `CHAT_ROOM_MEMBERS` | A user who joined a secret room | Once per user. `DIRECT` rooms don't use it | M4 |
| `NOTIFICATIONS` | A saved notice | At most one per user, item and type | M4 |

There is no WISH_LISTS table: a user has exactly one list, which is their rows in `WISH_ITEMS`. Contributor names of a bought gift come from `CONTRIBUTIONS`.

Derby creates an index for every primary key, unique constraint and foreign key, so there is no separate `CREATE INDEX`.

`FRIENDSHIPS.USER_LOW_ID`, `REQUESTER_ID` and similar use role names, as CONVENTIONS section 3 allows.

## Files on the server

- `chats/room-<id>.log`: UTF-8, one line per message: `seq TAB epochMillis TAB senderId TAB base64(text)`. Base64 keeps line breaks and Arabic safe. One lock per room, append only. A bad line is skipped when loading.
- `uploads/<uuid>.mp4`: gift videos.

When an unpaid item is deleted, its secret room rows cascade and `ChatService` deletes the file after commit.

## Key queries

All were run against Derby 10.16.

**Guarded contribution.** Run per line, in ascending item ID order so two buyers can't deadlock, inside one transaction. Zero rows updated means refuse and roll back.
```sql
UPDATE WISH_ITEMS
SET COLLECTED = COLLECTED + ?,
    STATUS = CASE WHEN COLLECTED + ? = PRICE THEN 'FUNDED' ELSE 'OPEN' END
WHERE ID = ? AND STATUS = 'OPEN' AND OWNER_ID <> ? AND COLLECTED + ? <= PRICE
```
Parameters: amount, amount, item, contributor, amount. Check the friendship and that the item belongs to `ownerId` in the same transaction.

- Refuse more than 2 decimals in Java **before** this query. Derby silently cuts them off, so 0.019 is saved as 0.01.
- On zero rows, read the item in the same transaction to choose the error: `NOT_FOUND`, `ITEM_NOT_OPEN` or `AMOUNT_EXCEEDS_REMAINING` (the message says how much is left).
- Then roll back at once. The refused transaction keeps its lock on the item until it ends, and other readers wait.

**Friendship check inside a payment.** A plain `SELECT` lets the friend be removed before the payment commits. This one makes the removal wait.
```sql
SELECT ID FROM FRIENDSHIPS
WHERE USER_LOW_ID = ? AND USER_HIGH_ID = ? AND STATUS = 'ACCEPTED'
FOR UPDATE WITH RS
```
Parameters: smaller user ID, larger user ID. No row means `NOT_FRIENDS`.

**Secret chat access.** Run for every read, send and push recipient. Anything but 1 means `NOT_FOUND`.
```sql
SELECT COUNT(*)
FROM CHAT_ROOMS R
JOIN CHAT_ROOM_MEMBERS M ON M.CHAT_ROOM_ID = R.ID
JOIN WISH_ITEMS W ON W.ID = R.WISH_ITEM_ID
JOIN FRIENDSHIPS F ON F.STATUS = 'ACCEPTED'
  AND ((F.USER_LOW_ID = M.USER_ID AND F.USER_HIGH_ID = W.OWNER_ID)
    OR (F.USER_HIGH_ID = M.USER_ID AND F.USER_LOW_ID = W.OWNER_ID))
WHERE R.ID = ? AND M.USER_ID = ? AND W.OWNER_ID <> M.USER_ID
```

**What the database can't enforce**, so services must: only the recipient accepts or declines a request, only friends contribute, `COLLECTED` equals the sum of the item's contributions (update both in one transaction), the owner never joins their secret room, no duplicate unbought item per owner, a video's uploader is a contributor.

## Mermaid version

```mermaid
erDiagram
    USERS |o--o{ CHAT_ROOMS : USER_HIGH_ID
    USERS |o--o{ CHAT_ROOMS : USER_LOW_ID
    WISH_ITEMS |o--o| CHAT_ROOMS : WISH_ITEM_ID
    CHAT_ROOMS ||--o{ CHAT_ROOM_MEMBERS : CHAT_ROOM_ID
    USERS ||--o{ CHAT_ROOM_MEMBERS : USER_ID
    USERS ||--o{ CONTRIBUTIONS : CONTRIBUTOR_ID
    WISH_ITEMS ||--o{ CONTRIBUTIONS : WISH_ITEM_ID
    USERS ||--o{ FRIENDSHIPS : REQUESTER_ID
    USERS ||--o{ FRIENDSHIPS : USER_HIGH_ID
    USERS ||--o{ FRIENDSHIPS : USER_LOW_ID
    USERS ||--o{ GIFT_VIDEOS : UPLOADER_ID
    WISH_ITEMS ||--o| GIFT_VIDEOS : WISH_ITEM_ID
    USERS ||--o{ NOTIFICATIONS : USER_ID
    WISH_ITEMS ||--o{ NOTIFICATIONS : WISH_ITEM_ID
    CATALOG_ITEMS ||--o{ WISH_ITEMS : CATALOG_ITEM_ID
    USERS ||--o{ WISH_ITEMS : OWNER_ID
    CATALOG_ITEMS {
        INTEGER ID PK
        VARCHAR NAME
        VARCHAR DESCRIPTION
        VARCHAR CATEGORY
        DECIMAL PRICE
        BOOLEAN IS_ACTIVE
        TIMESTAMP CREATED_AT
    }
    CHAT_ROOMS {
        INTEGER ID PK
        VARCHAR TYPE
        INTEGER USER_LOW_ID FK
        INTEGER USER_HIGH_ID FK
        INTEGER WISH_ITEM_ID FK
        TIMESTAMP CREATED_AT
    }
    CHAT_ROOM_MEMBERS {
        INTEGER ID PK
        INTEGER CHAT_ROOM_ID FK
        INTEGER USER_ID FK
        TIMESTAMP JOINED_AT
    }
    CONTRIBUTIONS {
        INTEGER ID PK
        INTEGER WISH_ITEM_ID FK
        INTEGER CONTRIBUTOR_ID FK
        DECIMAL AMOUNT
        TIMESTAMP CREATED_AT
    }
    FRIENDSHIPS {
        INTEGER ID PK
        INTEGER USER_LOW_ID FK
        INTEGER USER_HIGH_ID FK
        INTEGER REQUESTER_ID FK
        VARCHAR STATUS
        TIMESTAMP CREATED_AT
    }
    GIFT_VIDEOS {
        INTEGER ID PK
        INTEGER WISH_ITEM_ID FK
        INTEGER UPLOADER_ID FK
        VARCHAR FILE_NAME
        INTEGER SIZE_BYTES
        TIMESTAMP CREATED_AT
    }
    NOTIFICATIONS {
        INTEGER ID PK
        INTEGER USER_ID FK
        INTEGER WISH_ITEM_ID FK
        VARCHAR TYPE
        BOOLEAN IS_READ
        TIMESTAMP CREATED_AT
    }
    USERS {
        INTEGER ID PK
        VARCHAR FULL_NAME
        VARCHAR EMAIL
        VARCHAR PASSWORD_HASH
        TIMESTAMP CREATED_AT
    }
    WISH_ITEMS {
        INTEGER ID PK
        INTEGER OWNER_ID FK
        INTEGER CATALOG_ITEM_ID FK
        DECIMAL PRICE
        DECIMAL COLLECTED
        VARCHAR STATUS
        VARCHAR NOTE
        TIMESTAMP CREATED_AT
    }
```
