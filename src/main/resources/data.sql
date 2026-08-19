INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Alex Chen', 'alex@example.com', 2, 1, CURRENT_TIMESTAMP);
INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Bob Wang', 'bob@example.com', 1, 2, CURRENT_TIMESTAMP);
INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Charlie Lin', 'charlie@example.com', 0, 0, CURRENT_TIMESTAMP);

-- Alex Chen (User 1) Version 1 & 2 interests
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Basketball', 1, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Coding', 1, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Coding', 2, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Reading', 2, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Music', 2, CURRENT_TIMESTAMP);

-- Alex Chen (User 1) Version 1 sports
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (1, 'Swimming', 1, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (1, 'Cycling', 1, CURRENT_TIMESTAMP);

-- Bob Wang (User 2) Version 1 interests & Version 1, 2 sports
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (2, 'Gaming', 1, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (2, 'Travel', 1, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Badminton', 1, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Badminton', 2, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Tennis', 2, CURRENT_TIMESTAMP);

-- Seed Meal Orders (Alex: 2 on 2026-08-19, Bob: 1 on 2026-08-19)
INSERT INTO meal_orders (order_no, user_id, user_name_snapshot, item_name, amount, order_date, daily_seq, created_at)
VALUES ('ORD_ALEXCHEN_20260819001', 1, 'Alex Chen', '雞腿便當', 120, '2026-08-19', 1, CURRENT_TIMESTAMP);

INSERT INTO meal_orders (order_no, user_id, user_name_snapshot, item_name, amount, order_date, daily_seq, created_at)
VALUES ('ORD_ALEXCHEN_20260819002', 1, 'Alex Chen', '排骨便當', 110, '2026-08-19', 2, CURRENT_TIMESTAMP);

INSERT INTO meal_orders (order_no, user_id, user_name_snapshot, item_name, amount, order_date, daily_seq, created_at)
VALUES ('ORD_BOBWANG_20260819001', 2, 'Bob Wang', '牛肉麵', 180, '2026-08-19', 1, CURRENT_TIMESTAMP);

-- Seed user_daily_order_seq to reflect the pre-inserted meal_orders above
-- Must align with seed data: Alex has seq=2 on 2026-08-19, Bob has seq=1 on 2026-08-19
INSERT INTO user_daily_order_seq (user_id, order_date, seq) VALUES (1, '2026-08-19', 2);
INSERT INTO user_daily_order_seq (user_id, order_date, seq) VALUES (2, '2026-08-19', 1);
