@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0"

echo ==========================================
echo   CricAuction Backbone - One-Click Start
echo ==========================================
echo.

REM 1. Create .env from .env.example on first run
if not exist ".env" (
  if exist ".env.example" (
    copy /Y ".env.example" ".env" >nul
    echo [OK] Created .env from .env.example
  )
)

REM 2. Check Docker CLI
where docker >nul 2>&1
if errorlevel 1 (
  echo [ERROR] Docker is not installed.
  echo Install Docker Desktop from: https://www.docker.com/products/docker-desktop/
  pause
  exit /b 1
)

REM 3. Check Docker daemon
docker info >nul 2>&1
if errorlevel 1 (
  echo [ERROR] Docker Desktop is not running.
  echo Please launch Docker Desktop, wait until it is ready, then run start.bat again.
  pause
  exit /b 1
)

REM 4. Select Docker Compose command (v2 preferred, v1 fallback)
set "COMPOSE_CMD=docker compose"
docker compose version >nul 2>&1
if errorlevel 1 (
  where docker-compose >nul 2>&1
  if errorlevel 1 (
    echo [ERROR] Docker Compose is not available. Please update Docker Desktop.
    pause
    exit /b 1
  )
  set "COMPOSE_CMD=docker-compose"
)

REM 5. Read APP_PORT from .env (default 8080)
set "APP_PORT=8080"
if exist ".env" (
  for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
    if /I "%%A"=="APP_PORT" (
      set "APP_PORT=%%B"
    )
  )
)
set "APP_PORT=%APP_PORT: =%"

REM 6. Build and start containers
echo [INFO] Building and starting PostgreSQL + CricAuction API...
%COMPOSE_CMD% up --build -d
if errorlevel 1 (
  echo [ERROR] Failed to start containers. Check the error output above.
  pause
  exit /b 1
)

REM 7. Wait for application health endpoint
set "HEALTH_URL=http://localhost:%APP_PORT%/swagger-ui/index.html"
set "SWAGGER_URL=http://localhost:%APP_PORT%/swagger-ui.html"
echo.
echo [INFO] Waiting for CricAuction API to become ready...

set "READY=0"
for /L %%I in (1,1,90) do (
  curl -fsS "%HEALTH_URL%" >nul 2>&1
  if not errorlevel 1 (
    set "READY=1"
    goto :ready
  )
  timeout /t 2 /nobreak >nul
)

:ready
if "%READY%"=="0" (
  echo.
  echo [WARN] API did not respond within 180 seconds. Recent logs:
  %COMPOSE_CMD% logs --tail=40 app
  pause
  exit /b 1
)

echo.
echo ==========================================
echo   CricAuction Backbone is LIVE!
echo ==========================================
echo   API Base     : http://localhost:%APP_PORT%/api/v1
echo   Swagger UI   : %SWAGGER_URL%
echo   OpenAPI JSON : http://localhost:%APP_PORT%/v3/api-docs
echo   WS Auction   : ws://localhost:%APP_PORT%/ws/v1/auction
echo   WS Matches   : ws://localhost:%APP_PORT%/ws/v1/matches
echo.
echo   Stop         : %COMPOSE_CMD% down
echo   Logs         : %COMPOSE_CMD% logs -f app
echo ==========================================
echo.

REM 8. Open Swagger UI in default browser
start "" "%SWAGGER_URL%"
pause
