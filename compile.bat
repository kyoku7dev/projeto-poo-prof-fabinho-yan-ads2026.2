@echo off
if not exist out mkdir out
dir /s /B src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\mysql-connector-java-5.1.49.jar" -d out @sources.txt
del sources.txt
if %errorlevel% neq 0 (
    echo Erro ao compilar o projeto Java.
    exit /b %errorlevel%
)
echo Compilacao concluida com sucesso.
