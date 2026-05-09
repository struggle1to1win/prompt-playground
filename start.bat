@echo off
title Prompt Playground

echo ===============================
echo   Prompt Playground - Launcher
echo ===============================
echo.

:: Check ports
netstat -ano | findstr ":9527 " >nul 2>&1
if not errorlevel 1 (
    echo [ERROR] Port 9527 is in use. Close other processes and retry.
    pause
    exit /b 1
)

netstat -ano | findstr ":5173 " >nul 2>&1
if not errorlevel 1 (
    echo [ERROR] Port 5173 is in use. Close other processes and retry.
    pause
    exit /b 1
)

:: Start backend
echo [1/3] Starting backend...
start "Playground-Server" cmd /c "cd /d %~dp0server && mvn spring-boot:run -q"

:: Wait for backend
echo [2/3] Waiting for backend...
:wait-loop
timeout /t 2 /nobreak >nul
curl -s http://localhost:9527/actuator/health >nul 2>&1
if errorlevel 1 goto wait-loop

:: Start frontend
echo [3/3] Starting frontend...
start "Playground-Web" cmd /c "cd /d %~dp0web && npm run dev"

:: Wait for frontend
:wait-frontend
timeout /t 2 /nobreak >nul
curl -s http://localhost:5173 >nul 2>&1
if errorlevel 1 goto wait-frontend

echo.
echo ===============================
echo   All services are running!
echo.
echo   Backend : http://localhost:9527
echo   Frontend: http://localhost:5173
echo   H2      : http://localhost:9527/h2-console
echo.
echo   Press any key to stop all services.
echo ===============================
start http://localhost:5173

pause >nul

echo Stopping services...
taskkill /f /fi "WINDOWTITLE eq Playground-Server" >nul 2>&1
taskkill /f /fi "WINDOWTITLE eq Playground-Web" >nul 2>&1

echo Done.
