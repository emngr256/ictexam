// ============================================================================
// [EN] setup-db.js - Creates the 'social_media_db' database if missing and runs
//      database/postgres/init.sql to initialize the 'comments' table and seed data.
// [RU] setup-db.js - Создает базу данных 'social_media_db' при отсутствии и
//      выполняет database/postgres/init.sql для создания таблицы и тестовых данных.
// ============================================================================

const fs = require('fs');
const path = require('path');
const { Client } = require('pg');
const { dbConfig } = require('./db');

async function setupDatabase() {
  // [EN] Connect to default 'postgres' maintenance database first
  // [RU] Сначала подключаемся к системной базе 'postgres'
  const adminClient = new Client({
    host: dbConfig.host,
    port: dbConfig.port,
    user: dbConfig.user,
    password: dbConfig.password,
    database: 'postgres'
  });

  try {
    await adminClient.connect();
    const check = await adminClient.query(
      'SELECT 1 FROM pg_database WHERE datname = $1',
      [dbConfig.database]
    );

    if (check.rowCount === 0) {
      await adminClient.query(`CREATE DATABASE "${dbConfig.database}"`);
      console.log(`[OK] Created database "${dbConfig.database}".`);
    } else {
      console.log(`[INFO] Database "${dbConfig.database}" already exists.`);
    }
  } finally {
    await adminClient.end();
  }

  // [EN] Connect to target database and apply SQL schema + seed data
  // [RU] Подключаемся к целевой БД и применяем SQL-схему с начальными данными
  const appClient = new Client(dbConfig);
  try {
    await appClient.connect();
    const sqlPath = path.join(__dirname, '..', 'database', 'postgres', 'init.sql');
    const sql = fs.readFileSync(sqlPath, 'utf8');
    await appClient.query(sql);
    console.log('[OK] Schema and sample comments initialized from database/postgres/init.sql.');
  } finally {
    await appClient.end();
  }
}

setupDatabase().catch((err) => {
  console.error('[ERROR] Database setup failed:', err.message);
  process.exit(1);
});
