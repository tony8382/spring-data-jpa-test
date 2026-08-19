INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Alex Chen', 'alex@example.com', 2, 1, CURRENT_TIMESTAMP);
INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Bob Wang', 'bob@example.com', 1, 2, CURRENT_TIMESTAMP);
INSERT INTO users (name, email, latest_interest_version, latest_sport_version, created_at) VALUES ('Charlie Lin', 'charlie@example.com', 0, 0, CURRENT_TIMESTAMP);

-- Alex Chen (User 1) Version 1 interests
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Basketball', 1, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Coding', 1, CURRENT_TIMESTAMP);

-- Alex Chen (User 1) Version 2 interests (Latest)
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Coding', 2, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Reading', 2, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (1, 'Music', 2, CURRENT_TIMESTAMP);

-- Alex Chen (User 1) Version 1 sports
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (1, 'Swimming', 1, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (1, 'Cycling', 1, CURRENT_TIMESTAMP);

-- Bob Wang (User 2) Version 1 interests
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (2, 'Gaming', 1, CURRENT_TIMESTAMP);
INSERT INTO user_interests (user_id, interest_name, version, created_at) VALUES (2, 'Travel', 1, CURRENT_TIMESTAMP);

-- Bob Wang (User 2) Version 1 & Version 2 sports
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Badminton', 1, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Badminton', 2, CURRENT_TIMESTAMP);
INSERT INTO user_sports (user_id, sport_name, version, created_at) VALUES (2, 'Tennis', 2, CURRENT_TIMESTAMP);
