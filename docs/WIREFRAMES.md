# i-Wish: GUI wireframes v1.0

Editable file: [diagrams/WIREFRAMES.drawio](diagrams/WIREFRAMES.drawio). The spec names Balsamiq, Adobe XD and Figma, so ask whether draw.io is accepted. If not, redraw these screens in Figma (card T-09 to T-12).

![Wireframes](diagrams/WIREFRAMES.png)

| # | Screen | Feature | Owner | FXML |
|---|---|---|---|---|
| 1 | Login | auth | M1 | `LoginView.fxml` |
| 2 | Register | auth | M1 | `RegisterView.fxml` |
| 3 | Home (friends) | friends | M2 | `FriendsView.fxml` |
| 4 | Add Friend and Requests | friends | M2 | `FriendRequestsView.fxml` |
| 5 | My Wish List | wishlist | M3 | `WishlistView.fxml` |
| 6 | Catalog Picker | wishlist | M3 | `CatalogPickerView.fxml` |
| 7 | Friend's Wish List | wishlist | M3 | `FriendWishlistView.fxml` |
| 8 | Contribute | contribution | M2 | `ContributeView.fxml` |
| 9 | Direct Chat | chat | M4 | `DirectChatView.fxml` |
| 10 | Secret Gift Chat | chat | M4 | `SecretChatView.fxml` |
| 11 | Notifications | notification | M4 | `NotificationsView.fxml` |
| 12 | Gift Completed (send video) | video | M3 | `SendVideoView.fxml` |
| 13 | Gift Received | video | M3 | `GiftReceivedView.fxml` |
| 14 | Server Dashboard | server core | M1 | `ServerDashboardView.fxml` |
| 15 | Server Catalog | wishlist | M3 | `CatalogAdminView.fxml` |

**Navigation:** Login or Register leads to Home. Home leads to My Wish List, Notifications, Add Friend, a friend's list and Direct Chat. A friend's list leads to Contribute and Secret Gift Chat. Notifications lead to Gift Completed and Gift Received. The server has Dashboard and Catalog.

**Style:** purple `#6C4AB6` for actions, orange `#E58A2B` for progress, red `#B3261E` for errors, all defined once in `theme.css`.
