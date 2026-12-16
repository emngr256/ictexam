// ============================================================================
// [EN] app.js - Frontend CRUD logic communicating with the Node.js REST API
//      (/items and /items/:id) using Fetch API and updating the DOM dynamically.
// [RU] app.js - Клиентская логика CRUD на JavaScript, взаимодействующая с
//      Node.js REST API (/items и /items/:id) через Fetch API.
// ============================================================================

const apiLog = document.getElementById('api-log');
const apiBadge = document.getElementById('api-badge');
const tbody = document.getElementById('comments-tbody');
const statTotal = document.getElementById('stat-total');
const statLikes = document.getElementById('stat-likes');

// [EN] Form elements / [RU] Элементы формы создания и редактирования
const form = document.getElementById('comment-form');
const formTitle = document.getElementById('form-title');
const submitBtn = document.getElementById('submit-btn');
const commentIdInput = document.getElementById('comment-id');
const postIdInput = document.getElementById('post-id');
const authorInput = document.getElementById('author-username');
const contentInput = document.getElementById('content');
const likesInput = document.getElementById('likes-count');
const parentIdInput = document.getElementById('parent-id');
const statusSelect = document.getElementById('status');

// [EN] Lookup and filter elements / [RU] Элементы поиска по ID и фильтрации
const lookupIdInput = document.getElementById('lookup-id');
const lookupResultDiv = document.getElementById('lookup-result');
const filterPostInput = document.getElementById('filter-post');
const filterStatusSelect = document.getElementById('filter-status');

// [EN] Cache of currently loaded comments for quick Edit pre-filling
// [RU] Кэш загруженных комментариев для быстрого заполнения формы редактирования
let currentComments = [];

/**
 * [EN] Executes an HTTP request via fetch() and logs status + JSON in the API Inspector.
 * [RU] Выполняет HTTP-запрос через fetch() и отображает статус и JSON в инспекторе API.
 */
async function apiRequest(method, url, body = null) {
  const options = {
    method,
    headers: { 'Content-Type': 'application/json' }
  };
  if (body !== null) {
    options.body = JSON.stringify(body);
  }

  const response = await fetch(url, options);
  const data = await response.json();

  apiBadge.textContent = `${method} ${url} -> ${response.status}`;
  apiBadge.className = `badge ${response.ok ? 'badge-ok' : 'badge-err'}`;
  apiLog.textContent = JSON.stringify(data, null, 2);

  if (!response.ok) {
    throw new Error(data.error || `HTTP ${response.status}`);
  }
  return data;
}

/**
 * [EN] Loads comments from GET /items (with optional query filters) and renders the table.
 * [RU] Загружает комментарии через GET /items (с учетом фильтров) и перерисовывает таблицу.
 */
async function loadComments() {
  const params = new URLSearchParams();
  if (filterPostInput.value.trim()) {
    params.append('post_id', filterPostInput.value.trim());
  }
  if (filterStatusSelect.value) {
    params.append('status', filterStatusSelect.value);
  }

  const query = params.toString();
  const url = query ? `/items?${query}` : '/items';

  try {
    const comments = await apiRequest('GET', url);
    currentComments = comments;
    renderCommentsTable(comments);
  } catch (err) {
    tbody.innerHTML = `<tr><td colspan="8" class="empty-cell">Error: ${escapeHtml(err.message)}</td></tr>`;
  }
}

/**
 * [EN] Renders rows and recalculates summary statistics in the header.
 * [RU] Отрисовывает строки таблицы и пересчитывает статистику в шапке.
 */
