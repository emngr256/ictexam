// ============================================================================
// [EN] MongoDB Initialization Script (for mongosh) - Social Media Comment App
// [RU] Скрипт инициализации MongoDB (для mongosh) - Приложение комментариев
// Usage / Использование: mongosh social_media_db database/mongodb/init.js
// ============================================================================

// [EN] Switch to the target database used by MongoCommentRepository
// [RU] Переключаемся на целевую базу данных, используемую MongoCommentRepository
db = db.getSiblingDB("social_media_db");

// [EN] Drop existing collection to start with clean schema validation and sample data
// [RU] Удаляем существующую коллекцию для чистого создания валидации и тестовых данных
db.comments.drop();

// [EN] Create the 'comments' collection with JSON Schema validation rules
// [RU] Создаем коллекцию 'comments' с правилами валидации JSON Schema
db.createCollection("comments", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["id", "post_id", "author_username", "content", "likes_count", "status", "created_at", "updated_at"],
      properties: {
        // [EN] Numeric application ID matching PostgreSQL SERIAL id
        // [RU] Числовой идентификатор приложения, совместимый с SERIAL id в PostgreSQL
        id: { bsonType: "int", minimum: 1 },
        // [EN] Social media post identifier
        // [RU] Идентификатор поста в социальной сети
        post_id: { bsonType: "int", minimum: 1 },
        // [EN] Author handle
        // [RU] Никнейм автора комментария
        author_username: { bsonType: "string", minLength: 2, maxLength: 60 },
        // [EN] Comment text body
        // [RU] Текст комментария
        content: { bsonType: "string", minLength: 1 },
        // [EN] Like counter (>= 0)
        // [RU] Счетчик лайков (>= 0)
        likes_count: { bsonType: "int", minimum: 0 },
        // [EN] Optional parent comment id for threaded replies
        // [RU] Необязательный ID родительского комментария для ответов
        parent_comment_id: { bsonType: ["int", "null"] },
        // [EN] Comment moderation status
        // [RU] Статус модерации комментария
        status: { enum: ["ACTIVE", "EDITED", "FLAGGED", "HIDDEN"] },
        // [EN] Creation and update ISO timestamps
        // [RU] Временные метки создания и обновления в формате ISO
        created_at: { bsonType: "string" },
        updated_at: { bsonType: "string" }
      }
    }
  }
});

// [EN] Create unique index on 'id' and secondary index on 'post_id'
// [RU] Создаем уникальный индекс по полю 'id' и вторичный индекс по 'post_id'
db.comments.createIndex({ id: 1 }, { unique: true });
db.comments.createIndex({ post_id: 1 });
db.comments.createIndex({ author_username: 1 });

// [EN] Also initialize a counter document for atomic sequence generation
// [RU] Также инициализируем документ-счетчик для генерации последовательных ID
db.counters.drop();
db.counters.insertOne({ _id: "comment_id", seq: NumberInt(5) });

const now = new Date().toISOString();

// [EN] Insert initial sample comments into the MongoDB collection
// [RU] Вставляем начальные тестовые комментарии в коллекцию MongoDB
db.comments.insertMany([
  {
    id: NumberInt(1),
    post_id: NumberInt(101),
    author_username: "@alan_b",
    content: "Great architecture breakdown! Using the Repository Pattern makes switching databases effortless.",
    likes_count: NumberInt(14),
    parent_comment_id: null,
    status: "ACTIVE",
    created_at: now,
    updated_at: now
  },
  {
    id: NumberInt(2),
    post_id: NumberInt(101),
    author_username: "@amina_dev",
    content: "Totally agree! PostgreSQL handles relational constraints cleanly, while MongoDB gives schema flexibility.",
    likes_count: NumberInt(9),
    parent_comment_id: NumberInt(1),
    status: "ACTIVE",
    created_at: now,
    updated_at: now
  },
  {
    id: NumberInt(3),
    post_id: NumberInt(102),
    author_username: "@timur_kz",
    content: "Excited for the upcoming Kozybayev University tech showcase next week!",
    likes_count: NumberInt(21),
    parent_comment_id: null,
    status: "ACTIVE",
    created_at: now,
    updated_at: now
  },
  {
    id: NumberInt(4),
    post_id: NumberInt(103),
    author_username: "@zayt_m",
    content: "Could you share the REST API endpoint documentation for the frontend integration?",
    likes_count: NumberInt(5),
    parent_comment_id: null,
    status: "EDITED",
    created_at: now,
    updated_at: now
  },
  {
    id: NumberInt(5),
    post_id: NumberInt(104),
    author_username: "@moderator_bot",
    content: "Reminder: please keep discussions respectful and on-topic in this thread.",
    likes_count: NumberInt(2),
    parent_comment_id: null,
    status: "FLAGGED",
    created_at: now,
    updated_at: now
  }
]);

print("MongoDB social_media_db.comments initialized successfully.");
