# BS4S Vector Database Migration Script (PowerShell)
# Usage: .\run-all.ps1

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "BS4S Vector Database Migrations" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

# Load environment variables from .env file
if (Test-Path .env) {
    Write-Host "Loading configuration from .env file..." -ForegroundColor Yellow
    
    Get-Content .env | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*)\s*=\s*(.*)$') {
            $name = $matches[1].Trim()
            $value = $matches[2].Trim()
            Set-Item -Path "env:$name" -Value $value
        }
    }
} else {
    Write-Host "ERROR: .env file not found!" -ForegroundColor Red
    Write-Host "Please copy .env.example to .env and configure your credentials." -ForegroundColor Red
    exit 1
}

# Verify required variables
$required = @("DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD")
$missing = @()

foreach ($var in $required) {
    if (-not (Test-Path "env:$var")) {
        $missing += $var
    }
}

if ($missing.Count -gt 0) {
    Write-Host "ERROR: Missing required environment variables in .env file:" -ForegroundColor Red
    $missing | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    exit 1
}

$env:PGPASSWORD = $env:DB_PASSWORD

# Migration files in order
$migrations = @(
    "001_install_pgvector.sql",
    "002_create_user_embeddings.sql",
    "003_create_indexes.sql",
    "004_create_triggers.sql"
)

Write-Host ""
Write-Host "Target database: $($env:DB_NAME)@$($env:DB_HOST):$($env:DB_PORT)" -ForegroundColor Yellow
Write-Host "User: $($env:DB_USER)" -ForegroundColor Yellow
Write-Host ""
Read-Host "Press Enter to continue or Ctrl+C to cancel"
Write-Host ""

foreach ($migration in $migrations) {
    Write-Host "Running: $migration" -ForegroundColor Green
    
    $filePath = Join-Path "vector-migrations" $migration
    psql -h $env:DB_HOST -p $env:DB_PORT -U $env:DB_USER -d $env:DB_NAME -f $filePath
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "[SUCCESS] $migration completed successfully" -ForegroundColor Green
    } else {
        Write-Host "[FAILED] $migration failed" -ForegroundColor Red
        Remove-Item Env:\PGPASSWORD
        exit 1
    }
    Write-Host ""
}

Remove-Item Env:\PGPASSWORD

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "All migrations completed successfully!" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan