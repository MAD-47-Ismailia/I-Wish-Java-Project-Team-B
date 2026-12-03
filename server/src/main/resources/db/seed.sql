-- Demo catalog data for i-Wish (Apache Derby 10.16).
-- Run once on a new database after schema.sql.
-- Statements end with a semicolon and no semicolon appears in text or comments.
INSERT INTO users (username, email, password_hash, full_name, birth_date, role) VALUES
  ('admin',  'admin@iwish.com',  'REPLACE_WITH_BCRYPT_HASH', 'Admin',          DATE('1995-01-01'), 'ADMIN'),
  ('abdelrahman',  'abdelrahman@iwish.com',  'REPLACE_WITH_BCRYPT_HASH', 'Abdelrahman Alfawakhry',   DATE('2000-03-15'), 'USER'),
  ('nada',   'nada@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Nada Amr',   DATE('1999-07-22'), 'USER'),
  ('eslam',   'eslam@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Eslam Fathi',    DATE('2001-11-05'), 'USER'),
  ('mariam',   'mariam@iwish.com',   'REPLACE_WITH_BCRYPT_HASH', 'Mariam Farouk',   DATE('2000-09-30'), 'USER');

-- Demo data for CATEGORIES and PRODUCTS (JAV-5).
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Electronics', 'Audio, wearables, and accessories');
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Sports', 'Fitness and outdoor gear');
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Fashion', 'Bags, eyewear, and everyday essentials');
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Books', 'Technical and general reading');
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Home', 'Kitchen and workspace items');
INSERT INTO CATEGORIES (NAME, DESCRIPTION) VALUES ('Toys', 'Board and strategy games');

INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Electronics'), 'Wireless Headphones', 'Over-ear, noise cancelling', 3200.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Electronics'), 'Smart Watch', 'Fitness and notifications', 4500.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Electronics'), 'Mechanical Keyboard', 'Tactile switches', 2400.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Electronics'), 'Power Bank 20000mAh', 'Fast charging', 950.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Electronics'), 'Bluetooth Speaker', 'Waterproof', 1800.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Sports'), 'Running Shoes', 'Lightweight', 2900.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Sports'), 'Yoga Mat', '6 mm, non-slip', 450.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Sports'), 'Football', 'Size 5', 600.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Fashion'), 'Leather Wallet', 'Genuine leather', 850.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Fashion'), 'Sunglasses', 'Polarized', 1200.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Fashion'), 'Backpack', 'Laptop compartment', 1500.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Books'), 'Clean Code', 'Robert C. Martin', 700.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Books'), 'Atomic Habits', 'James Clear', 650.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Home'), 'Coffee Maker', 'Drip, 1.2 L', 2600.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Home'), 'Desk Lamp', 'Dimmable LED', 550.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Toys'), 'Board Game', 'Strategy, 2-4 players', 1100.00, 'ADMIN');
INSERT INTO PRODUCTS (CATEGORY_ID, NAME, DESCRIPTION, PRICE, SOURCE) VALUES ((SELECT CATEGORY_ID FROM CATEGORIES WHERE NAME = 'Toys'), 'LEGO City Set', 'Building blocks set', 1900.00, 'ADMIN');

INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Birthday wish!'
  FROM users u, products p WHERE u.username = 'abdelrahman' AND p.name = 'Wireless Headphones';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 3, 'For work'
  FROM users u, products p WHERE u.username = 'abdelrahman' AND p.name = 'Clean Code';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 2, 'Size 40'
  FROM users u, products p WHERE u.username = 'nada' AND p.name = 'Running Shoes';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Dream gift'
  FROM users u, products p WHERE u.username = 'nada' AND p.name = 'Smart Watch';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 4, CAST(NULL AS VARCHAR(255))
  FROM users u, products p WHERE u.username = 'eslam' AND p.name = 'Atomic Habits';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 2, 'For the kids'
  FROM users u, products p WHERE u.username = 'eslam' AND p.name = 'LEGO City Set';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 1, 'Coffee lover'
  FROM users u, products p WHERE u.username = 'mariam' AND p.name = 'Coffee Maker';
INSERT INTO wish_items (owner_id, product_id, target_price, priority, note)
  SELECT u.user_id, p.product_id, p.price, 3, CAST(NULL AS VARCHAR(255))
  FROM users u, products p WHERE u.username = 'mariam' AND p.name = 'Power Bank 20000mAh';

-- Demo data for GIFT_COMPLETIONS, GIFT_VIDEOS, and NOTIFICATIONS (JAV-5).
-- FRIEND_REQUEST / FRIEND_ACCEPTED sample notifications wait on FRIENDSHIPS alignment.
INSERT INTO GIFT_COMPLETIONS (WISH_ITEM_ID)
  SELECT w.wish_item_id
  FROM wish_items w
  JOIN users u ON u.user_id = w.owner_id
  JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id
  WHERE u.username = 'mariam' AND p.NAME = 'Coffee Maker';

