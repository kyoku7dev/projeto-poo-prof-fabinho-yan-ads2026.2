@echo off
setlocal
cd /d "%~dp0"
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin;%PATH%"
)

call "%~dp0compile.bat"
if errorlevel 1 (
    pause
    exit /b %errorlevel%
)

if not defined SERVER_PORT set "SERVER_PORT=8080"
start "" "http://localhost:%SERVER_PORT%"
java -jar "%~dp0target\runpass-1.0.0-exec.jar" --server.port=%SERVER_PORT%
