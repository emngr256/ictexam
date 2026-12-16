package kz.ku.ict.social.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * [EN] Domain entity representing a Comment in a Social Media Application (Topic #7).
 *      Demonstrates encapsulation via private fields, validated setters, and inheritance from BaseEntity.
 * [RU] Доменная сущность, представляющая комментарий в социальной сети (Тема №7).
 *      Демонстрирует инкапсуляцию через приватные поля, валидацию в сеттерах и наследование от BaseEntity.
 */
public class Comment extends BaseEntity {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // [EN] ID of the social media post that this comment is attached to
    // [RU] ID поста в социальной сети, к которому прикреплен комментарий
    private int postId;

    // [EN] Username / handle of the comment author (e.g., "@alan_b")
    // [RU] Никнейм автора комментария (например, "@alan_b")
    private String authorUsername;

    // [EN] Text content of the comment
    // [RU] Текстовое содержимое комментария
    private String content;

    // [EN] Total number of likes on the comment (>= 0)
    // [RU] Общее количество лайков под комментарием (>= 0)
    private int likesCount;

    // [EN] Optional ID of a parent comment when this comment is a reply (nullable)
    // [RU] Необязательный ID родительского комментария, если это ответ (может быть null)
    private Integer parentCommentId;

    // [EN] Moderation / lifecycle status of the comment
    // [RU] Статус модерации / жизненного цикла комментария
    private CommentStatus status;

    /**
     * [EN] Constructor for creating a new unsaved comment with default 0 likes and ACTIVE status.
     * [RU] Конструктор для создания нового комментария (0 лайков и статус ACTIVE по умолчанию).
     */
    public Comment(int postId, String authorUsername, String content) {
        this(null, postId, authorUsername, content, 0, null, CommentStatus.ACTIVE, null, null);
    }

    /**
     * [EN] Constructor for creating a new comment with explicit parent reply ID.
     * [RU] Конструктор для создания нового комментария с указанием родительского ID (ответа).
     */
    public Comment(int postId, String authorUsername, String content, Integer parentCommentId) {
        this(null, postId, authorUsername, content, 0, parentCommentId, CommentStatus.ACTIVE, null, null);
    }

    /**
     * [EN] Full constructor used when loading an existing comment record from PostgreSQL or MongoDB.
     * [RU] Полный конструктор для восстановления существующего комментария из PostgreSQL или MongoDB.
     */
    public Comment(
        Integer id,
        int postId,
        String authorUsername,
        String content,
        int likesCount,
        Integer parentCommentId,
        CommentStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) {
        super(id, createdAt, updatedAt);
        setPostId(postId);
        setAuthorUsername(authorUsername);
        setContent(content);
        setLikesCount(likesCount);
        setParentCommentId(parentCommentId);
        setStatus(status != null ? status : CommentStatus.ACTIVE);
    }

    @Override
    public String getEntityType() {
        return "SocialMediaComment";
    }

    // [EN] Increments the like counter by 1 and updates the modification timestamp
    // [RU] Увеличивает счетчик лайков на 1 и обновляет время изменения
    public void incrementLikes() {
        this.likesCount++;
        touchUpdatedAt();
    }

    public int getPostId() {
        return postId;
    }

    public void setPostId(int postId) {
        if (postId <= 0) {
            throw new IllegalArgumentException("postId must be greater than 0 / postId должен быть больше 0");
        }
        this.postId = postId;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        if (authorUsername == null || authorUsername.trim().length() < 2) {
            throw new IllegalArgumentException(
                "authorUsername must be at least 2 characters / Имя автора должно содержать не менее 2 символов"
            );
        }
        String trimmed = authorUsername.trim();
        // [EN] Normalize handle prefix if missing '@'
        // [RU] Нормализуем префикс '@' у имени пользователя при необходимости
        this.authorUsername = trimmed.startsWith("@") ? trimmed : "@" + trimmed;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Comment content cannot be empty / Текст комментария не может быть пустым");
        }
        this.content = content.trim();
    }

    public int getLikesCount() {
        return likesCount;
    }

    public void setLikesCount(int likesCount) {
        if (likesCount < 0) {
            throw new IllegalArgumentException("likesCount cannot be negative / Количество лайков не может быть отрицательным");
        }
        this.likesCount = likesCount;
    }

    public Integer getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(Integer parentCommentId) {
        if (parentCommentId != null && parentCommentId <= 0) {
            throw new IllegalArgumentException("parentCommentId must be positive / parentCommentId должен быть положительным");
        }
        this.parentCommentId = parentCommentId;
    }

    public CommentStatus getStatus() {
        return status;
    }

    public void setStatus(CommentStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status cannot be null / Статус не может быть null");
        }
        this.status = status;
    }

    /**
     * [EN] Formats the comment as a readable single-line summary for console tables.
     * [RU] Форматирует комментарий в читаемую однострочную сводку для консольной таблицы.
     */
    public String toFormattedRow() {
        String preview = content.length() > 48 ? content.substring(0, 45) + "..." : content;
        String replyTag = (parentCommentId != null) ? " (reply to #" + parentCommentId + ")" : "";
        return String.format(
            "ID=%-3d | Post=#%-4d | %-15s | Likes=%-3d | %-7s | %s%s",
            getId() == null ? 0 : getId(),
            postId,
            authorUsername,
            likesCount,
            status,
            preview,
            replyTag
        );
    }

    @Override
    public String toString() {
        return "Comment{" +
            "id=" + getId() +
            ", postId=" + postId +
            ", authorUsername='" + authorUsername + '\'' +
            ", content='" + content + '\'' +
            ", likesCount=" + likesCount +
            ", parentCommentId=" + parentCommentId +
            ", status=" + status +
            ", createdAt=" + (getCreatedAt() != null ? getCreatedAt().format(DISPLAY_FMT) : "null") +
            ", updatedAt=" + (getUpdatedAt() != null ? getUpdatedAt().format(DISPLAY_FMT) : "null") +
            '}';
    }
}
