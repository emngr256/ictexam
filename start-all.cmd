@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion

REM ============================================================================
REM [EN] start-all.cmd - One-click launcher for Topic #7: Comment in a Social Media App
REM      1) Checks Node.js dependencies and PostgreSQL 'comments' table
REM      2) Compiles the Java Repository Pattern application
REM      3) Starts the Node.js Web Server (http://localhost:3000) in a new window
REM      4) Opens the Web UI in the default browser
REM      5) Runs the interactive Java Console Application
REM [RU] start-all.cmd - Единый скрипт запуска проекта (Тема №7)
REM      1) Проверяет зависимости Node.js и таблицу 'comments' в PostgreSQL
REM      2) Компилирует Java-приложение (паттерн «Репозиторий»)
REM      3) Запускает веб-сервер Node.js (http://localhost:3000) в отдельном окне
REM      4) Открывает веб-интерфейс в браузере
REM      5) Запускает консольное Java-приложение
REM ============================================================================

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"
set "WEB_DIR=%ROOT_DIR%\web-app"
set "JAVA_DIR=%ROOT_DIR%\java-app"

echo ========================================================================
echo   Social Media Comment Manager - Full Project Launcher (Topic #7)
echo ========================================================================
echo.

REM [EN] 1. Check required runtimes (node, javac, java)
REM [RU] 1. Проверка наличия Node.js и Java JDK
where node >nul 2>&1 || (
    echo [ERROR] Node.js not found in PATH. Please install Node.js 18+.
    pause
    exit /b 1
)
where javac >nul 2>&1 || (
    echo [ERROR] javac not found in PATH. Please install JDK 17+.
    pause
    exit /b 1
)
where java >nul 2>&1 || (
    echo [ERROR] java not found in PATH. Please install JDK 17+.
    pause
    exit /b 1
)

REM [EN] 2. Install Node.js packages if node_modules does not exist
REM [RU] 2. Установка зависимостей Node.js при отсутствии node_modules
if not exist "%WEB_DIR%\node_modules" (
    echo [1/5] Installing Node.js dependencies...
    pushd "%WEB_DIR%"
    call npm install --no-audit --no-fund
    if errorlevel 1 (
        echo [ERROR] npm install failed.
        popd
        pause
        exit /b 1
    )
    popd
) else (
    echo [1/5] Node.js dependencies already installed.
)

REM [EN] 3. Verify PostgreSQL 'comments' table exists; run setup-db.js if missing
REM [RU] 3. Проверка таблицы 'comments' в PostgreSQL; при отсутствии запуск setup-db.js
echo [2/5] Checking PostgreSQL database (social_media_db)...
pushd "%WEB_DIR%"
node -e "const {pool}=require('./db'); pool.query('SELECT 1 FROM comments LIMIT 1').then(()=>process.exit(0)).catch(()=>process.exit(1));" >nul 2>&1
if errorlevel 1 (
    echo       Table 'comments' not ready. Running setup-db.js...
    node setup-db.js
    if errorlevel 1 (
        echo [WARN] Database setup failed. Make sure PostgreSQL 18 is running on localhost:5432.
    )
) else (
    echo       PostgreSQL table 'comments' is ready.
)
popd

REM [EN] 4. Compile Java sources into java-app\out
REM [RU] 4. Компиляция Java-приложения в папку java-app\out
echo [3/5] Compiling Java application...
pushd "%JAVA_DIR%"
if not exist "out" mkdir "out"
powershell -NoProfile -Command "$files = Get-ChildItem -Path 'src\main\java' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }; javac -encoding UTF-8 -cp 'lib\*' -d out $files"
if errorlevel 1 (
    echo [ERROR] Java compilation failed.
    popd
    pause
    exit /b 1
)
popd

REM [EN] 5. Start Node.js Express server if port 3000 is not already listening
REM [RU] 5. Запуск веб-сервера Node.js, если порт 3000 еще свободен
echo [4/5] Starting Node.js Web Server on http://localhost:3000 ...
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue) { exit 1 } else { exit 0 }"
if errorlevel 1 (
    echo       Port 3000 is already active. Reusing existing server.
) else (
    pushd "%WEB_DIR%"
    start "Social Media Comment Web Server (Port 3000)" cmd /k "node server.js"
    popd
    powershell -NoProfile -Command "Start-Sleep -Seconds 2"
)

REM [EN] Open the Web UI in the default browser
REM [RU] Открытие веб-интерфейса в браузере по умолчанию
echo       Opening http://localhost:3000 in your browser...
start "" "http://localhost:3000"

REM [EN] 6. Launch the interactive Java Console Application in this window
REM [RU] 6. Запуск интерактивного консольного Java-приложения в текущем окне
echo [5/5] Launching Java Console Application...
echo.
pushd "%JAVA_DIR%"
java -cp "out;lib\*" kz.ku.ict.social.Main
popd

echo.
echo [INFO] Java Console Application exited. (Note: Web Server window may still be running.)
pause
