# I-Wish-Java-Project-Team-B

Desktop wish-list app: add friends, share wish lists, chip in together to buy gifts, coordinate in a secret gift chat.
JavaFX · Apache Derby · Java 17 · ITI JETS Mobile Lab project.

## Team
| Name | Features owned |
|---|---|
| Mariam (leader) | Server core, auth |
| Abdelrahman | Friends, contribution and gift completion |
| Eslam | Wish lists, server catalog, gift video |
| Nada | Direct and secret chat, notices, theme |

## Requirements
- JDK 17
- Maven 3.9+ (or open in NetBeans, which has Maven built in)

## Build
```bash
mvn -B package
```
JARs: `server/target/iwish-server.jar`, `client/target/iwish-client.jar` (or download them from the latest GitHub Release).

## Run
1. **Server** (one machine): `java -jar iwish-server.jar` → press **Start**. Note the machine's LAN IP.
   Allow Java through the firewall on port **5005**.
2. **Clients** (any machine on the same network):
   `java -Diwish.server=<server-ip>:5005 -jar iwish-client.jar`

## How to use
_(fill in: register, add friends, build wish list, contribute, chat, notifications)_

## Docs
- `docs/PROJECT_SPEC.md`: requirements
- `docs/PRD.md`: product requirements
- `docs/PROTOCOL.md`: client↔server messages
- `docs/DATA_MODEL.md`: database
- `docs/SRS.md`: numbered requirements
- `docs/UML.md`, `docs/WIREFRAMES.md`, `docs/diagrams/`: design
- `docs/PHASES.md`, `docs/TRELLO_CARDS.csv`: schedule and tasks
- `docs/CONVENTIONS.md`: how we write code
