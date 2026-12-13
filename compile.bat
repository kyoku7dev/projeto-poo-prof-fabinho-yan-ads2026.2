@echo off
setlocal
cd /d "%~dp0"
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\javac.exe" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin;%PATH%"
)
if not exist out mkdir out
dir /s /B src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\mysql-connector-j-8.4.0.jar" -d out @sources.txt
set "ERR=%errorlevel%"
del sources.txt
if %ERR% neq 0 (
    echo Erro ao compilar o projeto Java.
    exit /b %ERR%
)
echo Compilacao concluida com sucesso.
