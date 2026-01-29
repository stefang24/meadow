# BS4S Vector Database Scripts

This folder contains SQL migrations for the pgvector-based recommendation system.

## Prerequisites

- PostgreSQL 12+ with pgvector extension support
- `psql` command-line tool installed
- Existing `users` table in the database

## Setup

1. **Copy the environment template:**
```bash
   cp .env.example .env
```

2. **Edit `.env` with your credentials:**
```bash
   # For local PostgreSQL
   DB_HOST=localhost
   DB_PORT=5432
   DB_NAME=bs4s_db
   DB_USER=postgres
   DB_PASSWORD=your_password

   # For Docker
   DB_HOST=bs4s-postgres    # Your Docker container name
   DB_PORT=5432
   DB_NAME=bs4s_db
   DB_USER=postgres
   DB_PASSWORD=your_docker_password
```

3. **Run the migrations:**

   **Linux/Mac:**
```bash
   ./run-all.sh
```

   **Windows PowerShell:**
```powershell
   .\run-all.ps1
```

## What to Configure in .env

| Variable | Description | Example |
|----------|-------------|---------|
| `DB_HOST` | Database host (localhost or Docker container name) | `localhost` or `bs4s-postgres` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | Database name | `bs4s_db` |
| `DB_USER` | Database user | `postgres` |
| `DB_PASSWORD` | Database password | `your_password` |

## Docker Users

If using Docker, your `.env` should look like:
```bash
DB_HOST=bs4s-postgres    # Match your docker-compose service name
DB_PORT=5432
DB_NAME=bs4s_db
DB_USER=postgres
DB_PASSWORD=your_docker_password
```

## Manual Migration (Alternative)

If you prefer to run migrations manually:
```bash
# Load environment variables
source .env  # Linux/Mac
# or
Get-Content .env | ForEach-Object { ... }  # PowerShell

# Run migrations
psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -f vector-migrations/001_install_pgvector.sql
psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -f vector-migrations/002_create_user_embeddings.sql
psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -f vector-migrations/003_create_indexes.sql
psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -f vector-migrations/004_create_triggers.sql
```

## Verify Installation
```sql
-- Check extension
SELECT extname, extversion FROM pg_extension WHERE extname = 'vector';

-- Check table
\d user_embeddings

-- Check indexes
SELECT indexname FROM pg_indexes WHERE tablename = 'user_embeddings';
```

## Security Notes

- **NEVER commit `.env` to Git!** (It's in `.gitignore`)
- Only commit `.env.example` as a template
- Keep your database credentials secure

## Rollback

To drop everything:
```sql
DROP TABLE IF EXISTS user_embeddings CASCADE;
DROP EXTENSION IF EXISTS vector CASCADE;
```