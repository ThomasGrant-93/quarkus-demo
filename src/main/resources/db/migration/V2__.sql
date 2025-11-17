-- Роли
CREATE TABLE IF NOT EXISTS roles
(
    id   BIGSERIAL PRIMARY KEY,
    code VARCHAR(64)  NOT NULL UNIQUE, -- 'ADMIN', 'USER', 'SERVICE'
    name VARCHAR(255) NOT NULL
);

-- Разрешения
CREATE TABLE IF NOT EXISTS permissions
(
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(128) NOT NULL UNIQUE, -- 'orders:read', 'orders:write', ...
    description VARCHAR(255)
);

-- Связки
CREATE TABLE IF NOT EXISTS role_permissions
(
    role_id       BIGINT NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions (id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS user_roles
(
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- Если нужны точечные разрешения на пользователя поверх роли (опционально)
CREATE TABLE IF NOT EXISTS user_permissions
(
    user_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL REFERENCES permissions (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, permission_id)
);

-- Базовые данные
INSERT INTO roles(code, name)
VALUES ('ADMIN', 'Administrator'),
       ('USER', 'Regular User'),
       ('SERVICE', 'Service Account')
ON CONFLICT DO NOTHING;

INSERT INTO permissions(code, description)
VALUES ('orders:read', 'Read orders'),
       ('orders:write', 'Create/Update orders'),
       ('users:read', 'Read users'),
       ('users:write', 'Create/Update users')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions(role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions(role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         JOIN permissions p ON p.code IN ('orders:read', 'users:read')
WHERE r.code = 'USER'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions(role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         JOIN permissions p ON p.code IN ('orders:read', 'orders:write')
WHERE r.code = 'SERVICE'
ON CONFLICT DO NOTHING;

INSERT INTO users(email, full_name, password, role)
VALUES ('admin@mail.ru', 'admin', '$2a$10$D5OX1WPegLUwziTLUeBsyORSNpT3IZ8nlIbF8zdMuuSbvTifT7Syy', 'ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO user_roles(user_id, role_id)
SELECT id AS user_id, (SELECT id FROM roles WHERE code = 'ADMIN') AS role_id
FROM users
WHERE role = 'ADMIN'
ON CONFLICT DO NOTHING;
