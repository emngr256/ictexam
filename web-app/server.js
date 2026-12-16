// ============================================================================
// [EN] server.js - Express REST API and static frontend host for Topic #7:
//      Comment in a Social Media App.
//      Required endpoints: GET /items, GET /items/:id, POST /items,
//      PUT /items/:id, PATCH /items/:id, DELETE /items/:id
// [RU] server.js - REST API на Express и раздача веб-интерфейса для Темы №7:
//      Комментарий в социальной сети.
//      Обязательные маршруты: GET /items, GET /items/:id, POST /items,
//      PUT /items/:id, PATCH /items/:id, DELETE /items/:id
// ============================================================================

const express = require('express');
const path = require('path');
const { pool } = require('./db');

const app = express();
const PORT = Number(process.env.PORT || 3000);
const ALLOWED_STATUSES = ['ACTIVE', 'EDITED', 'FLAGGED', 'HIDDEN'];

// [EN] Parse incoming JSON bodies and serve static frontend files from ./public
// [RU] Разбор входящего JSON и раздача статических файлов из папки ./public
app.use(express.json());
app.use(express.static(path.join(__dirname, 'public')));

// [EN] Helper to parse and validate positive integer route parameter :id
// [RU] Вспомогательная функция для проверки положительного числового параметра :id
function parsePositiveId(rawId) {
  const num = Number(rawId);
  if (!Number.isInteger(num) || num <= 0) {
    return null;
  }
  return num;
}

// [EN] Normalizes author username so it always starts with '@'
// [RU] Нормализует имя автора, добавляя префикс '@' при отсутствии
function normalizeAuthor(rawAuthor) {
  const trimmed = String(rawAuthor || '').trim();
  if (trimmed.length < 2) {
    return null;
  }
  return trimmed.startsWith('@') ? trimmed : `@${trimmed}`;
}

// [EN] GET /items - List all comments (supports optional ?post_id= and ?status= filters)
// [RU] GET /items - Получить все комментарии (поддерживает фильтры ?post_id= и ?status=)
app.get('/items', async (req, res, next) => {
  try {
    const conditions = [];
    const params = [];

    if (req.query.post_id !== undefined && req.query.post_id !== '') {
      const postId = parsePositiveId(req.query.post_id);
      if (!postId) {
        return res.status(400).json({ error: 'Query parameter post_id must be a positive integer.' });
      }
      params.push(postId);
      conditions.push(`post_id = $${params.length}`);
    }

    if (req.query.status !== undefined && req.query.status !== '') {
      const status = String(req.query.status).trim().toUpperCase();
      if (!ALLOWED_STATUSES.includes(status)) {
        return res.status(400).json({ error: `Invalid status. Allowed: ${ALLOWED_STATUSES.join(', ')}` });
      }
      params.push(status);
      conditions.push(`status = $${params.length}`);
    }

    const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
    const sql = `
      SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
      FROM comments
      ${whereClause}
      ORDER BY id ASC
    `;

    const result = await pool.query(sql, params);
    res.status(200).json(result.rows);
  } catch (err) {
    next(err);
  }
});

// [EN] GET /items/:id - Retrieve a single comment by ID
// [RU] GET /items/:id - Получить один комментарий по ID
app.get('/items/:id', async (req, res, next) => {
  try {
    const id = parsePositiveId(req.params.id);
    if (!id) {
      return res.status(400).json({ error: 'Invalid comment ID. Must be a positive integer.' });
    }

    const result = await pool.query(
      `SELECT id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at
       FROM comments WHERE id = $1`,
      [id]
    );

    if (result.rowCount === 0) {
      return res.status(404).json({ error: `Comment with id=${id} not found.` });
    }
    res.status(200).json(result.rows[0]);
  } catch (err) {
    next(err);
  }
});

