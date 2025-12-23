#!/bin/bash

# BS4S Vector Database Migration Script
# Usage: ./run-all.sh

set -e  # Exit on error

echo "=========================================="
echo "BS4S Vector Database Migrations"
echo "=========================================="

# Load environment variables from .env file
if [ -f .env ]; then
    echo "Loading configuration from .env file..."
    export $(cat .env | grep -v '^#' | xargs)
else
    echo "ERROR: .env file not found!"
    echo "Please copy .env.example to .env and configure your credentials."
    exit 1
fi

# Verify required variables
if [ -z "$DB_HOST" ] || [ -z "$DB_PORT" ] || [ -z "$DB_NAME" ] || [ -z "$DB_USER" ] || [ -z "$DB_PASSWORD" ]; then
    echo "ERROR: Missing required environment variables in .env file"
    echo "Required: DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD"
    exit 1
fi

export PGPASSWORD="$DB_PASSWORD"

# Migration files in order
MIGRATIONS=(
    "001_install_pgvector.sql"
    "002_create_user_embeddings.sql"
    "003_create_indexes.sql"
    "004_create_triggers.sql"
)

echo ""
echo "Target database: $DB_NAME@$DB_HOST:$DB_PORT"
echo "User: $DB_USER"
echo ""
read -p "Press Enter to continue or Ctrl+C to cancel..."
echo ""

# Run each migration
for migration in "${MIGRATIONS[@]}"; do
    echo "Running: $migration"
    psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -f "vector-migrations/$migration"
    
    if [ $? -eq 0 ]; then
        echo "[SUCCESS] $migration completed successfully"
    else
        echo "[FAILED] $migration failed"
        unset PGPASSWORD
        exit 1
    fi
    echo ""
done

unset PGPASSWORD

echo "=========================================="
echo "All migrations completed successfully!"
echo "=========================================="