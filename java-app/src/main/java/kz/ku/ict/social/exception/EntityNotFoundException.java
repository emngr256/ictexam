package kz.ku.ict.social.exception;

/**
 * [EN] Runtime exception thrown when a requested entity ID cannot be found in the repository.
 * [RU] Исключение времени выполнения, выбрасываемое когда запрашиваемый ID сущности не найден в репозитории.
 */
public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(String message) {
        super(message);
    }
}
