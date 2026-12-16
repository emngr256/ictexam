# [EN] PowerShell build and run script for the Java Repository Pattern application
# [RU] PowerShell-скрипт сборки и запуска Java-приложения (паттерн «Репозиторий»)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# [EN] Collect all Java source files recursively
# [RU] Находим все исходные файлы .java рекурсивно
$files = Get-ChildItem -Path "src\main\java" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }

if (-not (Test-Path "out")) {
    New-Item -ItemType Directory -Path "out" | Out-Null
}

Write-Host "[1/2] Compiling Java sources..." -ForegroundColor Cyan
javac -encoding UTF-8 -cp "lib\*" -d out $files

Write-Host "[2/2] Starting Social Media Comment Manager..." -ForegroundColor Green
java -cp "out;lib\*" kz.ku.ict.social.Main @args
