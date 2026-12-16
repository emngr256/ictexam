package kz.ku.ict.social.repository;

import java.util.List;
import java.util.Optional;

/**
 * [EN] Generic Repository interface defining standard CRUD operations for any domain entity.
 *      Provides the foundational abstraction of the Repository Pattern.
 * [RU] Обобщенный интерфейс репозитория, определяющий стандартные CRUD-операции для любой сущности.
 *      Формирует базовую абстракцию паттерна «Репозиторий».
 *
 * @param <T>  [EN] Domain entity type / [RU] Тип доменной сущности
 * @param <ID> [EN] Identifier type / [RU] Тип идентификатора
 */
public interface CrudRepository<T, ID> {

    /**
     * [EN] Persists a new entity in the underlying data store and returns it with an assigned ID.
     * [RU] Сохраняет новую сущность в хранилище данных и возвращает ее с назначенным ID.
     */
    T save(T entity);

    /**
     * [EN] Retrieves an entity by its unique identifier.
     * [RU] Находит сущность по ее уникальному идентификатору.
     */
    Optional<T> findById(ID id);

    /**
     * [EN] Retrieves all entities stored in the repository.
     * [RU] Возвращает список всех сущностей из хранилища.
     */
    List<T> findAll();

    /**
     * [EN] Updates an existing entity in the repository.
     * [RU] Обновляет существующую сущность в репозитории.
     */
    T update(T entity);

    /**
     * [EN] Deletes an entity by its identifier; returns true if a record was removed.
     * [RU] Удаляет сущность по идентификатору; возвращает true, если запись была удалена.
     */
    boolean deleteById(ID id);

    /**
     * [EN] Returns the total number of records currently in the repository.
     * [RU] Возвращает общее количество записей в репозитории.
     */
    long count();
}
