-- Demo catalog data for i-Wish (Apache Derby 10.16).
-- Run once on a new database after schema.sql.
-- Statements end with a semicolon and no semicolon appears in text or comments.
INSERT INTO users (username, email, password_hash, full_name, birth_date, role) VALUES
  ('admin',  'admin@iwish.com',  'REPLACE_WITH_BCRYPT_HASH', 'Admin',          DATE('1995-01-01'), 'ADMIN'),
  ('ahmed',  'ahmed@iwish.com',  'REPLACE_WITH_BCRYPT_HASH', 'Ahmed Hassan',   DATE('2000-03-15'), 'USER'),
  ('sara',   'sara@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Sara Mohamed',   DATE('1999-07-22'), 'USER'),
  ('omar',   'omar@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Omar Khaled',    DATE('2001-11-05'), 'USER'),
  ('mona',   'mona@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Mona Ibrahim',   DATE('2000-09-30'), 'USER');
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Birthday wish!'
  FROM users u, products p WHERE u.username = 'ahmed' AND p.name = 'Wireless Headphones';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 3, 'For work'
  FROM users u, products p WHERE u.username = 'ahmed' AND p.name = 'Clean Code';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 2, 'Size 40'
  FROM users u, products p WHERE u.username = 'sara' AND p.name = 'Running Shoes';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Dream gift'
  FROM users u, products p WHERE u.username = 'sara' AND p.name = 'Smart Watch';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 4, NULL
  FROM users u, products p WHERE u.username = 'omar' AND p.name = 'Atomic Habits';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 2, 'For the kids'
  FROM users u, products p WHERE u.username = 'omar' AND p.name = 'LEGO City Set';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Coffee lover'
  FROM users u, products p WHERE u.username = 'mona' AND p.name = 'Coffee Maker';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 3, NULL
  FROM users u, products p WHERE u.username = 'mona' AND p.name = 'Power Bank 20000mAh';
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Wireless Headphones', 'Over-ear, noise cancelling', 'Electronics', 3200.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Smart Watch', 'Fitness and notifications', 'Electronics', 4500.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Mechanical Keyboard', 'Tactile switches', 'Electronics', 2400.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Power Bank 20000mAh', 'Fast charging', 'Electronics', 950.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Bluetooth Speaker', 'Waterproof', 'Electronics', 1800.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Running Shoes', 'Lightweight', 'Sports', 2900.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Yoga Mat', '6 mm, non-slip', 'Sports', 450.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Football', 'Size 5', 'Sports', 600.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Leather Wallet', 'Genuine leather', 'Fashion', 850.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Sunglasses', 'Polarized', 'Fashion', 1200.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Backpack', 'Laptop compartment', 'Fashion', 1500.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Clean Code (book)', 'Robert C. Martin', 'Books', 700.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Coffee Maker', 'Drip, 1.2 L', 'Home', 2600.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Desk Lamp', 'Dimmable LED', 'Home', 550.00);
INSERT INTO CATALOG_ITEMS (NAME, DESCRIPTION, CATEGORY, PRICE) VALUES ('Board Game', 'Strategy, 2-4 players', 'Toys', 1100.00);


-- Demo data for FRIENDSHIPS and CONTRIBUTIONS (JAV-3). Needs the catalog rows above.
-- Needs these rows first, from the other tables' seed data:
--   USERS: mona, karim, salma and youssef (all @iwish.test)
--   WISH_ITEMS, with COLLECTED equal to the payments below:
--     Mona's Wireless Headphones 2000.00, Karim's Coffee Maker 600.00, Salma's Desk Lamp 550.00

INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(ID), MAX(ID), (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test'), 'ACCEPTED' FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(ID), MAX(ID), (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test'), 'ACCEPTED' FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(ID), MAX(ID), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 'ACCEPTED' FROM USERS WHERE EMAIL IN ('karim@iwish.test', 'salma@iwish.test');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(ID), MAX(ID), (SELECT ID FROM USERS WHERE EMAIL = 'youssef@iwish.test'), 'PENDING' FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'youssef@iwish.test');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(ID), MAX(ID), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 'ACCEPTED' FROM USERS WHERE EMAIL IN ('karim@iwish.test', 'youssef@iwish.test');

INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES ((SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones'), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 1200.00);
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES ((SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones'), (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test'), 800.00);
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES ((SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test') AND C.NAME = 'Coffee Maker'), (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test'), 600.00);
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES ((SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test') AND C.NAME = 'Desk Lamp'), (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test'), 300.00);
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) VALUES ((SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test') AND C.NAME = 'Desk Lamp'), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 250.00);

-- Demo data for CHAT_ROOMS, CHAT_ROOM_MEMBERS and MESSAGES (JAV-6).
-- Needs the users and wish_items rows above and ACCEPTED friendships for these pairs: ahmed and sara, ahmed and omar.
-- Two DIRECT rooms (ahmed and sara, ahmed and omar) and the secret chat of the first wish item of ahmed.
-- The wish owner ahmed is not a member of his own secret chat. Its members are his friends sara and omar.

INSERT INTO chat_rooms (type, user_low_id, user_high_id, created_by) SELECT 'DIRECT', MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'ahmed') FROM users WHERE username IN ('ahmed', 'sara');
INSERT INTO chat_rooms (type, user_low_id, user_high_id, created_by) SELECT 'DIRECT', MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'ahmed') FROM users WHERE username IN ('ahmed', 'omar');
INSERT INTO chat_rooms (type, wish_item_id, created_by) VALUES ('GIFT_SECRET', (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed')), (SELECT user_id FROM users WHERE username = 'sara'));

INSERT INTO chat_room_members (chat_room_id, user_id) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE wish_item_id = (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed'))), (SELECT user_id FROM users WHERE username = 'sara'));
INSERT INTO chat_room_members (chat_room_id, user_id) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE wish_item_id = (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed'))), (SELECT user_id FROM users WHERE username = 'omar'));

INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE type = 'DIRECT' AND user_low_id = (SELECT MIN(user_id) FROM users WHERE username IN ('ahmed', 'sara')) AND user_high_id = (SELECT MAX(user_id) FROM users WHERE username IN ('ahmed', 'sara'))), (SELECT user_id FROM users WHERE username = 'ahmed'), 'Hi Sara, are you coming to the party on Friday?');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE type = 'DIRECT' AND user_low_id = (SELECT MIN(user_id) FROM users WHERE username IN ('ahmed', 'sara')) AND user_high_id = (SELECT MAX(user_id) FROM users WHERE username IN ('ahmed', 'sara'))), (SELECT user_id FROM users WHERE username = 'sara'), 'Yes, I will bring the cake.');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE type = 'DIRECT' AND user_low_id = (SELECT MIN(user_id) FROM users WHERE username IN ('ahmed', 'omar')) AND user_high_id = (SELECT MAX(user_id) FROM users WHERE username IN ('ahmed', 'omar'))), (SELECT user_id FROM users WHERE username = 'omar'), 'Hi Ahmed, happy early birthday!');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE type = 'DIRECT' AND user_low_id = (SELECT MIN(user_id) FROM users WHERE username IN ('ahmed', 'omar')) AND user_high_id = (SELECT MAX(user_id) FROM users WHERE username IN ('ahmed', 'omar'))), (SELECT user_id FROM users WHERE username = 'ahmed'), 'Thank you Omar!');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE wish_item_id = (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed'))), (SELECT user_id FROM users WHERE username = 'sara'), 'Hi Omar, I added my part to the headphones. Let us finish it for Ahmed.');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE wish_item_id = (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed'))), (SELECT user_id FROM users WHERE username = 'omar'), 'I added mine too. We still need a bit more.');
INSERT INTO messages (chat_room_id, sender_id, body) VALUES ((SELECT chat_room_id FROM chat_rooms WHERE wish_item_id = (SELECT MIN(wish_item_id) FROM wish_items WHERE owner_id = (SELECT user_id FROM users WHERE username = 'ahmed'))), (SELECT user_id FROM users WHERE username = 'sara'), 'Great, let us keep it a surprise for Ahmed.');