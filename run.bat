@echo off
setlocal
cd /d "%~dp0"
set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.4\bin"
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin;%PATH%"
)

netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    if exist "%MYSQL_BIN%\mysqld.exe" (
        if not exist "%USERPROFILE%\mysql84-data\mysql" (
            echo Preparando o MySQL local pela primeira vez...
            "%MYSQL_BIN%\mysqld.exe" --initialize-insecure --datadir="%USERPROFILE%\mysql84-data"
        )
        echo Iniciando o MySQL 8.4 local...
        start "" /B "%MYSQL_BIN%\mysqld.exe" --datadir="%USERPROFILE%\mysql84-data" --port=3306
        timeout /t 6 /nobreak >nul
        netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul 2>&1
        if errorlevel 1 (
            echo Nao foi possivel iniciar o MySQL local.
            pause
            exit /b 1
        )
    )
)

if exist "%MYSQL_BIN%\mysql.exe" (
    "%MYSQL_BIN%\mysql.exe" -u root --default-character-set=utf8mb4 -e "USE runpass" >nul 2>&1
    if errorlevel 1 (
        echo Criando o banco runpass e carregando os dados iniciais...
        "%MYSQL_BIN%\mysql.exe" -u root --default-character-set=utf8mb4 < "%~dp0database\schema.sql"
    )
)

call "%~dp0compile.bat"
if errorlevel 1 (
    pause
    exit /b %errorlevel%
)

start "" http://localhost:8080
java -cp "out;lib\mysql-connector-j-8.4.0.jar" com.competicoes.Main
