package kz.ku.ict.social.service;

import kz.ku.ict.social.exception.EntityNotFoundException;
import kz.ku.ict.social.model.Comment;
import kz.ku.ict.social.model.CommentStatus;
import kz.ku.ict.social.repository.CommentRepository;

import java.util.List;

/**
 * [EN] Business logic service for managing Social Media Comments.
 *      Depends ONLY on the {@link CommentRepository} abstraction, never on PostgreSQL or MongoDB classes.
 *      This proves the Dependency Inversion Principle and allows runtime repository switching
 *      without modifying a single line of business logic.
 * [RU] Сервисный слой бизнес-логики для управления комментариями в социальной сети.
 *      Зависит ТОЛЬКО от абстракции {@link CommentRepository}, не зная о PostgreSQL или MongoDB.
 *      Это реализует принцип инверсии зависимостей и позволяет переключать БД без изменения логики.
 */
public class CommentService {

    // [EN] Polymorphic repository reference (can hold PostgresCommentRepository or MongoCommentRepository)
    // [RU] Полиморфная ссылка на репозиторий (может хранить PostgresCommentRepository или MongoCommentRepository)
    private CommentRepository repository;

    /**
     * [EN] Constructor injection of the repository implementation.
     * [RU] Внедрение реализации репозитория через конструктор.
     */
    public CommentService(CommentRepository repository) {
        setRepository(repository);
    }

    /**
     * [EN] Switches the active repository implementation at runtime without altering business methods.
     * [RU] Переключает активную реализацию репозитория во время выполнения без изменения бизнес-методов.
     */
    public void setRepository(CommentRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null / Репозиторий не может быть null");
        }
        this.repository = repository;
    }

    public String getActiveBackendName() {
        return repository.getBackendName();
    }

    /**
     * [EN] Creates and persists a new social media comment.
     * [RU] Создает и сохраняет новый комментарий в социальной сети.
     */
    public Comment createComment(int postId, String authorUsername, String content, Integer parentCommentId) {
        if (parentCommentId != null && repository.findById(parentCommentId).isEmpty()) {
            throw new EntityNotFoundException(
                "Parent comment #" + parentCommentId + " does not exist in " + repository.getBackendName()
            );
        }
        Comment comment = new Comment(postId, authorUsername, content, parentCommentId);
        return repository.save(comment);
    }

    /**
     * [EN] Retrieves a comment by ID or throws EntityNotFoundException if missing.
     * [RU] Получает комментарий по ID или выбрасывает EntityNotFoundException, если он не найден.
     */
    public Comment getCommentById(int id) {
        return repository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Comment not found with ID: " + id));
    }

    /**
     * [EN] Returns all comments from the active repository.
     * [RU] Возвращает все комментарии из активного репозитория.
     */
    public List<Comment> getAllComments() {
        return repository.findAll();
    }

    /**
     * [EN] Returns all comments for a given post ID.
     * [RU] Возвращает все комментарии для указанного ID поста.
     */
    public List<Comment> getCommentsByPostId(int postId) {
        if (postId <= 0) {
            throw new IllegalArgumentException("postId must be positive / postId должен быть положительным");
        }
        return repository.findByPostId(postId);
    }

    /**
     * [EN] Returns all comments authored by the given username.
     * [RU] Возвращает все комментарии указанного пользователя.
     */
    public List<Comment> getCommentsByAuthor(String authorUsername) {
        if (authorUsername == null || authorUsername.isBlank()) {
            throw new IllegalArgumentException("Author username cannot be blank / Имя автора не может быть пустым");
        }
        return repository.findByAuthor(authorUsername);
    }

    /**
     * [EN] Updates a comment's text content and/or moderation status.
     *      Automatically marks status as EDITED if content changed and no explicit status was provided.
     * [RU] Обновляет текст комментария и/или его статус модерации.
     *      Автоматически устанавливает статус EDITED при изменении текста, если статус не задан явно.
     */
    public Comment updateComment(int id, String newContent, CommentStatus newStatus) {
        Comment existing = getCommentById(id);

        if (newContent != null && !newContent.isBlank()) {
            existing.setContent(newContent);
            if (newStatus == null && existing.getStatus() == CommentStatus.ACTIVE) {
                existing.setStatus(CommentStatus.EDITED);
            }
        }
        if (newStatus != null) {
            existing.setStatus(newStatus);
        }

        return repository.update(existing);
    }

    /**
     * [EN] Increments the like counter for the specified comment ID.
     * [RU] Увеличивает счетчик лайков для комментария с указанным ID.
     */
    public Comment likeComment(int id) {
        return repository.incrementLikes(id)
            .orElseThrow(() -> new EntityNotFoundException("Comment not found with ID: " + id));
    }

    /**
     * [EN] Deletes a comment by ID; throws EntityNotFoundException if it does not exist.
     * [RU] Удаляет комментарий по ID; выбрасывает EntityNotFoundException, если запись не найдена.
     */
    public void deleteComment(int id) {
        boolean deleted = repository.deleteById(id);
        if (!deleted) {
            throw new EntityNotFoundException("Cannot delete — comment not found with ID: " + id);
        }
    }

    /**
     * [EN] Returns the total number of comments stored in the active repository.
     * [RU] Возвращает общее количество комментариев в активном репозитории.
     */
    public long countComments() {
        return repository.count();
    }
}