// [EN] POST /items - Create a new comment in PostgreSQL
// [RU] POST /items - Создать новый комментарий в PostgreSQL
app.post('/items', async (req, res, next) => {
  try {
    const { post_id, author_username, content, likes_count, parent_comment_id, status } = req.body;

    const postId = parsePositiveId(post_id);
    if (!postId) {
      return res.status(400).json({ error: 'post_id is required and must be a positive integer.' });
    }

    const author = normalizeAuthor(author_username);
    if (!author) {
      return res.status(400).json({ error: 'author_username is required (at least 2 characters).' });
    }

    const text = typeof content === 'string' ? content.trim() : '';
    if (!text) {
      return res.status(400).json({ error: 'content is required and cannot be empty.' });
    }

    const likes = likes_count !== undefined && likes_count !== null ? Number(likes_count) : 0;
    if (!Number.isInteger(likes) || likes < 0) {
      return res.status(400).json({ error: 'likes_count must be a non-negative integer.' });
    }

    let parentId = null;
    if (parent_comment_id !== undefined && parent_comment_id !== null && parent_comment_id !== '') {
      parentId = parsePositiveId(parent_comment_id);
      if (!parentId) {
        return res.status(400).json({ error: 'parent_comment_id must be a positive integer.' });
      }
    }

    const commentStatus = status ? String(status).trim().toUpperCase() : 'ACTIVE';
    if (!ALLOWED_STATUSES.includes(commentStatus)) {
      return res.status(400).json({ error: `Invalid status. Allowed: ${ALLOWED_STATUSES.join(', ')}` });
    }

    const result = await pool.query(
      `INSERT INTO comments (post_id, author_username, content, likes_count, parent_comment_id, status)
       VALUES ($1, $2, $3, $4, $5, $6)
       RETURNING id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at`,
      [postId, author, text, likes, parentId, commentStatus]
    );

    res.status(201).json(result.rows[0]);
  } catch (err) {
    next(err);
  }
});

// [EN] PUT /items/:id - Full update of an existing comment record
// [RU] PUT /items/:id - Полное обновление существующей записи комментария
app.put('/items/:id', async (req, res, next) => {
  try {
    const id = parsePositiveId(req.params.id);
    if (!id) {
      return res.status(400).json({ error: 'Invalid comment ID. Must be a positive integer.' });
    }

    const { post_id, author_username, content, likes_count, parent_comment_id, status } = req.body;
    const postId = parsePositiveId(post_id);
    const author = normalizeAuthor(author_username);
    const text = typeof content === 'string' ? content.trim() : '';
    const likes = likes_count !== undefined ? Number(likes_count) : 0;
    const commentStatus = status ? String(status).trim().toUpperCase() : 'EDITED';

    if (!postId || !author || !text || !Number.isInteger(likes) || likes < 0) {
      return res.status(400).json({
        error: 'PUT /items/:id requires valid post_id, author_username, content, and non-negative likes_count.'
      });
    }
    if (!ALLOWED_STATUSES.includes(commentStatus)) {
      return res.status(400).json({ error: `Invalid status. Allowed: ${ALLOWED_STATUSES.join(', ')}` });
    }

    let parentId = null;
    if (parent_comment_id !== undefined && parent_comment_id !== null && parent_comment_id !== '') {
      parentId = parsePositiveId(parent_comment_id);
      if (!parentId || parentId === id) {
        return res.status(400).json({ error: 'parent_comment_id must be a valid positive integer different from id.' });
      }
    }

    const result = await pool.query(
      `UPDATE comments
       SET post_id = $1,
           author_username = $2,
           content = $3,
           likes_count = $4,
           parent_comment_id = $5,
           status = $6,
           updated_at = CURRENT_TIMESTAMP
       WHERE id = $7
       RETURNING id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at`,
      [postId, author, text, likes, parentId, commentStatus, id]
    );

    if (result.rowCount === 0) {
      return res.status(404).json({ error: `Comment with id=${id} not found.` });
    }
    res.status(200).json(result.rows[0]);
  } catch (err) {
    next(err);
  }
});

