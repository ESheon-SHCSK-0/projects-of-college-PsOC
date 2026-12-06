@echo off
chcp 65001 >nul
cd /d "%~dp0"
if "%JWT_SECRET%"=="" set JWT_SECRET=dev-secret-change-me-to-a-strong-random-32chars
if "%SERVER_PORT%"=="" set SERVER_PORT=8080
if "%CORS_ALLOWED_ORIGINS%"=="" set CORS_ALLOWED_ORIGINS=*
if "%FOOD_DB_PATH%"=="" set FOOD_DB_PATH=../food-bus-sever/data/food.db
if "%JAVA_HOME%"=="" set JAVA_HOME=D:\LessonUse\IdeaSetting\IntelliJ IDEA Community Edition 2024.2.0.2\jdk

echo Starting Food backend: http://localhost:%SERVER_PORT%
echo Health check: http://localhost:%SERVER_PORT%/api/health
call gradlew.bat bootRun --no-daemon --console=plain
