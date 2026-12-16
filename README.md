# Social Media Comment Management System (Topic #7)

**Course:** Information and Communication Technologies (Creative Exam)  
**University:** NpLC «Manash Kozybayev North Kazakhstan University»  
**Student:** Alan Bekmukhambetov (ID: `10624199`, Group: `ISU-24-1a(US)`)  
**Topic №7:** Comment in a Social Media App  
**Commission:** Chairman Celal Ceken, Advisor/Secretary Semenyuk Vladislav  
**GitHub Repository:** https://github.com/emngr256/ictexam

---

## Project Structure

- `database/postgres/init.sql` — PostgreSQL schema (`comments` table with `id` + 8 domain attributes, constraints, indexes, and seed data).
- `database/mongodb/init.js` — MongoDB initialization script (`social_media_db`, `comments` collection with JSON Schema validator, `counters` collection, and seed data).
- `java-app/` — Java 17+ console application implementing OOP (`BaseEntity`, `Comment`, `CommentStatus`) and the **Repository Pattern** (`CrudRepository`, `CommentRepository`, `PostgresCommentRepository`, `MongoCommentRepository`, `CommentService`) with live backend switching.
- `web-app/` — Node.js + Express + PostgreSQL REST API (`/items`, `/items/:id`) and HTML/CSS/JS CRUD frontend.
- `docs/` — PlantUML diagram sources (`.puml`) and generated PNG diagrams/screenshots.
- `AlanBekmukhambetov-CreativeExam-Report.docx` — Full academic project report.

---

## Quick Start

### 1. Initialize PostgreSQL Database
Using Node.js helper (recommended):
```powershell
cd web-app
npm install
npm run setup-db
```
Or directly via `psql`:
```powershell
psql -U postgres -d social_media_db -f database/postgres/init.sql
```

### 2. Initialize MongoDB (optional when MongoDB Server is running on `localhost:27017`)
```powershell
mongosh social_media_db database/mongodb/init.js
```

### 3. Run the Java Repository Pattern Application
Bundled driver JARs are included in `java-app/lib/`, so no build tool installation is required:
```powershell
cd java-app
powershell -ExecutionPolicy Bypass -File .\run.ps1
```
Run automated CRUD verification:
```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 --demo
```

### 4. Run the Node.js Web Application
```powershell
cd web-app
npm start
```
Open **http://localhost:3000** in your browser.

---

## REST API Endpoints

- `GET /items` — List all comments (supports `?post_id=` and `?status=` query filters)
- `GET /items/:id` — Retrieve a single comment by ID
- `POST /items` — Create a new comment
- `PUT /items/:id` — Full update of an existing comment
- `PATCH /items/:id` — Partial update or atomic like (`{"increment_like": true}`)
- `DELETE /items/:id` — Delete a comment by ID
