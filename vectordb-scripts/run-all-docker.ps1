# BS4S Vector Database Migration Script (Docker)
# Usage: .\run-all-docker.ps1

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "BS4S Vector Database Migrations (Docker)" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

$CONTAINER_NAME = "meadow-postgres"
$DB_NAME = "meadow"
$DB_USER = "postgres"

# Check if Docker is running
try {
    docker ps | Out-Null
} catch {
    Write-Host "ERROR: Docker is not running or not accessible!" -ForegroundColor Red
    Write-Host "Please start Docker Desktop and try again." -ForegroundColor Red
    exit 1
}

# Check if container is running
$containerRunning = docker ps --format "{{.Names}}" | Select-String -Pattern $CONTAINER_NAME

if (-not $containerRunning) {
    Write-Host "ERROR: Container $CONTAINER_NAME is not running!" -ForegroundColor Red
    Write-Host "Start it with: docker-compose up -d" -ForegroundColor Red
    exit 1
}

# Migration files in order
$migrations = @(
    "001_install_pgvector.sql",
    "002_create_user_embeddings.sql",
    "003_create_indexes.sql",
    "004_create_triggers.sql"
)

Write-Host ""
Write-Host "Running migrations inside Docker container: $CONTAINER_NAME" -ForegroundColor Yellow
Write-Host "Database: $DB_NAME" -ForegroundColor Yellow
Write-Host ""
Read-Host "Press Enter to continue or Ctrl+C to cancel"
Write-Host ""

foreach ($migration in $migrations) {
    Write-Host "Running: $migration" -ForegroundColor Green
    
    $filePath = Join-Path "vector-migrations" $migration
    
    # Execute SQL file inside Docker container
    Get-Content $filePath | docker exec -i $CONTAINER_NAME psql -U $DB_USER -d $DB_NAME
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "[SUCCESS] $migration completed successfully" -ForegroundColor Green
    } else {
        Write-Host "[FAILED] $migration failed" -ForegroundColor Red
        exit 1
    }
    Write-Host ""
}

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "All migrations completed successfully!" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan