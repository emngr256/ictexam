package kz.ku.ict.social.config;

/**
 * [EN] Centralized configuration holder for PostgreSQL and MongoDB connections.
 *      Reads overrides from environment variables if present, otherwise uses local defaults.
 * [RU] Централизованный класс конфигурации для подключений к PostgreSQL и MongoDB.
 *      Считывает значения из переменных окружения или использует локальные настройки по умолчанию.
 */
public final class DatabaseConfig {

    // [EN] Private constructor prevents instantiation of utility config class
    // [RU] Приватный конструктор запрещает создание экземпляров утилитного класса
    private DatabaseConfig() {
    }

    // [EN] Default PostgreSQL JDBC connection settings
    // [RU] Настройки JDBC-подключения к PostgreSQL по умолчанию
    public static String getPostgresUrl() {
        return envOrDefault("PG_URL", "jdbc:postgresql://localhost:5432/social_media_db");
    }

    public static String getPostgresUser() {
        return envOrDefault("PG_USER", "postgres");
    }

    public static String getPostgresPassword() {
        return envOrDefault("PG_PASSWORD", "1234");
    }

    // [EN] Default MongoDB connection URI, database name, and collection name
    // [RU] URI подключения, имя базы данных и коллекции MongoDB по умолчанию
    public static String getMongoUri() {
        return envOrDefault("MONGO_URI", "mongodb://localhost:27017");
    }

    public static String getMongoDatabase() {
        return envOrDefault("MONGO_DB", "social_media_db");
    }

    public static String getMongoCollection() {
        return envOrDefault("MONGO_COLLECTION", "comments");
    }

    // [EN] Helper that returns a non-blank environment variable or fallback value
    // [RU] Вспомогательный метод, возвращающий переменную окружения или значение по умолчанию
    private static String envOrDefault(String key, String defaultValue) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : defaultValue;
    }
}