// [EN] PATCH /items/:id - Partial update (content, status, or increment_like: true)
// [RU] PATCH /items/:id - Частичное обновление (текст, статус или increment_like: true)
app.patch('/items/:id', async (req, res, next) => {
  try {
    const id = parsePositiveId(req.params.id);
    if (!id) {
      return res.status(400).json({ error: 'Invalid comment ID. Must be a positive integer.' });
    }

    // [EN] Shortcut for atomic +1 like action from the web interface
    // [RU] Удобный режим для атомарного добавления +1 лайка из веб-интерфейса
    if (req.body.increment_like === true) {
      const likeRes = await pool.query(
        `UPDATE comments
         SET likes_count = likes_count + 1, updated_at = CURRENT_TIMESTAMP
         WHERE id = $1
         RETURNING id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at`,
        [id]
      );
      if (likeRes.rowCount === 0) {
        return res.status(404).json({ error: `Comment with id=${id} not found.` });
      }
      return res.status(200).json(likeRes.rows[0]);
    }

    const existing = await pool.query('SELECT * FROM comments WHERE id = $1', [id]);
    if (existing.rowCount === 0) {
      return res.status(404).json({ error: `Comment with id=${id} not found.` });
    }
    const row = existing.rows[0];

    const nextPostId = req.body.post_id !== undefined ? parsePositiveId(req.body.post_id) : row.post_id;
    const nextAuthor = req.body.author_username !== undefined ? normalizeAuthor(req.body.author_username) : row.author_username;
    const nextContent = req.body.content !== undefined ? String(req.body.content).trim() : row.content;
    const nextLikes = req.body.likes_count !== undefined ? Number(req.body.likes_count) : row.likes_count;
    const nextStatus = req.body.status !== undefined ? String(req.body.status).trim().toUpperCase() : row.status;

    if (!nextPostId || !nextAuthor || !nextContent || !Number.isInteger(nextLikes) || nextLikes < 0 || !ALLOWED_STATUSES.includes(nextStatus)) {
      return res.status(400).json({ error: 'Invalid partial update fields.' });
    }

    const updated = await pool.query(
      `UPDATE comments
       SET post_id = $1, author_username = $2, content = $3, likes_count = $4, status = $5, updated_at = CURRENT_TIMESTAMP
       WHERE id = $6
       RETURNING id, post_id, author_username, content, likes_count, parent_comment_id, status, created_at, updated_at`,
      [nextPostId, nextAuthor, nextContent, nextLikes, nextStatus, id]
    );

    res.status(200).json(updated.rows[0]);
  } catch (err) {
    next(err);
  }
});

// [EN] DELETE /items/:id - Delete a comment by ID
// [RU] DELETE /items/:id - Удалить комментарий по ID
app.delete('/items/:id', async (req, res, next) => {
  try {
    const id = parsePositiveId(req.params.id);
    if (!id) {
      return res.status(400).json({ error: 'Invalid comment ID. Must be a positive integer.' });
    }

    const result = await pool.query(
      'DELETE FROM comments WHERE id = $1 RETURNING id, post_id, author_username',
      [id]
    );

    if (result.rowCount === 0) {
      return res.status(404).json({ error: `Comment with id=${id} not found.` });
    }
    res.status(200).json({
      message: `Comment #${id} deleted successfully.`,
      deleted: result.rows[0]
    });
  } catch (err) {
    next(err);
  }
});

// [EN] Global error-handling middleware translating PostgreSQL error codes into HTTP statuses
// [RU] Глобальный обработчик ошибок, преобразующий коды ошибок PostgreSQL в HTTP-статусы
app.use((err, req, res, _next) => {
  if (err.code === '23503') {
    return res.status(409).json({ error: 'Foreign key constraint failed (parent_comment_id does not exist).' });
  }
  if (err.code === '23514' || err.code === '22P02') {
    return res.status(400).json({ error: 'Database validation error: ' + err.message });
  }
  console.error('[SERVER ERROR]', err);
  res.status(500).json({ error: 'Internal server error.' });
});

app.listen(PORT, () => {
  console.log(`Social Media Comment API running at http://localhost:${PORT}`);
});