function renderCommentsTable(comments) {
  statTotal.textContent = String(comments.length);
  const totalLikes = comments.reduce((sum, item) => sum + Number(item.likes_count || 0), 0);
  statLikes.textContent = String(totalLikes);

  if (comments.length === 0) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty-cell">No comments match the current filter.</td></tr>';
    return;
  }

  tbody.innerHTML = comments.map((c) => `
    <tr>
      <td><strong>#${c.id}</strong></td>
      <td>Post #${c.post_id}</td>
      <td>${escapeHtml(c.author_username)}</td>
      <td>${escapeHtml(c.content)}</td>
      <td>${c.likes_count}</td>
      <td>${c.parent_comment_id ? `#${c.parent_comment_id}` : '&mdash;'}</td>
      <td><span class="status-pill status-${c.status}">${c.status}</span></td>
      <td>
        <div class="actions-cell">
          <button class="btn btn-like btn-sm" onclick="likeComment(${c.id})">+1 Like</button>
          <button class="btn btn-secondary btn-sm" onclick="startEdit(${c.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="deleteComment(${c.id})">Delete</button>
        </div>
      </td>
    </tr>
  `).join('');
}

// [EN] Handles Create (POST /items) and Update (PUT /items/:id) form submission
// [RU] Обрабатывает отправку формы для создания (POST /items) или обновления (PUT /items/:id)
form.addEventListener('submit', async (event) => {
  event.preventDefault();

  const payload = {
    post_id: Number(postIdInput.value),
    author_username: authorInput.value.trim(),
    content: contentInput.value.trim(),
    likes_count: Number(likesInput.value || 0),
    parent_comment_id: parentIdInput.value.trim() ? Number(parentIdInput.value) : null,
    status: statusSelect.value
  };

  const editingId = commentIdInput.value.trim();
  try {
    if (editingId) {
      await apiRequest('PUT', `/items/${editingId}`, payload);
    } else {
      await apiRequest('POST', '/items', payload);
    }
    resetForm();
    await loadComments();
  } catch (err) {
    alert(`Operation failed: ${err.message}`);
  }
});

// [EN] Populates the form with an existing comment's fields for editing
// [RU] Заполняет форму данными выбранного комментария для редактирования
window.startEdit = function startEdit(id) {
  const comment = currentComments.find((item) => item.id === id);
  if (!comment) return;

  commentIdInput.value = String(comment.id);
  postIdInput.value = String(comment.post_id);
  authorInput.value = comment.author_username;
  contentInput.value = comment.content;
  likesInput.value = String(comment.likes_count);
  parentIdInput.value = comment.parent_comment_id ? String(comment.parent_comment_id) : '';
  statusSelect.value = comment.status === 'ACTIVE' ? 'EDITED' : comment.status;

  formTitle.textContent = `Edit Comment #${comment.id}`;
  submitBtn.textContent = 'Update Comment (PUT)';
  window.scrollTo({ top: 0, behavior: 'smooth' });
};

// [EN] Sends PATCH /items/:id to increment likes_count atomically
// [RU] Отправляет PATCH /items/:id для атомарного увеличения счетчика лайков
window.likeComment = async function likeComment(id) {
  try {
    await apiRequest('PATCH', `/items/${id}`, { increment_like: true });
    await loadComments();
  } catch (err) {
    alert(`Like failed: ${err.message}`);
  }
};

// [EN] Sends DELETE /items/:id to remove a comment
// [RU] Отправляет DELETE /items/:id для удаления комментария
window.deleteComment = async function deleteComment(id) {
  if (!confirm(`Delete comment #${id}?`)) return;
  try {
    await apiRequest('DELETE', `/items/${id}`);
    await loadComments();
  } catch (err) {
    alert(`Delete failed: ${err.message}`);
  }
};

// [EN] Looks up a single comment via GET /items/:id
// [RU] Находит один комментарий по ID через GET /items/:id
document.getElementById('lookup-btn').addEventListener('click', async () => {
  const id = lookupIdInput.value.trim();
  if (!id) {
    alert('Enter a comment ID first.');
    return;
  }

  try {
    const c = await apiRequest('GET', `/items/${id}`);
    lookupResultDiv.className = 'lookup-result';
    lookupResultDiv.innerHTML = `
      <strong>#${c.id}</strong> (Post #${c.post_id}) &middot; <strong>${escapeHtml(c.author_username)}</strong>
      &middot; <span class="status-pill status-${c.status}">${c.status}</span><br />
      <span>${escapeHtml(c.content)}</span><br />
      <small>Likes: ${c.likes_count} | Created: ${new Date(c.created_at).toLocaleString()}</small>
    `;
  } catch (err) {
    lookupResultDiv.className = 'lookup-result';
    lookupResultDiv.textContent = `Not found: ${err.message}`;
  }
});

// [EN] Filter and refresh button handlers
// [RU] Обработчики кнопок фильтрации и обновления списка
document.getElementById('apply-filter-btn').addEventListener('click', loadComments);
document.getElementById('clear-filter-btn').addEventListener('click', () => {
  filterPostInput.value = '';
  filterStatusSelect.value = '';
  loadComments();
});
document.getElementById('refresh-btn').addEventListener('click', loadComments);
document.getElementById('reset-btn').addEventListener('click', resetForm);

function resetForm() {
  form.reset();
  commentIdInput.value = '';
  likesInput.value = '0';
  statusSelect.value = 'ACTIVE';
  formTitle.textContent = 'Create New Comment';
  submitBtn.textContent = 'Save Comment (POST)';
}

// [EN] Escapes HTML special characters to prevent XSS in dynamic rendering
// [RU] Экранирует спецсимволы HTML для защиты от XSS при динамическом выводе
function escapeHtml(text) {
  return String(text)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

// [EN] Initial load when page opens / [RU] Первичная загрузка при открытии страницы
loadComments();
