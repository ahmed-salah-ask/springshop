-- Seed users with BCrypt hashed passwords
-- Password for all users: "password123"
-- BCrypt hash: $2a$10$/T2b2bTYutlXCA1iYcB39uRpvfOzWb3CcWgmq1xsBLLXopaWBmE8W

INSERT INTO users (username, password, role, created_at, updated_at) VALUES
('admin', '$2a$10$/T2b2bTYutlXCA1iYcB39uRpvfOzWb3CcWgmq1xsBLLXopaWBmE8W', 'ADMIN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('premium', '$2a$10$/T2b2bTYutlXCA1iYcB39uRpvfOzWb3CcWgmq1xsBLLXopaWBmE8W', 'PREMIUM', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user', '$2a$10$/T2b2bTYutlXCA1iYcB39uRpvfOzWb3CcWgmq1xsBLLXopaWBmE8W', 'USER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

