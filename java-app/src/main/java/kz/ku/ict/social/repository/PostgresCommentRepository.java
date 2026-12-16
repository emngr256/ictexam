package kz.ku.ict.social.repository;

import kz.ku.ict.social.config.DatabaseConfig;
import kz.ku.ict.social.exception.EntityNotFoundException;
import kz.ku.ict.social.exception.RepositoryException;
import kz.ku.ict.social.model.Comment;
import kz.ku.ict.social.model.CommentStatus;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [EN] PostgreSQL JDBC implementation of {@link CommentRepository}.
 *      Uses parameterized PreparedStatements to protect against SQL injection and
 *      maps relational rows from the 'comments' table into {@link Comment} objects.
 * [RU] Реализация {@link CommentRepository} для PostgreSQL через JDBC.
 *      Использует параметризованные PreparedStatement для защиты от SQL-инъекций и
 *      преобразует строки таблицы 'comments' в доменные объекты {@link Comment}.
 */
public class PostgresCommentRepository implements CommentRepository {

    private final String url;
    private final String user;
    private final String password;

    /**
     * [EN] Creates a PostgreSQL repository using settings from {@link DatabaseConfig}.
     * [RU] Создает PostgreSQL-репозиторий с настройками из {@link DatabaseConfig}.
     */
    public PostgresCommentRepository() {
        this(
            DatabaseConfig.getPostgresUrl(),
            DatabaseConfig.getPostgresUser(),
            DatabaseConfig.getPostgresPassword()
        );
    }

    /**
     * [EN] Creates a PostgreSQL repository with explicit JDBC connection parameters.
     * [RU] Создает PostgreSQL-репозиторий с явными параметрами JDBC-подключения.
     */
    public PostgresCommentRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    // [EN] Opens a new JDBC connection to PostgreSQL
    // [RU] Открывает новое JDBC-подключение к PostgreSQL
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public String getBackendName() {
        return "PostgreSQL (JDBC)";
    }

    @Override
    public void initializeStorage() {
        String createTableSql = """
            CREATE TABLE IF NOT EXISTS comments (
                id SERIAL PRIMARY KEY,
                post_id INT NOT NULL CHECK (post_id > 0),
                author_username VARCHAR(60) NOT NULL CHECK (char_length(trim(author_username)) >= 2),
                content TEXT NOT NULL CHECK (char_length(trim(content)) > 0),
                likes_count INT NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
                parent_comment_id INT NULL REFERENCES comments(id) ON DELETE CASCADE,
                status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                    CHECK (status IN ('ACTIVE', 'EDITED', 'FLAGGED', 'HIDDEN')),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSql);
        } catch (SQLException ex) {
            throw new RepositoryException(
                "Failed to initialize PostgreSQL storage: " + ex.getMessage(), ex
            );
        }
    }

    @Override
    public Comment save(Comment comment) {
        String sql = """
            INSERT INTO comments
                (post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, created_at, updated_at
            """;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime created = comment.getCreatedAt() != null ? comment.getCreatedAt() : now;
        LocalDateTime updated = comment.getUpdatedAt() != null ? comment.getUpdatedAt() : created;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, comment.getPostId());
            ps.setString(2, comment.getAuthorUsername());
            ps.setString(3, comment.getContent());
            ps.setInt(4, comment.getLikesCount());
            if (comment.getParentCommentId() != null) {
                ps.setInt(5, comment.getParentCommentId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, comment.getStatus().name());
            ps.setTimestamp(7, Timestamp.valueOf(created));
            ps.setTimestamp(8, Timestamp.valueOf(updated));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    comment.setId(rs.getInt("id"));
                    comment.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    comment.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                }
            }
            return comment;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL save() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Comment> findById(Integer id) {
        String sql = """
            SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
            FROM comments
            WHERE id = ?
            """;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL findById() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findAll() {
        String sql = """
            SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
            FROM comments
            ORDER BY id ASC
            """;

        List<Comment> results = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL findAll() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findByPostId(int postId) {
        String sql = """
            SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
            FROM comments
            WHERE post_id = ?
            ORDER BY id ASC
            """;

        List<Comment> results = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL findByPostId() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Comment> findByAuthor(String authorUsername) {
        String sql = """
            SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
            FROM comments
            WHERE LOWER(author_username) = LOWER(?)
            ORDER BY id ASC
            """;

        String normalized = authorUsername.trim().startsWith("@")
            ? authorUsername.trim()
            : "@" + authorUsername.trim();

        List<Comment> results = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL findByAuthor() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Comment update(Comment comment) {
        if (comment.getId() == null) {
            throw new IllegalArgumentException("Cannot update a comment without an ID / Нельзя обновить комментарий без ID");
        }

        String sql = """
            UPDATE comments
            SET post_id = ?,
                author_username = ?,
                content = ?,
                likes_count = ?,
                parent_comment_id = ?,
                status = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING updated_at
            """;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, comment.getPostId());
            ps.setString(2, comment.getAuthorUsername());
            ps.setString(3, comment.getContent());
            ps.setInt(4, comment.getLikesCount());
            if (comment.getParentCommentId() != null) {
                ps.setInt(5, comment.getParentCommentId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, comment.getStatus().name());
            ps.setInt(7, comment.getId());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    comment.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    return comment;
                }
                throw new EntityNotFoundException("Comment not found in PostgreSQL with ID: " + comment.getId());
            }
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL update() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Comment> incrementLikes(int id) {
        String sql = """
            UPDATE comments
            SET likes_count = likes_count + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
            """;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL incrementLikes() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM comments WHERE id = ?";

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL deleteById() failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM comments";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new RepositoryException("PostgreSQL count() failed: " + ex.getMessage(), ex);
        }
    }

    // [EN] Maps a single JDBC ResultSet row into a Comment domain object
    // [RU] Преобразует одну строку JDBC ResultSet в доменный объект Comment
    private Comment mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        int postId = rs.getInt("post_id");
        String author = rs.getString("author_username");
        String content = rs.getString("content");
        int likes = rs.getInt("likes_count");
        int rawParent = rs.getInt("parent_comment_id");
        Integer parentId = rs.wasNull() ? null : rawParent;
        CommentStatus status = CommentStatus.fromString(rs.getString("status"));
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");

        return new Comment(
            id,
            postId,
            author,
            content,
            likes,
            parentId,
            status,
            createdTs != null ? createdTs.toLocalDateTime() : LocalDateTime.now(),
            updatedTs != null ? updatedTs.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
