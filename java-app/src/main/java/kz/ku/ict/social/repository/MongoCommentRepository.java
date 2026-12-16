package kz.ku.ict.social.repository;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import kz.ku.ict.social.config.DatabaseConfig;
import kz.ku.ict.social.exception.EntityNotFoundException;
import kz.ku.ict.social.exception.RepositoryException;
import kz.ku.ict.social.model.Comment;
import kz.ku.ict.social.model.CommentStatus;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * [EN] MongoDB implementation of {@link CommentRepository} using the official MongoDB Java Sync Driver.
 *      Stores comments as BSON documents in the 'comments' collection and uses an atomic 'counters'
 *      collection to assign sequential integer IDs compatible with the domain model.
 * [RU] Реализация {@link CommentRepository} для MongoDB на базе официального MongoDB Java Sync Driver.
 *      Хранит комментарии как BSON-документы в коллекции 'comments' и использует атомарную коллекцию
 *      'counters' для генерации последовательных числовых ID, совместимых с доменной моделью.
 */
public class MongoCommentRepository implements CommentRepository {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final String connectionUri;
    private final String databaseName;
    private final String collectionName;

    private MongoClient mongoClient;
    private MongoDatabase database;
    private MongoCollection<Document> commentsCollection;
    private MongoCollection<Document> countersCollection;

    /**
     * [EN] Creates a MongoDB repository using defaults from {@link DatabaseConfig}.
     * [RU] Создает MongoDB-репозиторий с настройками из {@link DatabaseConfig}.
     */
    public MongoCommentRepository() {
        this(
            DatabaseConfig.getMongoUri(),
            DatabaseConfig.getMongoDatabase(),
            DatabaseConfig.getMongoCollection()
        );
    }

    /**
     * [EN] Creates a MongoDB repository with explicit connection URI, database, and collection names.
     * [RU] Создает MongoDB-репозиторий с явными параметрами URI, базы данных и коллекции.
     */
    public MongoCommentRepository(String connectionUri, String databaseName, String collectionName) {
        this.connectionUri = connectionUri;
        this.databaseName = databaseName;
        this.collectionName = collectionName;
    }

    // [EN] Lazily initializes MongoClient and collections on first use
    // [RU] Лениво инициализирует MongoClient и ссылки на коллекции при первом обращении
    private synchronized void ensureConnected() {
        if (mongoClient == null) {
            mongoClient = MongoClients.create(connectionUri);
            database = mongoClient.getDatabase(databaseName);
            commentsCollection = database.getCollection(collectionName);
            countersCollection = database.getCollection("counters");
        }
    }

    @Override
    public String getBackendName() {
        return "MongoDB (Document Store)";
    }

    @Override
    public void initializeStorage() {
        try {
            ensureConnected();
            // [EN] Ping server to confirm MongoDB daemon is reachable
            // [RU] Отправляем ping-команду для проверки доступности сервера MongoDB
            database.runCommand(new Document("ping", 1));

            // [EN] Create unique index on numeric 'id' and secondary index on 'post_id'
            // [RU] Создаем уникальный индекс по числовому полю 'id' и вторичный индекс по 'post_id'
            commentsCollection.createIndex(Indexes.ascending("id"), new IndexOptions().unique(true));
            commentsCollection.createIndex(Indexes.ascending("post_id"));
        } catch (MongoException ex) {
            throw new RepositoryException(
                "Failed to connect/initialize MongoDB at " + connectionUri + ": " + ex.getMessage(), ex
            );
        }
    }