INSERT INTO GIFT_VIDEOS (COMPLETION_ID, UPLOADED_BY, FILE_PATH, DURATION_SECONDS)
  SELECT gc.COMPLETION_ID, u.user_id, 'uploads/mariam-coffee-maker.mp4', 18
  FROM GIFT_COMPLETIONS gc
  JOIN wish_items w ON w.wish_item_id = gc.WISH_ITEM_ID
  JOIN users owner_u ON owner_u.user_id = w.owner_id
  JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id
  JOIN users u ON u.username = 'abdelrahman'
  WHERE owner_u.username = 'mariam' AND p.NAME = 'Coffee Maker';

INSERT INTO NOTIFICATIONS (RECIPIENT_ID, TYPE, COMPLETION_ID, MESSAGE)
  SELECT u.user_id, 'GIFT_COMPLETED_BUYER', gc.COMPLETION_ID, 'Mariam Coffee Maker is fully funded.'
  FROM GIFT_COMPLETIONS gc
  JOIN wish_items w ON w.wish_item_id = gc.WISH_ITEM_ID
  JOIN users owner_u ON owner_u.user_id = w.owner_id
  JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id
  JOIN users u ON u.username = 'abdelrahman'
  WHERE owner_u.username = 'mariam' AND p.NAME = 'Coffee Maker';

INSERT INTO NOTIFICATIONS (RECIPIENT_ID, TYPE, COMPLETION_ID, MESSAGE)
  SELECT owner_u.user_id, 'GIFT_RECEIVED', gc.COMPLETION_ID, 'Your Coffee Maker gift is ready with a video.'
  FROM GIFT_COMPLETIONS gc
  JOIN wish_items w ON w.wish_item_id = gc.WISH_ITEM_ID
  JOIN users owner_u ON owner_u.user_id = w.owner_id
  JOIN PRODUCTS p ON p.PRODUCT_ID = w.product_id
  WHERE owner_u.username = 'mariam' AND p.NAME = 'Coffee Maker';


-- Demo data for FRIENDSHIPS and CONTRIBUTIONS (JAV-3), using the team members.
-- Needs the users, products and wish_items rows above.
-- Mariam's Coffee Maker is fully paid (2600), Abdelrahman's Wireless Headphones and Nada's Smart Watch are partly paid.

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
-- Two DIRECT rooms (Mariam and Abdelrahman, Mariam and Nada) and the secret chat of Abdelrahman's Wireless Headphones.
-- The wish owner Abdelrahman is not a member of their own secret chat. Its members are their friends Mariam and Nada.

INSERT INTO CHAT_ROOMS (TYPE, USER_LOW_ID, USER_HIGH_ID) SELECT 'DIRECT', MIN(ID), MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'abdelrahman@iwish.com');
INSERT INTO CHAT_ROOMS (TYPE, USER_LOW_ID, USER_HIGH_ID) SELECT 'DIRECT', MIN(ID), MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'nada@iwish.com');
INSERT INTO CHAT_ROOMS (TYPE, WISH_ITEM_ID) VALUES ('GIFT_SECRET', (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones'));

INSERT INTO CHAT_ROOM_MEMBERS (CHAT_ROOM_ID, USER_ID) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'mariam@iwish.com'));
INSERT INTO CHAT_ROOM_MEMBERS (CHAT_ROOM_ID, USER_ID) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'nada@iwish.com'));

INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Hi Abdelrahman, are you coming to the party on Friday?' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'abdelrahman@iwish.com')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'abdelrahman@iwish.com')) AND U.EMAIL = 'mariam@iwish.com';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Yes, I will bring the cake.' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'abdelrahman@iwish.com')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'abdelrahman@iwish.com')) AND U.EMAIL = 'abdelrahman@iwish.com';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Hi Mariam, happy early birthday!' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'nada@iwish.com')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'nada@iwish.com')) AND U.EMAIL = 'nada@iwish.com';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) SELECT R.ID, U.ID, 'Thank you Nada!' FROM CHAT_ROOMS R, USERS U WHERE R.TYPE = 'DIRECT' AND R.USER_LOW_ID = (SELECT MIN(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'nada@iwish.com')) AND R.USER_HIGH_ID = (SELECT MAX(ID) FROM USERS WHERE EMAIL IN ('mariam@iwish.com', 'nada@iwish.com')) AND U.EMAIL = 'mariam@iwish.com';
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'mariam@iwish.com'), 'Hi Nada, I added 1200 to the headphones. Let us finish it for Abdelrahman.');
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'nada@iwish.com'), 'I added 800 already. We still need 1200 more.');
INSERT INTO MESSAGES (CHAT_ROOM_ID, SENDER_ID, BODY) VALUES ((SELECT ID FROM CHAT_ROOMS WHERE WISH_ITEM_ID = (SELECT W.ID FROM WISH_ITEMS W JOIN CATALOG_ITEMS C ON C.ID = W.CATALOG_ITEM_ID WHERE W.OWNER_ID = (SELECT ID FROM USERS WHERE EMAIL = 'abdelrahman@iwish.com') AND C.NAME = 'Wireless Headphones')), (SELECT ID FROM USERS WHERE EMAIL = 'mariam@iwish.com'), 'Great, let us keep it a surprise for Abdelrahman.');
