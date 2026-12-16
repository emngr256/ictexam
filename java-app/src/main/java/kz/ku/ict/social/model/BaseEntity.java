package kz.ku.ict.social.model;

import java.time.LocalDateTime;

/**
 * [EN] Abstract base class representing a persistent domain entity with an ID and audit timestamps.
 *      Demonstrates OOP abstraction and inheritance for domain models.
 * [RU] Абстрактный базовый класс для сущности с идентификатором и временными метками аудита.
 *      Демонстрирует абстракцию и наследование ООП в модели предметной области.
 */
public abstract class BaseEntity {

    // [EN] Unique entity identifier (null before persistence, assigned by database on insert)
    // [RU] Уникальный идентификатор сущности (null до сохранения, назначается БД при вставке)
    private Integer id;

    // [EN] Timestamp when the entity was originally created
    // [RU] Дата и время первоначального создания сущности
    private LocalDateTime createdAt;

    // [EN] Timestamp when the entity was last updated
    // [RU] Дата и время последнего обновления сущности
    private LocalDateTime updatedAt;

    // [EN] Protected default constructor initializing timestamps to current time
    // [RU] Защищенный конструктор по умолчанию, задающий текущее время создания и обновления
    protected BaseEntity() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    // [EN] Protected parameterized constructor used when hydrating an entity from storage
    // [RU] Защищенный конструктор с параметрами для восстановления сущности из хранилища
    protected BaseEntity(Integer id, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.createdAt = (createdAt != null) ? createdAt : LocalDateTime.now();
        this.updatedAt = (updatedAt != null) ? updatedAt : this.createdAt;
    }

    /**
     * [EN] Returns the logical name of the entity type (implemented by subclasses).
     * [RU] Возвращает логическое имя типа сущности (реализуется в подклассах).
     */
    public abstract String getEntityType();

    // [EN] Updates the modification timestamp to the current moment
    // [RU] Обновляет метку времени изменения на текущий момент
    public void touchUpdatedAt() {
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Entity ID must be positive / ID сущности должен быть положительным");
        }
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        if (createdAt != null) {
            this.createdAt = createdAt;
        }
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        if (updatedAt != null) {
            this.updatedAt = updatedAt;
        }
    }
}