    // [EN] Atomically increments and returns the next sequential integer ID from the 'counters' collection
    // [RU] Атомарно увеличивает и возвращает следующий числовой ID из коллекции 'counters'
    private int getNextSequenceId() {
        Document counterDoc = countersCollection.findOneAndUpdate(
            Filters.eq("_id", "comment_id"),
            Updates.inc("seq", 1),
            new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        if (counterDoc == null || counterDoc.getInteger("seq") == null) {
            throw new RepositoryException("Could not generate sequence ID in MongoDB counters collection.");
        }
        return counterDoc.getInteger("seq");
    }

    @Override
    public Comment save(Comment comment) {
        try {
            ensureConnected();
            int nextId = (comment.getId() != null) ? comment.getId() : getNextSequenceId();
            LocalDateTime now = LocalDateTime.now();
            if (comment.getCreatedAt() == null) {
                comment.setCreatedAt(now);
            }
            comment.setUpdatedAt(now);
            comment.setId(nextId);

            Document doc = toDocument(comment);
            commentsCollection.insertOne(doc);
            return comment;
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB save() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Comment> findById(Integer id) {
        try {
            ensureConnected();
            Document doc = commentsCollection.find(Filters.eq("id", id)).first();
            return Optional.ofNullable(doc).map(this::fromDocument);
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB findById() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findAll() {
        try {
            ensureConnected();
            List<Comment> list = new ArrayList<>();
            for (Document doc : commentsCollection.find().sort(Sorts.ascending("id"))) {
                list.add(fromDocument(doc));
            }
            return list;
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB findAll() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findByPostId(int postId) {
        try {
            ensureConnected();
            List<Comment> list = new ArrayList<>();
            for (Document doc : commentsCollection.find(Filters.eq("post_id", postId)).sort(Sorts.ascending("id"))) {
                list.add(fromDocument(doc));
            }
            return list;
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB findByPostId() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findByAuthor(String authorUsername) {
        try {
            ensureConnected();
            String normalized = authorUsername.trim().startsWith("@")
                ? authorUsername.trim()
                : "@" + authorUsername.trim();

            Bson regexFilter = Filters.regex(
                "author_username",
                "^" + Pattern.quote(normalized) + "$",
                "i"
            );

            List<Comment> list = new ArrayList<>();
            for (Document doc : commentsCollection.find(regexFilter).sort(Sorts.ascending("id"))) {
                list.add(fromDocument(doc));
            }
            return list;
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB findByAuthor() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Comment update(Comment comment) {
        if (comment.getId() == null) {
            throw new IllegalArgumentException("Cannot update a comment without an ID / Нельзя обновить комментарий без ID");
        }

        try {
            ensureConnected();
            comment.touchUpdatedAt();

            Bson updates = Updates.combine(
                Updates.set("post_id", comment.getPostId()),
                Updates.set("author_username", comment.getAuthorUsername()),
                Updates.set("content", comment.getContent()),
                Updates.set("likes_count", comment.getLikesCount()),
                Updates.set("parent_comment_id", comment.getParentCommentId()),
                Updates.set("status", comment.getStatus().name()),
                Updates.set("updated_at", comment.getUpdatedAt().format(ISO_FMT))
            );

            Document updatedDoc = commentsCollection.findOneAndUpdate(
                Filters.eq("id", comment.getId()),
                updates,
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
            );

            if (updatedDoc == null) {
                throw new EntityNotFoundException("Comment not found in MongoDB with ID: " + comment.getId());
            }
            return fromDocument(updatedDoc);
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB update() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Comment> incrementLikes(int id) {
        try {
            ensureConnected();
            Bson updates = Updates.combine(
                Updates.inc("likes_count", 1),
                Updates.set("updated_at", LocalDateTime.now().format(ISO_FMT))
            );

            Document updatedDoc = commentsCollection.findOneAndUpdate(
                Filters.eq("id", id),
                updates,
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
            );
            return Optional.ofNullable(updatedDoc).map(this::fromDocument);
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB incrementLikes() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try {
            ensureConnected();
            DeleteResult result = commentsCollection.deleteOne(Filters.eq("id", id));
            return result.getDeletedCount() > 0;
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB deleteById() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public long count() {
        try {
            ensureConnected();
            return commentsCollection.countDocuments();
        } catch (MongoException ex) {
            throw new RepositoryException("MongoDB count() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized void close() {
        if (mongoClient != null) {
            mongoClient.close();
            mongoClient = null;
        }
    }

    // [EN] Serializes a Comment domain object into a MongoDB BSON Document
    // [RU] Преобразует доменный объект Comment в BSON-документ MongoDB
    private Document toDocument(Comment comment) {
        Document doc = new Document()
            .append("id", comment.getId())
            .append("post_id", comment.getPostId())
            .append("author_username", comment.getAuthorUsername())
            .append("content", comment.getContent())
            .append("likes_count", comment.getLikesCount())
            .append("parent_comment_id", comment.getParentCommentId())
            .append("status", comment.getStatus().name())
            .append("created_at", comment.getCreatedAt().format(ISO_FMT))
            .append("updated_at", comment.getUpdatedAt().format(ISO_FMT));
        return doc;
    }

    // [EN] Deserializes a MongoDB BSON Document back into a Comment domain object
    // [RU] Восстанавливает доменный объект Comment из BSON-документа MongoDB
    private Comment fromDocument(Document doc) {
        int id = doc.getInteger("id");
        int postId = doc.getInteger("post_id");
        String author = doc.getString("author_username");
        String content = doc.getString("content");
        int likes = doc.getInteger("likes_count", 0);
        Integer parentId = doc.getInteger("parent_comment_id");
        CommentStatus status = CommentStatus.fromString(doc.getString("status"));

        LocalDateTime createdAt = parseIsoTimestamp(doc.getString("created_at"));
        LocalDateTime updatedAt = parseIsoTimestamp(doc.getString("updated_at"));

        return new Comment(id, postId, author, content, likes, parentId, status, createdAt, updatedAt);
    }

    // [EN] Parses ISO-8601 date-time string safely (supports optional 'Z' suffix from mongosh)
    // [RU] Безопасно разбирает строку даты-времени ISO-8601 (поддерживает суффикс 'Z' из mongosh)
    private LocalDateTime parseIsoTimestamp(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDateTime.now();
        }
        String cleaned = raw.endsWith("Z") ? raw.substring(0, raw.length() - 1) : raw;
        return LocalDateTime.parse(cleaned, ISO_FMT);
    }
}
