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


-- Demo data for FRIENDSHIPS and CONTRIBUTIONS (JAV-3), using the team members.
-- Needs the products rows above.
-- Mariam's Coffee Maker is fully paid (2600), Abdelrahman's Wireless Headphones and Nada's Smart Watch are partly paid.

INSERT INTO users (username, email, password_hash, full_name) VALUES
  ('eslam', 'eslam@iwish.com', 'REPLACE_WITH_BCRYPT_HASH', 'Eslam Fathi'),
  ('nada', 'nada@iwish.com', 'REPLACE_WITH_BCRYPT_HASH', 'Nada Amr'),
  ('abdelrahman', 'abdelrahman@iwish.com', 'REPLACE_WITH_BCRYPT_HASH', 'Abdelrahman Alfawakhry'),
  ('mariam', 'mariam@iwish.com', 'REPLACE_WITH_BCRYPT_HASH', 'Mariam Farouk');
INSERT INTO wish_items (owner_id, product_id, target_price) SELECT u.user_id, p.product_id, p.price FROM users u, products p WHERE u.username = 'mariam' AND p.name = 'Coffee Maker';
INSERT INTO wish_items (owner_id, product_id, target_price) SELECT u.user_id, p.product_id, p.price FROM users u, products p WHERE u.username = 'abdelrahman' AND p.name = 'Wireless Headphones';
INSERT INTO wish_items (owner_id, product_id, target_price) SELECT u.user_id, p.product_id, p.price FROM users u, products p WHERE u.username = 'nada' AND p.name = 'Smart Watch';

INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'mariam'), 'ACCEPTED' FROM users WHERE username IN ('mariam', 'abdelrahman');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'nada'), 'ACCEPTED' FROM users WHERE username IN ('mariam', 'nada');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'abdelrahman'), 'ACCEPTED' FROM users WHERE username IN ('abdelrahman', 'nada');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'abdelrahman'), 'ACCEPTED' FROM users WHERE username IN ('abdelrahman', 'eslam');
INSERT INTO FRIENDSHIPS (USER_LOW_ID, USER_HIGH_ID, REQUESTER_ID, STATUS) SELECT MIN(user_id), MAX(user_id), (SELECT user_id FROM users WHERE username = 'eslam'), 'PENDING' FROM users WHERE username IN ('mariam', 'eslam');

INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) SELECT w.wish_item_id, c.user_id, 1600.00 FROM wish_items w JOIN users o ON o.user_id = w.owner_id JOIN products p ON p.product_id = w.product_id JOIN users c ON c.username = 'abdelrahman' WHERE o.username = 'mariam' AND p.name = 'Coffee Maker';
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) SELECT w.wish_item_id, c.user_id, 1000.00 FROM wish_items w JOIN users o ON o.user_id = w.owner_id JOIN products p ON p.product_id = w.product_id JOIN users c ON c.username = 'nada' WHERE o.username = 'mariam' AND p.name = 'Coffee Maker';
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) SELECT w.wish_item_id, c.user_id, 1200.00 FROM wish_items w JOIN users o ON o.user_id = w.owner_id JOIN products p ON p.product_id = w.product_id JOIN users c ON c.username = 'mariam' WHERE o.username = 'abdelrahman' AND p.name = 'Wireless Headphones';
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) SELECT w.wish_item_id, c.user_id, 800.00 FROM wish_items w JOIN users o ON o.user_id = w.owner_id JOIN products p ON p.product_id = w.product_id JOIN users c ON c.username = 'nada' WHERE o.username = 'abdelrahman' AND p.name = 'Wireless Headphones';
INSERT INTO CONTRIBUTIONS (WISH_ITEM_ID, CONTRIBUTOR_ID, AMOUNT) SELECT w.wish_item_id, c.user_id, 500.00 FROM wish_items w JOIN users o ON o.user_id = w.owner_id JOIN products p ON p.product_id = w.product_id JOIN users c ON c.username = 'abdelrahman' WHERE o.username = 'nada' AND p.name = 'Smart Watch';

-- Demo data for CHAT_ROOMS, CHAT_ROOM_MEMBERS and MESSAGES (JAV-6).
-- Needs the USERS, WISH_ITEMS and FRIENDSHIPS rows above. Only ACCEPTED friends get a chat.
-- Two DIRECT rooms (Mona and Karim, Mona and Salma) and the secret chat of Mona's Wireless Headphones.
-- The wish owner Mona is not a member of her own secret chat. Its members are her friends Karim and Salma.

INSERT INTO CHAT_ROOMS (TYPE, USER_LOW_ID, USER_HIGH_ID) SELECT 'DIRECT', MIN(ID), MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test');
INSERT INTO CHAT_ROOMS (TYPE, USER_LOW_ID, USER_HIGH_ID) SELECT 'DIRECT', MIN(ID), MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test');
INSERT INTO CHAT_ROOMS (TYPE, WISH_ITEM_ID) VALUES ('GIFT_SECRET', (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones'));

INSERT INTO CHAT_ROOM_MEMBERS (CHAT_ROOM_ID, USER_ID) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'));
INSERT INTO CHAT_ROOM_MEMBERS (CHAT_ROOM_ID, USER_ID) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test'));

INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Hi Karim, are you coming to the party on Friday?' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test')) AND U.EMAIL = 'mona@iwish.test';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Yes, I will bring the cake.' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'karim@iwish.test')) AND U.EMAIL = 'karim@iwish.test';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Hi Mona, happy early birthday!' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test')) AND U.EMAIL = 'salma@iwish.test';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Thank you Salma!' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mona@iwish.test', 'salma@iwish.test')) AND U.EMAIL = 'mona@iwish.test';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 'Hi Salma, I added 1200 to the headphones. Let us finish it for Mona.');
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'salma@iwish.test'), 'I added 800 already. We still need 1200 more.');
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'mona@iwish.test') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'karim@iwish.test'), 'Great, let us keep it a surprise for Mona.');
