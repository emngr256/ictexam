-- ============================================================================
-- [EN] PostgreSQL Initialization Script for Social Media Comment System
-- [RU] Скрипт инициализации PostgreSQL для системы комментариев социальной сети
-- Topic / Тема: 7. Comment in a Social Media App
-- ============================================================================

-- [EN] Note: Create database manually if not using setup-db.js:
--      CREATE DATABASE social_media_db;
-- [RU] Примечание: Создайте базу данных вручную, если не используете setup-db.js:
--      CREATE DATABASE social_media_db;

-- [EN] Drop the table if resetting the schema cleanly during testing.
-- [RU] Удаляем таблицу при чистом сбросе схемы во время тестирования.
DROP TABLE IF EXISTS comments;

-- [EN] Main table storing comments left by users under social media posts.
--      Contains required 'id' field plus 8 domain-specific attributes.
-- [RU] Основная таблица для хранения комментариев пользователей под постами.
--      Содержит обязательное поле 'id' и 8 предметных атрибутов.
CREATE TABLE comments (
    -- [EN] Unique auto-incrementing comment identifier (Primary Key)
    -- [RU] Уникальный автоинкрементный идентификатор комментария (первичный ключ)
    id SERIAL PRIMARY KEY,

    -- [EN] Identifier of the social media post that this comment belongs to (> 0)
    -- [RU] Идентификатор поста социальной сети, к которому относится комментарий (> 0)
    post_id INT NOT NULL CHECK (post_id > 0),

    -- [EN] Username / handle of the user who wrote the comment
    -- [RU] Имя пользователя (никнейм) автора комментария
    author_username VARCHAR(60) NOT NULL CHECK (char_length(trim(author_username)) >= 2),

    -- [EN] Text body of the comment (cannot be empty or whitespace-only)
    -- [RU] Текстовое содержимое комментария (не может быть пустым)
    content TEXT NOT NULL CHECK (char_length(trim(content)) > 0),

    -- [EN] Number of likes received by this comment (must be non-negative)
    -- [RU] Количество лайков у комментария (не может быть отрицательным)
    likes_count INT NOT NULL DEFAULT 0 CHECK (likes_count >= 0),

    -- [EN] Optional parent comment ID for threaded replies (NULL for top-level comments)
    -- [RU] Необязательный ID родительского комментария для ответов (NULL для обычных)
    parent_comment_id INT NULL REFERENCES comments(id) ON DELETE CASCADE,

    -- [EN] Moderation/lifecycle status: ACTIVE, EDITED, FLAGGED, or HIDDEN
    -- [RU] Статус модерации/состояния: ACTIVE, EDITED, FLAGGED или HIDDEN
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'EDITED', 'FLAGGED', 'HIDDEN')),

    -- [EN] Timestamp when the comment was first created
    -- [RU] Дата и время создания комментария
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- [EN] Timestamp when the comment was last modified
    -- [RU] Дата и время последнего обновления комментария
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- [EN] Indexes to speed up filtering comments by post_id and author_username
-- [RU] Индексы для ускорения фильтрации комментариев по post_id и author_username
CREATE INDEX idx_comments_post_id ON comments (post_id);
CREATE INDEX idx_comments_author ON comments (author_username);

-- [EN] Sample seed records for immediate demonstration and testing
-- [RU] Начальные тестовые записи для демонстрации и проверки работы системы
INSERT INTO comments (post_id, author_username, content, likes_count, parent_comment_id, status)
VALUES
    (101, '@alan_b', 'Great architecture breakdown! Using the Repository Pattern makes switching databases effortless.', 14, NULL, 'ACTIVE'),
    (101, '@amina_dev', 'Totally agree! PostgreSQL handles relational constraints cleanly, while MongoDB gives schema flexibility.', 9, 1, 'ACTIVE'),
    (102, '@timur_kz', 'Excited for the upcoming Kozybayev University tech showcase next week!', 21, NULL, 'ACTIVE'),
    (103, '@zayt_m', 'Could you share the REST API endpoint documentation for the frontend integration?', 5, NULL, 'EDITED'),
    (104, '@moderator_bot', 'Reminder: please keep discussions respectful and on-topic in this thread.', 2, NULL, 'FLAGGED');
