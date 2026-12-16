package kz.ku.ict.social.repository;

import kz.ku.ict.social.model.Comment;

import java.util.List;
import java.util.Optional;

/**
 * [EN] Domain-specific repository contract for Social Media Comments.
 *      Extends generic CRUD operations with comment-specific queries and atomic like updates.
 *      Business logic interacts exclusively with this interface, enabling polymorphic switching
 *      between PostgreSQL and MongoDB implementations.
 * [RU] Предметный контракт репозитория для комментариев социальной сети.
 *      Расширяет базовый CRUD специализированными запросами и атомарным увеличением лайков.
 *      Бизнес-логика работает только с этим интерфейсом, что обеспечивает полиморфное
 *      переключение между реализациями PostgreSQL и MongoDB.
 */
public interface CommentRepository extends CrudRepository<Comment, Integer>, AutoCloseable {

    /**
     * [EN] Finds all comments belonging to a specific social media post ID.
     * [RU] Находит все комментарии, относящиеся к определенному ID поста.
     */
    List<Comment> findByPostId(int postId);

    /**
     * [EN] Finds all comments written by a given author username (case-insensitive).
     * [RU] Находит все комментарии указанного автора (без учета регистра).
     */
    List<Comment> findByAuthor(String authorUsername);

    /**
     * [EN] Atomically increments the like counter of a comment by 1.
     * [RU] Атомарно увеличивает счетчик лайков комментария на 1.
     */
    Optional<Comment> incrementLikes(int id);

    /**
     * [EN] Returns the human-readable name of the active storage backend (e.g., "PostgreSQL", "MongoDB").
     * [RU] Возвращает читаемое название активного хранилища (например, "PostgreSQL", "MongoDB").
     */
    String getBackendName();

    /**
     * [EN] Verifies connectivity and ensures the backing schema/collection is ready.
     * [RU] Проверяет подключение и готовность таблицы или коллекции в базе данных.
     */
    void initializeStorage();

    @Override
    default void close() {
        // [EN] Default no-op for implementations without persistent client pools
        // [RU] Реализация по умолчанию для репозиториев без постоянного пула соединений
    }
}
