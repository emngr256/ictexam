package kz.ku.ict.social.model;

/**
 * [EN] Enumeration of possible lifecycle and moderation states for a social media comment.
 * [RU] Перечисление возможных состояний жизненного цикла и модерации комментария в соцсети.
 */
public enum CommentStatus {
    // [EN] Normal published comment / [RU] Обычный опубликованный комментарий
    ACTIVE,
    // [EN] Comment modified by its author / [RU] Комментарий, отредактированный автором
    EDITED,
    // [EN] Comment flagged for moderator review / [RU] Комментарий, отмеченный для проверки модератором
    FLAGGED,
    // [EN] Comment hidden from public feed / [RU] Комментарий, скрытый из публичной ленты
    HIDDEN;

    /**
     * [EN] Safely parses a status string (case-insensitive) into CommentStatus.
     * [RU] Безопасно преобразует строку статуса (без учета регистра) в CommentStatus.
     */
    public static CommentStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return ACTIVE;
        }
        try {
            return CommentStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Invalid comment status '" + value + "'. Allowed: ACTIVE, EDITED, FLAGGED, HIDDEN"
            );
        }
    }
}
