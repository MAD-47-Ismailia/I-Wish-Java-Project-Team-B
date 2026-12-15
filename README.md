<div align="center">

# 🎁 i-Wish

**Make your friend's day.**
Build wish lists, add friends, and chip in together on the gifts they really want, without spoiling the surprise.

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-1F6FEB)
![Apache Derby](https://img.shields.io/badge/Apache%20Derby-10.16-6E4C9F)
![Maven](https://img.shields.io/badge/Maven-multi--module-C71A36?logo=apachemaven&logoColor=white)
![Sockets](https://img.shields.io/badge/Network-TCP%20sockets-2EA44F)

ITI Java project · Team B

<img src="docs/images/03-home.png" alt="i-Wish home screen" width="860">

</div>

---

## Contents

- [What is i-Wish?](#what-is-i-wish)
- [Features](#features)
- [Screenshots](#screenshots)
- [How it works](#how-it-works)
- [Getting started](#getting-started)
- [Running a demo over the network](#running-a-demo-over-the-network)
- [Project structure](#project-structure)
- [Database: ERD and mapping](#database-erd-and-mapping)
- [Team](#team)

---

## What is i-Wish?

i-Wish is a desktop **client/server** app. Each user keeps a wish list built from a shared gift catalog. Friends can see each other's lists and **contribute any amount** toward an item. When the price is fully collected, the buyers are notified, one of them uploads a **short video**, and the receiver gets a "you got a gift" notice with the video.

Friends who buy together can plan in a **secret gift chat**. The server makes sure the wish-list owner never sees it.

## Features

| | Feature | What you can do |
|---|---|---|
| 🔐 | **Accounts** | Register, sign in, profile photo and birthday. One active session per account: signing in on a second device signs the first one out. |
| 👥 | **Friends** | Send, accept and decline requests; remove friends; see who is online right now. |
| 📝 | **Wish list** | Add items from the catalog with a priority and a note, edit them, remove them. |
| 🛍️ | **Catalog** | Browse and search gifts by category. The admin manages the catalog from the server window. |
| 💸 | **Contributions** | Put money toward one or more of a friend's items. Over-paying is blocked, even when two friends pay at the same moment. |
| 🤫 | **Secret gift chat** | A group chat per gift for the contributors only. Hidden from the owner on the server side. |
| 💬 | **1-to-1 chat** | Live messages, unread counts, delete messages, chat history saved on the server. |
| 🔔 | **Notifications** | Live notices for friend requests, accepted requests, fully funded gifts, refunds and received gifts. |
| 🎬 | **Gift video** | A buyer uploads an MP4 (up to 20 MB). The receiver is told about the gift once the video arrives and can play it in the app. |
| ↩️ | **Refunds** | If a friendship ends before a gift is bought, contributions are refunded automatically. |
| 🌗 | **Light and dark theme** | Follows the system, or pick one. |
| 🖥️ | **Server admin window** | Admin sign-in, start/stop the server, see connected clients, live log, catalog manager. |

## Screenshots

### Sign in and register

| Sign in | Register |
|---|---|
| ![Sign in](docs/images/01-login.png) | ![Register](docs/images/02-register.png) |

### Wish lists and catalog

| My wish list | Gift catalog |
|---|---|
| ![My wish list](docs/images/04-my-wishlist.png) | ![Gift catalog](docs/images/05-catalog.png) |

| A friend's wish list | Contribute |
|---|---|
| ![Friend's wish list with progress](docs/images/09-friend-wishlist.png) | ![Contribute to several items](docs/images/10-contribute.png) |

### Friends

| Friends | Friend requests | Add a friend |
|---|---|---|
| ![Friends](docs/images/06-friends.png) | ![Friend requests](docs/images/07-friend-requests.png) | ![Add a friend](docs/images/08-add-friend.png) |

### Chats

| Secret gift chat (hidden from the owner) | Direct chat |
|---|---|
| ![Secret gift chat](docs/images/13-secret-chat.png) | ![Direct chat](docs/images/12-direct-chat.png) |

| Chat list | Notifications |
|---|---|
| ![Chat list](docs/images/11-chats.png) | ![Notifications](docs/images/14-notifications.png) |

### Profile and dark theme

| Profile | Dark theme |
|---|---|
| ![Profile](docs/images/15-profile.png) | ![Home in dark theme](docs/images/16-home-dark.png) |

### Server window

| Admin sign-in | Dashboard | Catalog admin |
|---|---|---|
| ![Server admin sign-in](docs/images/server-01-login.png) | ![Server dashboard](docs/images/server-02-dashboard.png) | ![Catalog admin](docs/images/server-03-catalog.png) |

## How it works

```mermaid
flowchart LR
    subgraph Clients["Client machines (JavaFX)"]
        C1["i-Wish client"]
        C2["i-Wish client"]
        C3["i-Wish client"]
    end
    subgraph Server["Server machine"]
        S["i-Wish server<br/>thread per client<br/>request dispatcher"]
        DB[("Apache Derby<br/>embedded")]
    end
    C1 <-- "TCP: requests and responses<br/>+ live events" --> S
    C2 <--> S
    C3 <--> S
    S --> DB
```

- **Only the server talks to the database.** Clients send requests over TCP and get responses back.
- **One thread per client.** A session registry knows who is online, so the server can push live events: new messages, notifications, friend changes and online status.
- **Every message is one length-prefixed frame** with a Java-serialized object inside. Each frame is read with a class allow-list, so a client can't send unexpected classes.
- **Money is `BigDecimal` / `DECIMAL(10,2)`.** A contribution is a guarded `UPDATE ... WHERE collected + ? <= price`, so two friends paying at once can never over-fund an item.
- **The secret gift chat is enforced in the server's queries and handlers,** not just hidden in the UI.
- **Code is organised by feature, then by layer.** Each feature (`auth`, `friends`, `wishlist`, `contribution`, `chat`, `notification`, `video`) has its own presentation, application, domain and data packages.

## Getting started

### Requirements

- **JDK 17**
- **Maven 3.8+** (or the Maven bundled with NetBeans)
- Windows, macOS or Linux. JavaFX is pulled in by Maven for the OS you build on.

### Build

```bash
mvn -f I-Wish/pom.xml clean package
```

This runs all the tests and produces two runnable JARs:

| JAR | Path |
|---|---|
| Server | `I-Wish/Server/target/iwish-server.jar` |
| Client | `I-Wish/Client/target/iwish-client.jar` |

> The JARs contain JavaFX for the OS that built them. Build on the same OS you'll run on (e.g. Windows for the demo machines).

### 1. Start the server

The server reads the admin account from `admin.properties` in the folder you start it from. A ready one is in `I-Wish/Server/`:

```properties
admin.fullName=...
admin.email=...
admin.password=...
```

```bash
cd I-Wish/Server
java -jar target/iwish-server.jar
```

Sign in with the admin email and password, then press **Start Server**. The dashboard shows the LAN address and port (default **5005**) that clients should connect to. The database is created on first run in `data/iwish-db`, and the gift catalog is seeded.

### 2. Start a client

```bash
java -jar I-Wish/Client/target/iwish-client.jar --server=127.0.0.1:5005
```

Options:

| Option | Meaning |
|---|---|
| `--server=HOST:PORT` | Server address. Default `localhost:5005`. |
| `--theme=light\|dark\|system` | Colour theme. |
| `--animations=on\|off` | Screen animations. |

The client also reads `client.properties` next to the JAR (`host`, `port`, `theme`, `animations`). Set the server address there once and you can just double-click the JAR.

### Open in NetBeans

**File → Open Project** → select the `I-Wish` folder. It's a Maven project with three modules: `Common`, `Server` and `Client`. Run `Server`, then run `Client`.

### Run the tests

```bash
mvn -f I-Wish/pom.xml verify
```

CI (GitHub Actions) runs the same build and all tests on every push and pull request to `develop` and `main`.

## Running a demo over the network

1. On the server machine, start the server and note the **LAN address** shown on the dashboard, e.g. `192.168.1.20:5005`.
2. Allow Java through that machine's firewall for the port.
3. On each client machine, run:
   ```bash
   java -jar iwish-client.jar --server=192.168.1.20:5005
   ```
4. Register a few users, add each other as friends, and try it out: build wish lists, contribute, chat in the secret gift chat, fund a gift and send the video.

## Project structure

```
I-Wish/
├── pom.xml                  parent Maven project
├── Common/                  shared models + protocol (MessageType, Request, Response, Event)
├── Server/
│   ├── admin.properties     admin account used on first start
│   └── src/main/java/iwish/server/
│       ├── ServerLauncher.java, ServerApp.java, ServerConfig.java
│       ├── core/            net (sockets, sessions, dispatcher), db (Derby, transactions), ui (admin window)
│       └── features/        auth, friends, wishlist, contribution, chat, notification, video
└── Client/
    └── src/main/java/iwish/client/
        ├── Launcher.java, ClientApp.java
        ├── core/            network, navigation, events, shared UI
        └── features/        auth, friends, wishlist, contribution, chat, notification, video, profile
```

## Database: ERD and mapping

<img width="2200" height="1519" alt="iWish_ERD_updated" src="https://github.com/user-attachments/assets/659a66a6-a9ae-42c4-8fdf-b40dc02da672" />

PK = primary key, FK = foreign key, UQ = unique, NULL = optional.

```
users(user_id PK, username UQ, email UQ, password_hash, full_name, birth_date, avatar_url,
      role, is_active, created_at, updated_at, deleted_at)

categories(category_id PK, name UQ, description)

products(product_id PK, category_id FK->categories, name, description, price, image_url,
         source, external_id, is_active, created_at, updated_at)
         UQ(source, external_id)

wish_items(wish_item_id PK, owner_id FK->users, product_id FK->products, target_price,
           priority, note, status, created_at, updated_at, active_flag)
           UQ(owner_id, product_id, active_flag)

friendships(friendship_id PK, user_low_id FK->users, user_high_id FK->users,
            requester_id FK->users, status, created_at)
            UQ(user_low_id, user_high_id)

contributions(contribution_id PK, wish_item_id FK->wish_items ON DELETE CASCADE,
              contributor_id FK->users, amount, created_at)

gift_completions(completion_id PK, wish_item_id FK->wish_items UQ ON DELETE CASCADE,
                 completed_at)

gift_videos(video_id PK, completion_id FK->gift_completions UQ, uploaded_by FK->users,
            file_path, size_bytes, created_at)

notifications(notification_id PK, recipient_id FK->users, type,
              friendship_id FK->friendships NULL ON DELETE CASCADE,
              completion_id FK->gift_completions NULL ON DELETE SET NULL,
              message, is_read, read_at, created_at)

chat_rooms(chat_room_id PK, type, user_low_id FK->users NULL, user_high_id FK->users NULL,
           wish_item_id FK->wish_items UQ NULL, created_by FK->users, created_at)
           UQ(user_low_id, user_high_id)

chat_room_members(chat_room_id PK FK->chat_rooms, user_id PK FK->users,
                  joined_at, left_at, last_read_at, cleared_before_message_id)

messages(message_id PK, chat_room_id FK->chat_rooms, sender_id FK->users,
         body, sent_at, deleted_at)
```

## Team

| Member | GitHub |
|---|---|
| **Mariam Farouk** (team lead) | [@mariamfarouk555](https://github.com/mariamfarouk555) |
| **Abdelrahman Alfawakhry** | [@AlfawakhryDev](https://github.com/AlfawakhryDev) |
| **Eslam Fathi** | [@Eslam-Fathi](https://github.com/Eslam-Fathi) |
| **Nada Amr** | [@nadaaamrrr](https://github.com/nadaaamrrr) |

Every member built features end to end: UI, client logic, server logic and database.

<div align="center">

Made with ❤️ by Team B · ITI

</div>
