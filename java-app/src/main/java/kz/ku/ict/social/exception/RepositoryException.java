package kz.ku.ict.social.exception;

/**
 * [EN] Runtime exception thrown when a database or repository operation fails.
 * [RU] Исключение времени выполнения, выбрасываемое при ошибке операции с базой данных или репозиторием.
 */
public class RepositoryException extends RuntimeException {

    public RepositoryException(String message) {
        super(message);
    }

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
