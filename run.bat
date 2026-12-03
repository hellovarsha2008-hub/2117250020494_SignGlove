@echo off
title SignGlove Platform Server
echo ========================================================
echo        Starting SignGlove Edge AI Platform
echo ========================================================
echo.

cd /d "%~dp0"

echo [1/2] Verifying MySQL connection and starting Spring Boot...
echo.

mvn clean spring-boot:run

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Application failed to start.
    echo Please ensure MySQL is running on localhost:3306.
    echo.
    pause
)
