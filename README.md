# I-Wish-Java-Project-Team-B
i-Wish: Java desktop app (client/server) to manage wish lists, friends, and group gift contributions - Team B
# i-Wish: ERD and Mapping
<img width="3050" height="2060" alt="iWish_ERD_v2" src="https://github.com/user-attachments/assets/93e16737-a753-4c8d-b1e6-33ffc327ec44" />
# i-Wish: Mapping

PK = primary key, FK = foreign key, UQ = unique, NULL = optional.

```
users(user_id PK, username UQ, email UQ, password_hash, full_name, birth_date, avatar_url,
      role, is_active, created_at, updated_at, deleted_at)

categories(category_id PK, name UQ, description)

products(product_id PK, category_id FK->categories, name, description, price, image_url,
         source, external_id, is_active, created_at, updated_at)
         UQ(source, external_id)

wish_items(wish_item_id PK, owner_id FK->users, product_id FK->products, target_price,
           priority, note, status, created_at, updated_at, deleted_at, active_flag)
           UQ(owner_id, product_id, active_flag)

friendships(friendship_id PK, user_low_id FK->users, user_high_id FK->users,
            requester_id FK->users, status, created_at)
            UQ(user_low_id, user_high_id)

contributions(contribution_id PK, wish_item_id FK->wish_items, contributor_id FK->users,
              amount, created_at)

gift_completions(completion_id PK, wish_item_id FK->wish_items UQ, completed_at)

gift_videos(video_id PK, completion_id FK->gift_completions, uploaded_by FK->users NULL,
            file_path, duration_seconds, created_at)

notifications(notification_id PK, recipient_id FK->users, type,
              friendship_id FK->friendships NULL, completion_id FK->gift_completions NULL,
              message, is_read, read_at, created_at)

chat_rooms(chat_room_id PK, type, user_low_id FK->users NULL, user_high_id FK->users NULL,
           wish_item_id FK->wish_items UQ NULL, created_by FK->users, created_at)
           UQ(user_low_id, user_high_id)

chat_room_members(chat_room_id PK FK->chat_rooms, user_id PK FK->users,
                  joined_at, left_at, last_read_at)

messages(message_id PK, chat_room_id FK->chat_rooms, sender_id FK->users,
         body, sent_at, deleted_at)
```
