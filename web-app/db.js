// ============================================================================
// [EN] db.js - Creates a shared PostgreSQL connection pool for the Node.js API.
// [RU] db.js - Создает общий пул подключений к PostgreSQL для Node.js API.
// ============================================================================

const { Pool } = require('pg');

// [EN] Connection settings (override via environment variables if needed)
// [RU] Параметры подключения (при необходимости переопределяются через env)
const dbConfig = {
  host: process.env.PG_HOST || 'localhost',
  port: Number(process.env.PG_PORT || 5432),
  user: process.env.PG_USER || 'postgres',
  password: process.env.PG_PASSWORD || '1234',
  database: process.env.PG_DATABASE || 'social_media_db'
};

// [EN] Pool reuses open TCP connections across concurrent HTTP requests
// [RU] Пул переиспользует открытые TCP-соединения между HTTP-запросами
const pool = new Pool(dbConfig);

module.exports = { pool, dbConfig };
