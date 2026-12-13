@echo off
setlocal
cd /d "%~dp0"
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin;%PATH%"
)

netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul 2>&1
if %errorlevel% neq 0 (
    if exist "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe" (
        if exist "%USERPROFILE%\mysql84-data\mysql" (
            echo Iniciando MySQL 8.4 local...
            start "" /B "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe" --datadir="%USERPROFILE%\mysql84-data" --port=3306
            timeout /t 4 /nobreak >nul
        )
    )
)

call "%~dp0compile.bat"
if %errorlevel% neq 0 (
    pause
    exit /b %errorlevel%
)

start "" http://localhost:8080
java -cp "out;lib\mysql-connector-j-8.4.0.jar" com.competicoes.Main
