@echo off
cd /d %~dp0
echo Starting backend... > backend.log
call mvn spring-boot:run >> backend.log 2>&1
echo Exit code: %ERRORLEVEL% >> backend.log
