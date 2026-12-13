@echo off
setlocal
cd /d "%~dp0"

if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin;%PATH%"
)

if not exist "target\maven-temp" mkdir "target\maven-temp"
set "TEMP=%~dp0target\maven-temp"
set "TMP=%~dp0target\maven-temp"
set "MAVEN_USER_HOME=%~dp0target\maven-wrapper-home"

mvnw.cmd -Dmaven.repo.local="%~dp0target\maven-repository" -DskipTests package
if errorlevel 1 (
    echo Erro ao compilar o projeto Spring Boot.
    exit /b %errorlevel%
)

echo Compilacao Spring Boot concluida com sucesso.
